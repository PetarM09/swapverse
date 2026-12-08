package rs.swapverse.graph.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;

class PricingSearchTest {

    /** Pair 1-2 (weight 4) and triangle 1-3-4 (weight 9); owners equal listing ids. */
    private static Graph market() {
        Graph g = new Graph();
        for (int v = 1; v <= 4; v++) {
            g.vertex(v, v);
        }
        return g.edge(1, 2, 2).edge(2, 1, 2).edge(1, 3, 3).edge(3, 4, 3).edge(4, 1, 3);
    }

    @Test
    @DisplayName("Only cycles worth more than the prices of their owners are returned")
    void returnsOnlyImprovingCycles() {
        var result = PricingSearch.find(market(), 3, Map.of(3, 5.0, 4, 5.0), 10, Duration.ofSeconds(5));

        assertTrue(result.complete());
        assertEquals(List.of("1>2"), result.cycles().stream().map(Cycle::canonicalKey).toList());
    }

    @Test
    @DisplayName("With fully priced owners no cycle improves the LP")
    void noImprovingCycle() {
        var result = PricingSearch.find(market(), 3, Map.of(1, 2.0, 2, 2.0, 3, 3.0, 4, 4.0), 10, Duration.ofSeconds(5));

        assertTrue(result.complete());
        assertEquals(List.of(), result.cycles());
    }
}
