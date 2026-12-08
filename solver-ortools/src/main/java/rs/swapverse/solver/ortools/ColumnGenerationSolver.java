package rs.swapverse.solver.ortools;

import com.google.ortools.Loader;
import com.google.ortools.linearsolver.MPConstraint;
import com.google.ortools.linearsolver.MPObjective;
import com.google.ortools.linearsolver.MPSolver;
import com.google.ortools.linearsolver.MPVariable;
import java.time.Duration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import rs.swapverse.graph.BoundedCycleFinder;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.pricing.PricingSearch;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.Solution;

/**
 * Cycle packing for long cycles (K up to 10) without enumerating all cycles.
 *
 * <ol>
 *   <li><b>Short cycles exactly.</b> All cycles of length at most 3 are enumerated and packed with
 *       CP-SAT. This solution is the starting point, so a larger K can never give a worse result.
 *   <li><b>Column generation.</b> Solve the LP relaxation of the cycle formulation (GLOP) over the
 *       cycles found so far, read the dual price π(u) of every owner and let {@link PricingSearch}
 *       add cycles with W(c) − Σ π(u) &gt; 0. When pricing finds none, the LP value is an upper bound
 *       on the optimum of the whole problem.
 *   <li><b>Reduced-cost enumeration.</b> With LP optimal, every integer solution S satisfies
 *       value(S) ≤ LP + Σ_{c ∈ S} rc(c), and all reduced costs rc(c) are ≤ 0. A cycle with
 *       rc(c) &lt; −(LP − LB), where LB is the short-cycle solution, therefore cannot be part of a
 *       better solution. Pricing collects
 *       all remaining cycles (rc ≥ −(LP − LB)).
 *   <li><b>Integer solve.</b> CP-SAT over those cycles, started from the short-cycle solution. If the
 *       enumeration was complete and CP-SAT proves optimality on that set, the result is a proven
 *       global optimum; otherwise the LP value is reported as the upper bound.
 * </ol>
 */
public final class ColumnGenerationSolver {
    /** Outcome of one run. */
    public record Result(Solution solution, double lpValue, boolean lpProven, int iterations, int columns,
                         boolean enumerationComplete) {}

    private static final int BASE_K = 3;
    private static final double BASE_SHARE = 0.3;
    private static final double GENERATION_SHARE = 0.4;
    private static final double ENUMERATION_SHARE = 0.1;
    private static final int ENUMERATION_CAP = 30_000;

    private final int columnsPerIteration;
    private final CpSatSolver integerSolver;

    public ColumnGenerationSolver() {
        this(200, 1);
    }

    public ColumnGenerationSolver(int columnsPerIteration, int workers) {
        this.columnsPerIteration = columnsPerIteration;
        this.integerSolver = new CpSatSolver(workers);
        Loader.loadNativeLibraries();
    }

    public String name() {
        return "colgen";
    }

