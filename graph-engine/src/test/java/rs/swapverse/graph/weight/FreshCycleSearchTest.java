package rs.swapverse.graph.weight;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;

class FreshCycleSearchTest {
    private static void add(MarketState market, int id, int category, int wanted) {
        market.add(new Offer(id, id, category, Condition.GOOD, 1_000, 44.8, 20.46),
                new Wish(Set.of(wanted), Condition.GOOD, 0, 30, Set.of()));
    }

    @Test
    @DisplayName("A round only looks at exchanges made possible by fresh listings")
    void findsOnlyNewCycles() {
        MarketState market = new MarketState(Map.of(), 50);
        add(market, 1, 10, 11);
        add(market, 2, 11, 10);
        market.drainFresh(); // 1 <-> 2 was already offered in an earlier round
        add(market, 3, 12, 13);
        add(market, 4, 13, 12);

        List<Cycle> cycles = new FreshCycleSearch(market, 5, 100, 10, 1_000_000)
                .find(market.drainFresh(), id -> true).cycles();

        assertEquals(List.of("3>4"), cycles.stream().map(Cycle::canonicalKey).toList());
    }
}
