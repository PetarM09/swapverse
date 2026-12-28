package rs.swapverse.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import rs.swapverse.core.probe.ProbeResult;
import rs.swapverse.core.probe.ProbeService;
import rs.swapverse.messages.ProbeAnswered;
import rs.swapverse.messages.ProbeRequested;
import rs.swapverse.messages.Topology;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class CoreServiceIT {
    @Container
    @ServiceConnection
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    @Container
    @ServiceConnection
    private static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management-alpine");

    private static final AtomicBoolean NOTIFICATION_IS_UP = new AtomicBoolean(true);

    @Autowired
    private ProbeService probes;
    @Autowired
    private JdbcClient db;

    @Test
    void flywayAppliesAllMigrationsAtStart() {
        assertThat(db.sql("SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank")
                .query(String.class).list()).containsExactly("001", "002", "003");
    }

    @Test
    void probeIsCompleteOnlyWhenEveryServiceAnswers() throws InterruptedException {
        NOTIFICATION_IS_UP.set(true);
        ProbeResult all = probes.run(Duration.ofSeconds(10));
        assertThat(all.complete()).isTrue();
        assertThat(all.answeredAfterMillis()).containsOnlyKeys("matching", "notification");

        NOTIFICATION_IS_UP.set(false);
        ProbeResult one = probes.run(Duration.ofSeconds(1));
        assertThat(one.complete()).isFalse();
        assertThat(one.answeredAfterMillis()).containsOnlyKeys("matching");
    }

    /** Stands in for the other two services. */
    @TestConfiguration
    static class OtherServices {
        @Autowired
        private RabbitTemplate rabbit;

        @Bean
        Queue testProbes() {
            return new Queue("test.probes");
        }

        @Bean
        Binding testProbesBinding(Queue testProbes, TopicExchange exchange) {
            return BindingBuilder.bind(testProbes).to(exchange).with(Topology.PROBE_REQUESTED);
        }

        @RabbitListener(queues = "test.probes")
        void answer(ProbeRequested probe) {
            answer(probe, "matching");
            answer(probe, "matching"); // delivered twice
            answer(probe, "stranger");
            if (NOTIFICATION_IS_UP.get()) {
                answer(probe, "notification");
            }
        }

        private void answer(ProbeRequested probe, String service) {
            rabbit.convertAndSend(Topology.EXCHANGE, Topology.PROBE_ANSWERED, new ProbeAnswered(probe.probeId(), service));
        }
    }
}
