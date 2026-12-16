package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import rs.swapverse.graph.Cycle;

/**
 * Exact solver without external libraries. Cycles are sorted by weight, and for each one the search
 * first tries to take it, then to skip it. A branch is cut when it cannot beat the best solution
 * found so far. Greedy gives the starting solution, and every component of the conflict graph is
 * solved on its own. If time runs out, the best solution found is returned without a proof.
 */
public final class BranchAndBoundSolver implements PackingSolver {
    private final Bound bound;
    private final boolean decompose;

    public BranchAndBoundSolver() {
        this(Bound.OWNER_SHARE, true);
    }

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
