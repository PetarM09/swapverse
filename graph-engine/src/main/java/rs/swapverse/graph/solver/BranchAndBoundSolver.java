package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import rs.swapverse.graph.Cycle;

/**
 * Exact solver A3 without external dependencies: depth-first Branch and Bound over the candidate
 * cycles, per connected component of the conflict graph.
 *
 * <p>Search: candidates are sorted by decreasing weight; at depth i the solver first tries to take
 * cycle i (if none of its owners is used yet), then to skip it. The incumbent starts as the greedy
 * solution. A node is pruned when {@code value + bound(remaining) ≤ best}; since weights are
 * integers, only strictly better solutions are searched for.
 *
 * <p>Bounds ({@link Bound}):
 *
 * <ul>
 *   <li>{@code REMAINING_WEIGHT}: sum of the weights of all remaining cycles (the prototype bound;
 *       ignores conflicts).
 *   <li>{@code OWNER_SHARE}: {@link OwnerShareBound} over the remaining cycles that are still
 *       compatible with the chosen ones. Never weaker, usually much stronger.
 * </ul>
 *
 * <p>The worst case remains exponential (the problem is NP-hard for K ≥ 3). If the budget runs out,
 * the best solution found is returned with {@code optimalityProven = false} and an upper bound from
 * the root bounds of unfinished components.
 */
public final class BranchAndBoundSolver implements PackingSolver {
    private final Bound bound;
    private final boolean decompose;

    /** Strong bound with component decomposition: the recommended configuration. */
    public BranchAndBoundSolver() {
        this(Bound.OWNER_SHARE, true);
    }

    /** Configurable variant for experiments (SW-12.3, SW-12.5). */
    public BranchAndBoundSolver(Bound bound, boolean decompose) {
        this.bound = bound;
        this.decompose = decompose;
    }

    @Override
    public String name() {
        return "bnb-" + bound.name().toLowerCase() + (decompose ? "-decomposed" : "");
    }

    @Override
    public Solution solve(List<Cycle> candidates, Budget budget) {
        long start = System.nanoTime();
        long deadline = budget.deadlineFrom(start);
        List<List<Cycle>> parts = decompose ? ConflictIndex.split(candidates) : List.of(candidates);
        List<Cycle> chosen = new ArrayList<>();
        long value = 0;
        long upper = 0;
        long nodes = 0;
        boolean proven = true;
        for (List<Cycle> part : parts) {
            BranchAndBoundSearch search = new BranchAndBoundSearch(part, bound, deadline);
            search.run();
            chosen.addAll(search.bestCycles());
            value = Math.addExact(value, search.best);
            upper = Math.addExact(upper, search.timedOut ? Math.max(search.best, search.rootBound) : search.best);
            nodes += search.nodes;
            proven &= !search.timedOut;
        }
        return new Solution(name(), chosen, value, upper, proven, Duration.ofNanos(System.nanoTime() - start), nodes);
    }
}
