package rs.swapverse.graph.adaptive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;

class CandidatePoolTest {

    /** Two triangles 1-2-3 and 3-4-5 sharing listing 3, plus a pair 1-2. */
    private static Graph market() {
        Graph g = new Graph();
        for (int v = 1; v <= 5; v++) {
            g.vertex(v, v);
        }
        return g.edge(1, 2, 1).edge(2, 1, 1).edge(2, 3, 1).edge(3, 1, 1)
                .edge(3, 4, 1).edge(4, 5, 1).edge(5, 3, 1);
    }

    private static Set<String> keys(List<Cycle> cycles) {
        return cycles.stream().map(Cycle::canonicalKey).collect(Collectors.toSet());
    }

    @Test
    @DisplayName("Removing an edge invalidates only the cycles that use it")
    void removeEdgeInvalidatesDependentCycles() {
        CandidatePool pool = new CandidatePool(market(), 3);

        var delta = pool.removeEdge(2, 3);

        assertEquals(Set.of("1>2>3"), keys(delta.removed()));
        assertEquals(Set.of("1>2", "3>4>5"), keys(pool.cycles()));
    }

    @Test
    @DisplayName("Withdrawing a listing removes every cycle through it")
    void removeListing() {
        CandidatePool pool = new CandidatePool(market(), 3);

        var delta = pool.removeListing(3);

        assertEquals(Set.of("1>2>3", "3>4>5"), keys(delta.removed()));
        assertEquals(Set.of("1>2"), keys(pool.cycles()));
    }

    @Test
    @DisplayName("A new edge adds the cycles it closes, and a new score replaces their weight")
    void addEdgeAndChangeWeight() {
        CandidatePool pool = new CandidatePool(market(), 3);

        assertEquals(Set.of("3>4"), keys(pool.addEdge(4, 3, 2).added()));

        var delta = pool.changeWeight(4, 3, 10);
        assertEquals(Set.of("3>4"), keys(delta.removed()));
        assertEquals(11, delta.added().getFirst().weight());
    }
}
