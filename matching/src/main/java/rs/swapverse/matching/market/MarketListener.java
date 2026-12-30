package rs.swapverse.matching.market;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import rs.swapverse.matching.engine.Market;
import rs.swapverse.messages.ListingChanged;

/** Started by {@link MarketLoader}. Exclusive, because a second market would not hear about these changes. */
@Component
public class MarketListener {
    static final String ID = "market";
    public static final String QUEUE = "matching.market";
    private static final Logger LOG = LoggerFactory.getLogger(MarketListener.class);

    private final Market market;

    MarketListener(Market market) {
        this.market = market;
    }

    @RabbitListener(id = ID, queues = QUEUE, exclusive = true, autoStartup = "false")
    void changed(ListingChanged change) {
        long start = System.nanoTime();
        if (market.apply(change)) {
            LOG.info("Listing {} is {}, applied in {} ms, {} on the market", change.listingId(), change.state(),
                    (System.nanoTime() - start) / 1_000_000, market.size());
        }
    }
}
