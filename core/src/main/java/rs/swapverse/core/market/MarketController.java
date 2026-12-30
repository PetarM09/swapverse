package rs.swapverse.core.market;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.messages.MarketSnapshot;

/** For the matching service, not for the public. */
@RestController
@RequiredArgsConstructor
public class MarketController {
    private final MarketReader reader;

    @GetMapping("/internal/market")
    public MarketSnapshot market() {
        return reader.snapshot();
    }
}
