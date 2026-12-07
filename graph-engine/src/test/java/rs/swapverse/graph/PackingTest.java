package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PackingTest {

    // a conflicts with both b and c; b and c are compatible. Greedy takes a (4), optimum is b + c (7).
    private final Cycle a = new Cycle(List.of(1, 2, 3, 4), Set.of(1, 2, 3, 4), 4);
    private final Cycle b = new Cycle(List.of(1, 5, 6), Set.of(1, 5, 6), 3);
    private final Cycle c = new Cycle(List.of(2, 3, 7, 8), Set.of(2, 3, 7, 8), 4);

    @Test
    @DisplayName("Cycles conflict iff they share an owner")
    void detectsOwnerConflicts() {
        assertTrue(a.conflicts(b));
        assertTrue(a.conflicts(c));
        assertFalse(b.conflicts(c));
    }

    @Test
    @DisplayName("Greedy is not optimal on the known counterexample")
    void greedyCounterexample() {
        assertEquals(4, Packing.greedy(List.of(a, b, c)).score());
    }

    @Test
    @DisplayName("Branch and bound finds the optimum on the counterexample")
    void exactOptimum() {
        assertEquals(7, Packing.exact(List.of(a, b, c)).score());
    }

    @Test
    @DisplayName("Packing an empty candidate set scores 0")
    void emptyCandidateSet() {
        assertEquals(0, Packing.exact(List.of()).score());
    }

    @Test
    @DisplayName("Exact solver matches an exhaustive oracle on 100 random instances (seed 42)")
    void exactMatchesExhaustiveOracle() {
        Random random = new Random(42);
        for (int trial = 0; trial < 100; trial++) {
            List<Cycle> candidates = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                int u = random.nextInt(8);
                int v;
                do {
                    v = random.nextInt(8);
                } while (v == u);
                candidates.add(new Cycle(List.of(u, v), Set.of(u, v), random.nextInt(10)));
            }
            assertEquals(exhaustiveBest(candidates), Packing.exact(candidates).score(), "trial " + trial);
        }
    }

    /** Independent oracle: tries every subset of candidates. */
    private static long exhaustiveBest(List<Cycle> candidates) {
        long best = 0;
        for (int mask = 0; mask < (1 << candidates.size()); mask++) {
            Set<Integer> used = new HashSet<>();
            long weight = 0;
            boolean valid = true;
            for (int i = 0; i < candidates.size() && valid; i++) {
                if ((mask & (1 << i)) == 0) {
                    continue;
                }
                Cycle x = candidates.get(i);
                if (!Collections.disjoint(used, x.owners())) {
                    valid = false;
                } else {
                    used.addAll(x.owners());
                    weight += x.weight();
                }
            }
            if (valid) {
                best = Math.max(best, weight);
            }
        }
        return best;
    }
}
