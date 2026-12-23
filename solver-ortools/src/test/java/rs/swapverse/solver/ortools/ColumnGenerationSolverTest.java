package rs.swapverse.solver.ortools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.BoundedCycleFinder;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.Solution;

class ColumnGenerationSolverTest {
    private static final int K = 5;

    @Test
    @DisplayName("Finds the optimum on 20 random markets (seed 44)")
    void matchesCpSat() {
        Random random = new Random(44);
        for (int i = 0; i < 20; i++) {
            Graph market = randomMarket(random, 25, 0.12);
            long optimum = optimum(market);
            Solution s = new ColumnGenerationSolver().solve(market, K, Budget.of(Duration.ofSeconds(10))).solution();
            assertEquals(optimum, s.value());
        }
    }

    @Test
    @DisplayName("When time runs out, the solution is still valid and the bound still holds")
    void shortBudget() {
        Graph market = randomMarket(new Random(45), 60, 0.06);
        long optimum = optimum(market);
        for (int millis : new int[] {1, 5, 20, 80}) {
            Solution s = new ColumnGenerationSolver().solve(market, K, Budget.of(Duration.ofMillis(millis))).solution();
            assertTrue(s.value() <= optimum && optimum <= s.upperBound(), millis + " ms: " + s);
            s.requireValid(s.cycles());
        }
    }

    private static long optimum(Graph market) {
        List<Cycle> all = BoundedCycleFinder.find(market, K);
        Solution s = new CpSatSolver().solve(all, Budget.unlimited());
        assertTrue(s.optimalityProven());
        return s.value();
    }

    private static Graph randomMarket(Random random, int listings, double density) {
        Graph g = new Graph();
        for (int v = 0; v < listings; v++) {
            g.vertex(v, random.nextInt(listings)); // some owners get several listings
        }
        for (int a = 0; a < listings; a++) {
            for (int b = 0; b < listings; b++) {
                if (g.owner(a) != g.owner(b) && random.nextDouble() < density) {
                    g.edge(a, b, 2L * listings + 2 + random.nextInt(3));
                }
            }
        }
        return g;
    }
}
