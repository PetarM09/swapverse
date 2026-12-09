package rs.swapverse.graph.solver;

import java.util.List;
import rs.swapverse.graph.Cycle;

/**
 * Chooses cycles without a shared owner so that the sum of their weights is as large as possible.
 * Greedy, Branch and Bound and CP-SAT all implement it, so they can be compared on the same input.
 */
public interface PackingSolver {
    String name();

    Solution solve(List<Cycle> candidates, Budget budget);

    default Solution solve(List<Cycle> candidates) {
        return solve(candidates, Budget.unlimited());
    }
}
