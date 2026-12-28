package rs.swapverse.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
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
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import rs.swapverse.messages.ProbeAnswered;
import rs.swapverse.messages.ProbeRequested;
import rs.swapverse.messages.Topology;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class NotificationServiceIT {
    @Container
    @ServiceConnection
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    @Container
    @ServiceConnection
    private static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management-alpine");

    @Autowired
    private RabbitTemplate rabbit;
    @Autowired
    private Queue answers;
    @Autowired
    private JdbcClient db;

    @Test
    void flywayCreatesTheNotificationTable() {
        assertThat(db.sql("SELECT count(*) FROM notification").query(Long.class).single()).isZero();
    }

    @Test
    void answersAProbe() {
        ProbeRequested probe = new ProbeRequested(UUID.randomUUID());
        rabbit.convertAndSend(Topology.EXCHANGE, Topology.PROBE_REQUESTED, probe);

        ProbeAnswered answer = rabbit.receiveAndConvert(answers.getName(), 10_000,
                ParameterizedTypeReference.forType(ProbeAnswered.class));
        assertThat(answer).isEqualTo(new ProbeAnswered(probe.probeId(), "notification"));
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
