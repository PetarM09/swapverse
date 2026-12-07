package rs.swapverse.graph.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.solver.BranchAndBoundSolver.Bound;

class SolverTest {

    // a conflicts with both b and c; b and c are compatible. Greedy takes a (4), optimum is b + c (7).
    private final Cycle a = new Cycle(List.of(1, 2, 3, 4), Set.of(1, 2, 3, 4), 4);
    private final Cycle b = new Cycle(List.of(1, 5, 6), Set.of(1, 5, 6), 3);
    private final Cycle c = new Cycle(List.of(2, 3, 7, 8), Set.of(2, 3, 7, 8), 4);

    private static final List<PackingSolver> EXACT = List.of(
            new BranchAndBoundSolver(),
            new BranchAndBoundSolver(Bound.OWNER_SHARE, false),
            new BranchAndBoundSolver(Bound.REMAINING_WEIGHT, true),
            new BranchAndBoundSolver(Bound.REMAINING_WEIGHT, false));

    @Test
    @DisplayName("Greedy is not optimal on the known counterexample, and reports a gap")
    void greedyCounterexample() {
        Solution s = new GreedySolver().solve(List.of(a, b, c));

        assertEquals(4, s.value());
        assertTrue(s.upperBound() >= 7);
        assertFalse(s.optimalityProven());
    }

    @Test
    @DisplayName("Every Branch and Bound variant proves the optimum on the counterexample")
    void exactOptimum() {
        for (PackingSolver solver : EXACT) {
            Solution s = solver.solve(List.of(a, b, c)).requireValid(List.of(a, b, c));

            assertEquals(7, s.value(), solver.name());
            assertTrue(s.optimalityProven(), solver.name());
            assertEquals(Set.of(b, c), Set.copyOf(s.cycles()), solver.name());
        }
    }

    @Test
    @DisplayName("Empty candidate set scores 0 and is optimal")
    void emptyCandidateSet() {
        for (PackingSolver solver : EXACT) {
            Solution s = solver.solve(List.of());
            assertEquals(0, s.value());
            assertTrue(s.optimalityProven());
        }
    }

    @Test
    @DisplayName("Exact solvers match exhaustive search on 500 random instances; bounds are valid (seed 42)")
    void exactMatchesExhaustiveOracle() {
        Random random = new Random(42);
        for (int trial = 0; trial < 500; trial++) {
            List<Cycle> candidates = Instances.randomCycles(random, 1 + random.nextInt(16), 3 + random.nextInt(12), 4, 20);
            long optimum = Instances.exhaustiveBest(candidates);

            assertTrue(OwnerShareBound.of(candidates) >= optimum, "owner-share bound, trial " + trial);
            Solution greedy = new GreedySolver().solve(candidates).requireValid(candidates);
            assertTrue(greedy.value() <= optimum && optimum <= greedy.upperBound(), "greedy, trial " + trial);
            for (PackingSolver solver : EXACT) {
                Solution s = solver.solve(candidates).requireValid(candidates);
                assertEquals(optimum, s.value(), solver.name() + ", trial " + trial);
                assertTrue(s.optimalityProven());
            }
        }
    }

    @Test
    @DisplayName("Owner-share bound explores fewer nodes than the remaining-weight bound (seed 5)")
    void strongerBoundPrunesMore() {
        Random random = new Random(5);
        long weak = 0;
        long strong = 0;
        for (int trial = 0; trial < 20; trial++) {
            List<Cycle> candidates = Instances.randomCycles(random, 40, 25, 3, 100);
            weak += new BranchAndBoundSolver(Bound.REMAINING_WEIGHT, false).solve(candidates).nodesExplored();
            strong += new BranchAndBoundSolver(Bound.OWNER_SHARE, false).solve(candidates).nodesExplored();
        }
        assertTrue(strong < weak, "strong=" + strong + " weak=" + weak);
    }

    @Test
    @DisplayName("When the budget runs out, a valid solution is returned with optimalityProven = false")
    void timeBudget() {
        List<Cycle> candidates = Instances.randomCycles(new Random(9), 300, 60, 4, 1000);
        Solution s = new BranchAndBoundSolver(Bound.REMAINING_WEIGHT, false)
                .solve(candidates, Budget.of(Duration.ofMillis(50)))
                .requireValid(candidates);

        assertFalse(s.optimalityProven());
        assertTrue(s.value() > 0 && s.upperBound() >= s.value());
        assertTrue(s.elapsed().toMillis() < 5_000, "stopped promptly");
    }
}
