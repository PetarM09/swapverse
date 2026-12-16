package rs.swapverse.solver.ortools;

import com.google.ortools.Loader;
import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.Literal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.PackingSolver;
import rs.swapverse.graph.solver.Solution;

/**
 * Exact solver with OR-Tools CP-SAT: one yes/no variable per cycle, each owner in at most one chosen
 * cycle, and the total weight is maximized. On timeout it returns the best solution with CP-SAT's
 * bound, so the gap is known. With one worker the result is always the same.
 */
public final class CpSatSolver implements PackingSolver {
    private final int workers;

    public CpSatSolver() {
        this(1);
    }

    public CpSatSolver(int workers) {
        if (workers < 1) {
            throw new IllegalArgumentException("workers >= 1");
        }
        this.workers = workers;
        Loader.loadNativeLibraries();
    }

    @Override
    public String name() {
        return "cp-sat" + (workers > 1 ? "-" + workers + "w" : "");
    }

    @Override
    public Solution solve(List<Cycle> candidates, Budget budget) {
        return solve(candidates, budget, List.of());
    }

    /** Starts the search from {@code hint}, a known valid solution. */
    public Solution solve(List<Cycle> candidates, Budget budget, List<Cycle> hint) {
        return solve(candidates, budget, hint, Long.MAX_VALUE);
    }

    /** Stops as soon as a solution worth at least {@code target} is found. */
    public Solution solve(List<Cycle> candidates, Budget budget, List<Cycle> hint, long target) {
        long start = System.nanoTime();
        Set<Cycle> hinted = new HashSet<>(hint);
        CpModel model = new CpModel();
        BoolVar[] x = new BoolVar[candidates.size()];
        long[] weights = new long[candidates.size()];
        Map<Integer, List<Literal>> byOwner = new TreeMap<>();
        for (int i = 0; i < x.length; i++) {
            Cycle c = candidates.get(i);
            x[i] = model.newBoolVar("x_" + c.canonicalKey());
            weights[i] = c.weight();
            for (int owner : c.owners()) {
                byOwner.computeIfAbsent(owner, o -> new ArrayList<>()).add(x[i]);
            }
        }
        for (List<Literal> sharing : byOwner.values()) {
            if (sharing.size() > 1) {
                model.addAtMostOne(sharing);
            }
        }
        model.maximize(LinearExpr.weightedSum(x, weights));
        if (!hinted.isEmpty()) {
            for (int i = 0; i < x.length; i++) {
                model.addHint(x[i], hinted.contains(candidates.get(i)));
            }
        }

        CpSolver solver = new CpSolver();
        solver.getParameters()
                .setMaxTimeInSeconds(Math.min(budget.timeLimit().toMillis() / 1000.0, 1e9))
                .setNumWorkers(workers)
                .setRandomSeed(42);
        CpSolverStatus status = target == Long.MAX_VALUE
                ? solver.solve(model)
                : solver.solve(model, new StopAtTarget(target));

        List<Cycle> chosen = new ArrayList<>();
        long value = 0;
        if (status == CpSolverStatus.OPTIMAL || status == CpSolverStatus.FEASIBLE) {
            for (int i = 0; i < x.length; i++) {
                if (solver.booleanValue(x[i])) {
                    chosen.add(candidates.get(i));
                    value = Math.addExact(value, weights[i]);
                }
            }
        } else if (status != CpSolverStatus.UNKNOWN) {
            throw new IllegalStateException("CP-SAT status " + status);
        }
        boolean proven = status == CpSolverStatus.OPTIMAL;
        long bound = proven ? value : Math.max(value, upperBoundOf(solver, weights));
        return new Solution(name(), chosen, value, bound, proven,
                Duration.ofNanos(System.nanoTime() - start), solver.numBranches());
    }

    private static long upperBoundOf(CpSolver solver, long[] weights) {
        double b = solver.bestObjectiveBound();
        if (Double.isFinite(b)) {
            return (long) Math.floor(b + 1e-6);
        }
        long sum = 0;
        for (long w : weights) {
            sum = Math.addExact(sum, w);
        }
        return sum;
    }
}
