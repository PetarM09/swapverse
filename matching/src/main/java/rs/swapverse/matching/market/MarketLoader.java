package rs.swapverse.matching.market;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import rs.swapverse.matching.engine.Market;
import rs.swapverse.messages.MarketSnapshot;

/**
 * Brings the market back when the service starts. The queue is made first, then the whole market is
 * loaded, and only then the waiting changes are taken, so a change made in between is not lost.
 */
@Component
class MarketLoader implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(MarketLoader.class);
    private static final Duration PAUSE = Duration.ofSeconds(2);

    private final AmqpAdmin rabbit;
    private final RabbitListenerEndpointRegistry listeners;
    private final CoreClient core;
    private final Market market;

    MarketLoader(AmqpAdmin rabbit, RabbitListenerEndpointRegistry listeners, CoreClient core, Market market) {
        this.rabbit = rabbit;
        this.listeners = listeners;
        this.core = core;
        this.market = market;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        rabbit.initialize();
        MarketSnapshot snapshot = snapshot();
        market.load(snapshot);
        LOG.info("The market is loaded: {} listings, revision {}", market.size(), snapshot.revision());
        listeners.getListenerContainer(MarketListener.ID).start();
    }

    /** The core service may still be starting. */
    private MarketSnapshot snapshot() throws InterruptedException {
        while (true) {
            try {
                return core.market();
            } catch (RestClientException e) {
                LOG.warn("The market cannot be loaded yet: {}", e.getMessage());
                Thread.sleep(PAUSE);
            }
        }
    }
}
