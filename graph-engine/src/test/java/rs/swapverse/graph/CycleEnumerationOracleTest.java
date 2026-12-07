package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Compares {@link BoundedCycleFinder} with brute force over all vertex sequences. */
class CycleEnumerationOracleTest {

    @Test
    @DisplayName("find() equals brute force on 500 random graphs with up to 8 listings and shared owners (seed 11)")
    void findMatchesBruteForce() {
        Random random = new Random(11);
        for (int trial = 0; trial < 500; trial++) {
            int n = 1 + random.nextInt(8);
            int owners = 1 + random.nextInt(n + 1); // often fewer owners than listings
            Graph g = TestGraphs.random(random, n, 0.2 + random.nextDouble() * 0.6, owners);
            int k = 2 + random.nextInt(4);

            List<Cycle> found = BoundedCycleFinder.find(g, k);

            assertEquals(found.size(), keys(found).size(), "duplicate cycle, trial " + trial);
            assertEquals(bruteForce(g, k), byKey(found), "trial " + trial);
        }
    }

    @Test
    @DisplayName("findThroughEdge() returns exactly the cycles of find() that use the edge (seed 12)")
    void throughEdgeMatchesFilteredFind() {
        Random random = new Random(12);
        for (int trial = 0; trial < 300; trial++) {
            Graph g = TestGraphs.random(random, 2 + random.nextInt(7), 0.5, 3 + random.nextInt(6));
            int k = 2 + random.nextInt(3);
            List<Cycle> all = BoundedCycleFinder.find(g, k);
            for (int from : g.vertices()) {
                for (Graph.Edge e : g.outgoing(from)) {
                    Set<String> expected = all.stream()
                            .filter(c -> usesEdge(c, from, e.to()))
                            .map(Cycle::canonicalKey)
                            .collect(Collectors.toSet());
                    List<Cycle> through = BoundedCycleFinder.findThroughEdge(g, k, from, e.to());

                    assertEquals(expected, keys(through), "trial " + trial + " edge " + from + "->" + e.to());
                    assertEquals(through.size(), keys(through).size());
                }
            }
        }
    }

    @Test
    @DisplayName("Two listings of one owner never appear in the same cycle")
    void sharedOwnerExcluded() {
        Graph g = new Graph().vertex(1, 1).vertex(2, 2).vertex(3, 1)
                .edge(1, 2, 1).edge(2, 1, 1).edge(2, 3, 1).edge(3, 2, 1);

        assertEquals(Set.of("1>2", "2>3"), keys(BoundedCycleFinder.find(g, 3)));
    }

    private static boolean usesEdge(Cycle c, int from, int to) {
        List<Integer> v = c.vertices();
        for (int i = 0; i < v.size(); i++) {
            if (v.get(i) == from && v.get((i + 1) % v.size()) == to) {
                return true;
            }
        }
        return false;
    }

    private static Set<String> keys(List<Cycle> cycles) {
        return cycles.stream().map(Cycle::canonicalKey).collect(Collectors.toSet());
    }

    private static Map<String, Cycle> byKey(List<Cycle> cycles) {
        return cycles.stream().collect(Collectors.toMap(Cycle::canonicalKey, Function.identity()));
    }

    /** Every sequence of distinct listings of length 2..k that closes into a cycle with distinct owners. */
    private static Map<String, Cycle> bruteForce(Graph g, int k) {
        Map<String, Cycle> result = new java.util.HashMap<>();
        for (int v : g.vertices()) {
            extend(g, k, new ArrayList<>(List.of(v)), result);
        }
        return result;
    }

    private static void extend(Graph g, int k, List<Integer> seq, Map<String, Cycle> result) {
        if (seq.size() >= 2 && g.hasEdge(seq.getLast(), seq.getFirst()) && distinctOwners(g, seq)) {
            Cycle c = Cycle.of(g, seq);
            result.put(c.canonicalKey(), c);
        }
        if (seq.size() == k) {
            return;
        }
        for (int u : g.vertices()) {
            if (!seq.contains(u) && g.hasEdge(seq.getLast(), u)) {
                seq.add(u);
                extend(g, k, seq, result);
                seq.removeLast();
            }
        }
    }

    private static boolean distinctOwners(Graph g, List<Integer> seq) {
        Set<Integer> owners = new HashSet<>();
        return seq.stream().allMatch(v -> owners.add(g.owner(v)));
    }
}
