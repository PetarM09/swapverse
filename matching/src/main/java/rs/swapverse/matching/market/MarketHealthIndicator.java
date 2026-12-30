package rs.swapverse.matching.market;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import rs.swapverse.matching.engine.Market;

/** The service is of use only with the market. */
@Component
class MarketHealthIndicator implements HealthIndicator {
    private final Market market;

    MarketHealthIndicator(Market market) {
        this.market = market;
    }

    @Override
    public Health health() {
        return market.isLoaded() ? Health.up().withDetail("listings", market.size()).build() : Health.down().build();
    }
}