    public Result solve(Graph graph, int k, Budget budget) {
        long start = System.nanoTime();
        long total = budget.timeLimit().toNanos();
        long baseEnd = start + (long) (total * BASE_SHARE);
        long generationEnd = start + (long) (total * (BASE_SHARE + GENERATION_SHARE));
        long enumerationEnd = start + (long) (total * (BASE_SHARE + GENERATION_SHARE + ENUMERATION_SHARE));
        long deadline = start + total;

        // 0. Short cycles exactly: every cycle of length <= BASE_K and the best packing of them.
        List<Cycle> base = BoundedCycleFinder.find(graph, Math.min(k, BASE_K));
        Solution baseSolution = integerSolver.solve(base, Budget.of(until(baseEnd)));
        if (k <= BASE_K) {
            Solution s = rename(baseSolution, start);
            return new Result(s, Double.NaN, false, 0, base.size(), true);
        }

        // 1. Column generation for longer cycles, starting from all short ones.
        Map<String, Cycle> columns = new LinkedHashMap<>();
        Map<Integer, Double> duals = Map.of();
        double lpValue = 0;
        boolean lpProven = false;
        int iterations = 0;
        LpMaster lp = new LpMaster();
        try {
            base.forEach(c -> {
                columns.put(c.canonicalKey(), c);
                lp.add(c);
            });
            if (!base.isEmpty()) {
                lpValue = lp.solve();
                duals = lp.duals();
            }
            while (System.nanoTime() < generationEnd) {
                iterations++;
                PricingSearch.Result priced = PricingSearch.find(graph, k, duals, columnsPerIteration, until(generationEnd));
                int added = 0;
                for (Cycle c : priced.cycles()) {
                    if (columns.putIfAbsent(c.canonicalKey(), c) == null) {
                        lp.add(c);
                        added++;
                    }
                }
                if (added == 0) {
                    lpProven = priced.complete();
                    break;
                }
                lpValue = lp.solve();
                duals = lp.duals();
            }
        } finally {
            lp.close();
        }

        // 2. Every cycle that can still improve on the short-cycle solution (reduced-cost fixing).
        long lowerBound = baseSolution.value();
        boolean enumerationComplete = false;
        if (lpProven) {
            double gap = lpValue - lowerBound;
            PricingSearch.Result near = PricingSearch.find(graph, k, duals, ENUMERATION_CAP, -gap - 1e-6, until(enumerationEnd));
            enumerationComplete = near.complete() && near.cycles().size() < ENUMERATION_CAP;
            near.cycles().forEach(c -> columns.putIfAbsent(c.canonicalKey(), c));
        }

        // 3. Integer solve, started from the short-cycle solution, never returning anything worse.
        List<Cycle> candidates = List.copyOf(columns.values());
        Solution integer = integerSolver.solve(candidates, Budget.of(until(deadline)), baseSolution.cycles());
        if (integer.value() < baseSolution.value()) {
            integer = baseSolution;
        }
        boolean proven = enumerationComplete && integer.optimalityProven();
        long upper = trivialBound(graph);
        if (lpProven) {
            upper = Math.min(upper, (long) Math.floor(lpValue + 1e-6));
        }
        upper = proven ? integer.value() : Math.max(upper, integer.value());
        Solution solution = new Solution(name(), integer.cycles(), integer.value(), upper, integer.value() == upper,
                Duration.ofNanos(System.nanoTime() - start), integer.nodesExplored());
        return new Result(solution, lpValue, lpProven, iterations, candidates.size(), enumerationComplete);
    }

    private Solution rename(Solution s, long start) {
        return new Solution(name(), s.cycles(), s.value(), s.upperBound(), s.optimalityProven(),
                Duration.ofNanos(System.nanoTime() - start), s.nodesExplored());
    }

    private static Duration until(long deadline) {
        return Duration.ofNanos(Math.max(deadline - System.nanoTime(), 1_000_000L));
    }

    /** LP relaxation of the cycle formulation; columns are added in place and the LP is re-solved. */
    private static final class LpMaster {
        private final MPSolver lp = MPSolver.createSolver("GLOP");
        private final MPObjective objective = lp.objective();
        private final Map<Integer, MPConstraint> byOwner = new TreeMap<>();

        LpMaster() {
            objective.setMaximization();
        }

        void add(Cycle c) {
            MPVariable x = lp.makeNumVar(0, 1, "x_" + c.canonicalKey());
            objective.setCoefficient(x, c.weight());
            for (int owner : c.owners()) {
                byOwner.computeIfAbsent(owner, o -> lp.makeConstraint(Double.NEGATIVE_INFINITY, 1, "u_" + o)).setCoefficient(x, 1);
            }
        }

        double solve() {
            MPSolver.ResultStatus status = lp.solve();
            if (status != MPSolver.ResultStatus.OPTIMAL) {
                throw new IllegalStateException("LP status " + status);
            }
            return objective.value();
        }

        /** Dual price of every owner constraint, π(u) >= 0. */
        Map<Integer, Double> duals() {
            Map<Integer, Double> duals = new HashMap<>();
            byOwner.forEach((owner, constraint) -> duals.put(owner, Math.max(0, constraint.dualValue())));
            return duals;
        }

        void close() {
            lp.delete();
        }
    }

    /**
     * Each owner in a cycle receives exactly one listing, over one incoming edge, so the optimum is at
     * most the sum over owners of their best incoming edge. Valid even when pricing did not finish.
     */
    static long trivialBound(Graph graph) {
        Map<Integer, Long> bestIncoming = new HashMap<>();
        for (int v : graph.vertices()) {
            for (Graph.Edge e : graph.outgoing(v)) {
                bestIncoming.merge(graph.owner(e.to()), e.weight(), Math::max);
            }
        }
        long sum = 0;
        for (long w : bestIncoming.values()) {
            sum = Math.addExact(sum, w);
        }
        return sum;
    }
}
