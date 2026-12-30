package rs.swapverse.core.market;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import rs.swapverse.core.market.domain.OutboxEvent;
import rs.swapverse.core.market.repo.OutboxEventRepository;
import rs.swapverse.messages.ListingChanged;
import rs.swapverse.messages.Topology;

/**
 * Sends what {@link MarketFeed} has saved. Events are marked only after RabbitMQ has confirmed the
 * messages, so one can be sent twice but never lost.
 */
@Component
public class MarketPublisher {
    private static final Logger LOG = LoggerFactory.getLogger(MarketPublisher.class);
    private static final int AT_ONCE = 200;
    private static final long CONFIRM_MILLIS = 5000;
    private static final Duration KEPT = Duration.ofDays(7);

    private final OutboxEventRepository outbox;
    private final MarketReader reader;
    private final RabbitTemplate rabbit;
    private final TransactionTemplate transaction;

    public MarketPublisher(OutboxEventRepository outbox, MarketReader reader, RabbitTemplate rabbit,
                           PlatformTransactionManager transactions) {
        this.outbox = outbox;
        this.reader = reader;
        this.rabbit = rabbit;
        this.transaction = new TransactionTemplate(transactions);
    }

    @Scheduled(fixedDelayString = "${market.publish-every}")
    void publish() {
        try {
            boolean more = true;
            while (more) {
                more = Boolean.TRUE.equals(transaction.execute(status -> publishSome()));
            }
        } catch (AmqpException e) {
            LOG.warn("Changes of listings wait for RabbitMQ: {}", e.getMessage());
        }
    }

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT1H")
    @Transactional
    public void deleteOld() {
        outbox.deletePublished(Instant.now().minus(KEPT));
    }

    /** Returns true if there may be more. */
    private boolean publishSome() {
        List<OutboxEvent> events = outbox.lockWaiting(Limit.of(AT_ONCE));
        if (events.isEmpty()) {
            return false;
        }
        Set<Long> listings = events.stream().map(OutboxEvent::getAggregateId).collect(Collectors.toCollection(TreeSet::new));
        List<ListingChanged> changes = reader.read(listings);
        rabbit.invoke(channel -> {
            changes.forEach(change -> channel.convertAndSend(Topology.EXCHANGE, Topology.LISTING_CHANGED, change));
            channel.waitForConfirmsOrDie(CONFIRM_MILLIS);
            return null;
        });
        Instant now = Instant.now();
        events.forEach(event -> event.published(now));
        return events.size() == AT_ONCE;
    }
}
