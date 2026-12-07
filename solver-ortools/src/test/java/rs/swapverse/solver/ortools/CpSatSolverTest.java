package rs.swapverse.solver.ortools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.BranchAndBoundSolver;
import rs.swapverse.graph.solver.Instances;
import rs.swapverse.graph.solver.Solution;

class CpSatSolverTest {
    private final CpSatSolver solver = new CpSatSolver();

    @Test
    @DisplayName("Proves the optimum on the greedy counterexample")
    void counterexample() {
        Cycle a = new Cycle(List.of(1, 2, 3, 4), Set.of(1, 2, 3, 4), 4);
        Cycle b = new Cycle(List.of(1, 5, 6), Set.of(1, 5, 6), 3);
        Cycle c = new Cycle(List.of(2, 3, 7, 8), Set.of(2, 3, 7, 8), 4);

        Solution s = solver.solve(List.of(a, b, c)).requireValid(List.of(a, b, c));

        assertEquals(7, s.value());
        assertTrue(s.optimalityProven());
    }

    @Test
    @DisplayName("Empty candidate set scores 0")
    void empty() {
        assertEquals(0, solver.solve(List.of()).value());
    }

    @Test
    @DisplayName("Matches exhaustive search on 200 random instances (seed 42)")
    void matchesExhaustiveOracle() {
        Random random = new Random(42);
        for (int trial = 0; trial < 200; trial++) {
            List<Cycle> candidates = Instances.randomCycles(random, 1 + random.nextInt(16), 3 + random.nextInt(12), 4, 20);

            Solution s = solver.solve(candidates).requireValid(candidates);

            assertEquals(Instances.exhaustiveBest(candidates), s.value(), "trial " + trial);
            assertTrue(s.optimalityProven());
        }
    }

    @Test
    @DisplayName("Matches Branch and Bound on 30 medium instances (seed 43)")
    void matchesBranchAndBound() {
        Random random = new Random(43);
        for (int trial = 0; trial < 30; trial++) {
            List<Cycle> candidates = Instances.randomCycles(random, 60, 40, 3, 1000);
            Solution bnb = new BranchAndBoundSolver().solve(candidates, Budget.of(Duration.ofSeconds(20)));
            Solution cp = solver.solve(candidates, Budget.of(Duration.ofSeconds(20))).requireValid(candidates);

            assertTrue(bnb.optimalityProven() && cp.optimalityProven(), "trial " + trial);
            assertEquals(bnb.value(), cp.value(), "trial " + trial);
        }
    }
}
