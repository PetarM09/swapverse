package rs.swapverse.matching.market;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import rs.swapverse.messages.MarketSnapshot;

@Component
class CoreClient {
    private final RestClient core;

    CoreClient(@Value("${core.url}") String url) {
        this.core = RestClient.create(url);
    }

    MarketSnapshot market() {
        return core.get().uri("/internal/market").retrieve().body(MarketSnapshot.class);
    }
}
