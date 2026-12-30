package rs.swapverse.core;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

/** The whole service with a real PostgreSQL and RabbitMQ, started once for all tests that extend it. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, 
        properties = {"SECURE_COOKIES=false", "PHOTOS_DIR=target/photos", "market.publish-every=50ms"})
@Testcontainers(disabledWithoutDocker = true)
public abstract class IntegrationTest {
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");
    @ServiceConnection
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management-alpine");

    protected static final MatchingStub MATCHING = new MatchingStub();

    static {
        POSTGRES.start();
        RABBIT.start();
    }

    @DynamicPropertySource
    static void matching(DynamicPropertyRegistry properties) {
        properties.add("matching.url", MATCHING::url);
    }
}
