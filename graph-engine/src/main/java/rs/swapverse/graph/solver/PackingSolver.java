package rs.swapverse.graph.solver;

import java.util.List;
import rs.swapverse.graph.Cycle;

/**
 * Chooses pairwise owner-disjoint cycles that maximize the sum of their weights (weighted set
 * packing, the cycle formulation of SW-07.5). All solvers share this interface so that Greedy,
 * Branch and Bound, CP-SAT and local search are compared on identical inputs and budgets.
 */
public interface PackingSolver {
    String name();

    /** Solves the packing problem over {@code candidates} within {@code budget}. */
    Solution solve(List<Cycle> candidates, Budget budget);

    default Solution solve(List<Cycle> candidates) {
        return solve(candidates, Budget.unlimited());
    }
}
