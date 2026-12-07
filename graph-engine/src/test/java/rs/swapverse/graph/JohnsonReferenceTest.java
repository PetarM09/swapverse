package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import org.jgrapht.alg.cycle.JohnsonSimpleCycles;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.SimpleDirectedGraph;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * SW-13.1: Johnson's algorithm (JGraphT) as an independent reference enumeration. Johnson finds all
 * elementary cycles of any length; cycles longer than K or with a repeated owner are filtered out
 * afterwards. That filtering is exactly why Johnson is only a reference here: it enumerates many
 * cycles that are thrown away.
 */
class JohnsonReferenceTest {

    @Test
    @DisplayName("Bounded DFS and filtered Johnson find the same cycles on 300 random graphs (seed 13)")
    void matchesJohnson() {
        Random random = new Random(13);
        for (int trial = 0; trial < 300; trial++) {
            int n = 2 + random.nextInt(11);
            Graph g = TestGraphs.random(random, n, 0.15 + random.nextDouble() * 0.35, 2 + random.nextInt(n));
            int k = 2 + random.nextInt(4);

            Set<String> dfs = BoundedCycleFinder.find(g, k).stream().map(Cycle::canonicalKey).collect(Collectors.toSet());

            assertEquals(johnson(g, k), dfs, "trial " + trial);
        }
    }

    static Set<String> johnson(Graph g, int k) {
        SimpleDirectedGraph<Integer, DefaultEdge> jg = new SimpleDirectedGraph<>(DefaultEdge.class);
        g.vertices().forEach(jg::addVertex);
        for (int v : g.vertices()) {
            g.outgoing(v).forEach(e -> jg.addEdge(v, e.to()));
        }
        Set<String> result = new HashSet<>();
        for (List<Integer> cycle : new JohnsonSimpleCycles<>(jg).findSimpleCycles()) {
            Set<Integer> owners = cycle.stream().map(g::owner).collect(Collectors.toSet());
            if (cycle.size() >= 2 && cycle.size() <= k && owners.size() == cycle.size()) {
                result.add(Cycle.canonicalKey(cycle));
            }
        }
        return result;
    }
}
