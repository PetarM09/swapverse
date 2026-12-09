package rs.swapverse.graph.adaptive;

import java.util.List;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.solver.Budget;

/** Solves one window of the {@link NightlyOptimizer}. */
@FunctionalInterface
public interface WindowSolver {
    List<Cycle> solve(Graph window, Budget budget);
}
