package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TarjanTest {

    @Test
    @DisplayName("SCC partition: 3-cycle, a tail vertex and an isolated vertex")
    void partitionsGraphIntoStronglyConnectedComponents() {
        Graph g = TestGraphs.triangleWithTail();

        assertEquals(Set.of(Set.of(1, 2, 3), Set.of(4), Set.of(5)), new HashSet<>(Tarjan.components(g)));
    }

    @Test
    @DisplayName("Empty graph has no components")
    void emptyGraph() {
        assertEquals(0, Tarjan.components(new Graph()).size());
    }

    @Test
    @DisplayName("Single vertex is its own component")
    void singleVertex() {
        assertEquals(List.of(Set.of(7)), Tarjan.components(new Graph().vertex(7, 1)));
    }

    @Test
    @DisplayName("Chain has only singleton components")
    void chain() {
        Graph g = TestGraphs.chain(6, false);

        assertEquals(6, Tarjan.components(g).size());
    }

    @Test
    @DisplayName("Complete digraph is one component")
    void completeGraph() {
        Graph g = new Graph();
        for (int v = 0; v < 6; v++) {
            g.vertex(v, v);
        }
        for (int u = 0; u < 6; u++) {
            for (int v = 0; v < 6; v++) {
                if (u != v) {
                    g.edge(u, v, 1);
                }
            }
        }
        assertEquals(List.of(Set.of(0, 1, 2, 3, 4, 5)), Tarjan.components(g));
    }

    @Test
    @DisplayName("Two cycles joined by a one-way edge stay separate components")
    void multipleComponents() {
        Graph g = new Graph();
        for (int v = 1; v <= 6; v++) {
            g.vertex(v, v);
        }
        g.edge(1, 2, 1).edge(2, 3, 1).edge(3, 1, 1).edge(3, 4, 1).edge(4, 5, 1).edge(5, 6, 1).edge(6, 4, 1);

        assertEquals(Set.of(Set.of(1, 2, 3), Set.of(4, 5, 6)), new HashSet<>(Tarjan.components(g)));
    }

    @Test
    @DisplayName("Closed chain of 100 000 listings: one component, no StackOverflowError")
    void longCycleDoesNotOverflowStack() {
        Graph g = TestGraphs.chain(100_000, true);

        var components = Tarjan.components(g);

        assertEquals(1, components.size());
        assertEquals(100_000, components.getFirst().size());
    }

    @Test
    @DisplayName("Open chain of 100 000 listings: 100 000 singleton components")
    void longChainDoesNotOverflowStack() {
        assertEquals(100_000, Tarjan.components(TestGraphs.chain(100_000, false)).size());
    }

    @Test
    @DisplayName("Matches a reachability oracle on 500 random graphs (seed 7)")
    void matchesReachabilityOracle() {
        Random random = new Random(7);
        for (int trial = 0; trial < 500; trial++) {
            Graph g = TestGraphs.random(random, 1 + random.nextInt(12), random.nextDouble() * 0.4, 1 + random.nextInt(12));

            assertEquals(oracle(g), new HashSet<>(Tarjan.components(g)), "trial " + trial);
        }
    }

    /** Independent oracle: u and v share a component iff each reaches the other (BFS from every vertex). */
    private static Set<Set<Integer>> oracle(Graph g) {
        Map<Integer, Set<Integer>> reach = new HashMap<>();
        for (int s : g.vertices()) {
            Set<Integer> seen = new HashSet<>(Set.of(s));
            var queue = new ArrayDeque<>(List.of(s));
            while (!queue.isEmpty()) {
                for (var e : g.outgoing(queue.poll())) {
                    if (seen.add(e.to())) {
                        queue.add(e.to());
                    }
                }
            }
            reach.put(s, seen);
        }
        Set<Set<Integer>> result = new HashSet<>();
        for (int u : g.vertices()) {
            Set<Integer> component = new HashSet<>();
            for (int v : g.vertices()) {
                if (reach.get(u).contains(v) && reach.get(v).contains(u)) {
                    component.add(v);
                }
            }
            result.add(Set.copyOf(component));
        }
        return result;
    }
}
