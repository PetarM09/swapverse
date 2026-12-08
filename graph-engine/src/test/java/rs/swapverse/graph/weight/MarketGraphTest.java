package rs.swapverse.graph.weight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Graph;

class MarketGraphTest {
    @Test
    @DisplayName("A part of the market keeps only its own edges, weighted for its own size")
    void subgraphIsSelfContained() {
        Map<Integer, Integer> parent = Map.of(10, 1);
        List<Offer> offers = List.of(
                new Offer(1, 1, 10, Condition.GOOD, 1_000, 44.8, 20.4),
                new Offer(2, 2, 10, Condition.GOOD, 1_000, 44.8, 20.4),
                new Offer(3, 3, 10, Condition.GOOD, 1_000, 44.8, 20.4));
        Wish wantsAny = new Wish(Set.of(10), Condition.GOOD, 0, 30, Set.of());
        MarketGraph market = MarketGraph.build(offers, Map.of(1, wantsAny, 2, wantsAny, 3, wantsAny), parent, 50);

        Graph part = market.subgraph(id -> id != 3);

        assertEquals(6, market.edgeCount());
        assertEquals(2, part.edgeCount());
        assertFalse(part.hasVertex(3));
        assertEquals(CompatibilityRules.weight(3, 2), part.weight(1, 2));
    }
}
