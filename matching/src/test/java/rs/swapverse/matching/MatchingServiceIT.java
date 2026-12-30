package rs.swapverse.matching;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AnonymousQueue;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.PackingSolver;
import rs.swapverse.messages.ListingChanged;
import rs.swapverse.messages.ListingState;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MarketSnapshot;
import rs.swapverse.messages.MarketWish;
import rs.swapverse.messages.ProbeAnswered;
import rs.swapverse.messages.ProbeRequested;
import rs.swapverse.messages.Topology;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class MatchingServiceIT {
    @Container
    @ServiceConnection
    private static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management-alpine");

    private static final HttpServer CORE = core();

    @LocalServerPort
    private int port;
    @Autowired
    private RabbitTemplate rabbit;
    @Autowired
    private Queue answers;
    @Autowired
    private PackingSolver solver;

    @Test
    void solverIsReadyWhenTheServiceStarts() {
        Cycle pair = new Cycle(List.of(1, 2), Set.of(1, 2), 10);
        assertThat(solver.solve(List.of(pair), Budget.unlimited()).cycles()).containsExactly(pair);
    }

    @Test
    void answersAProbe() {
        ProbeRequested probe = new ProbeRequested(UUID.randomUUID());
        rabbit.convertAndSend(Topology.EXCHANGE, Topology.PROBE_REQUESTED, probe);

        ProbeAnswered answer = rabbit.receiveAndConvert(answers.getName(), 10_000,
                ParameterizedTypeReference.forType(ProbeAnswered.class));
        assertThat(answer).isEqualTo(new ProbeAnswered(probe.probeId(), "matching"));
    }

    @Test
    void marketComesFromCoreAndThenFollowsTheChanges() throws InterruptedException {
        RestClient service = RestClient.create("http://localhost:" + port);
        assertThat(service.get().uri("/actuator/health").retrieve().body(String.class)).contains("\"listings\":1");
        assertThat(circles(service)).as("the bicycle alone").isEqualTo("[]");

        rabbit.convertAndSend(Topology.EXCHANGE, Topology.LISTING_CHANGED, listing(11, 2, 21, 11));

        for (int i = 0; i < 100 && circles(service).equals("[]"); i++) {
            Thread.sleep(50);
        }
        assertThat(circles(service)).isEqualTo("[[1,2]]");
    }

    private static String circles(RestClient service) {
        return service.get().uri("/internal/circles?listing=1").retrieve().body(String.class);
    }

    private static ListingChanged listing(long revision, long id, long category, long wanted) {
        return new ListingChanged(revision, id, ListingState.ON_MARKET, new MarketListing(id, 100 + id, category, "GOOD", 1_000_000,
                45.25, 19.84, false, new MarketWish(Set.of(wanted), false, "GOOD", 0L, 0L, 5, Set.of())));
    }

    @DynamicPropertySource
    static void core(DynamicPropertyRegistry properties) {
        properties.add("core.url", () -> "http://localhost:" + CORE.getAddress().getPort());
    }

    /** Answers the first question with an error, as if core were still starting. */
    private static HttpServer core() {
        try {
            byte[] market = new JsonMapper().writeValueAsBytes(
                    new MarketSnapshot(10, Map.of(11L, 1L, 21L, 2L), List.of(listing(10, 1, 11, 21))));
            AtomicInteger asked = new AtomicInteger();
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/internal/market", exchange -> {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                boolean ready = asked.incrementAndGet() > 1;
                exchange.sendResponseHeaders(ready ? 200 : 503, ready ? market.length : -1);
                if (ready) {
                    exchange.getResponseBody().write(market);
                }
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Listens where the core service would. */
    @TestConfiguration
    static class CoreService {
        @Bean
        Queue answers() {
            return new AnonymousQueue();
        }

        @Bean
        Binding answersBinding(Queue answers, TopicExchange exchange) {
            return BindingBuilder.bind(answers).to(exchange).with(Topology.PROBE_ANSWERED);
        }
    }
}
