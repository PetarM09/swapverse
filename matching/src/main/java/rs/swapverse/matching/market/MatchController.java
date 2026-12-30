package rs.swapverse.matching.market;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.matching.engine.Market;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MatchQuery;
import rs.swapverse.messages.MatchResult;
import rs.swapverse.messages.Neighbours;

/** Questions from the core service. Nothing here changes the market. */
@RestController
@RequestMapping("/internal")
class MatchController {
    private final Market market;

    MatchController(Market market) {
        this.market = market;
    }

    @PostMapping("/matches")
    MatchResult matches(@RequestBody MatchQuery query) {
        return market.matches(query);
    }

    @PostMapping("/neighbours")
    Neighbours neighbours(@RequestBody MarketListing listing) {
        return market.neighbours(listing);
    }

    /** Which circles would close through a listing now, each as the ids of its listings. */
    @GetMapping("/circles")
    List<List<Integer>> circles(@RequestParam int listing) {
        return market.circles(listing);
    }
}
