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
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.pricing.PricingSearch;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.Solution;

/**
 * Cycle packing for long cycles (K up to 10) without enumerating all cycles: column generation on
 * the cycle formulation, followed by an integer solve over the generated cycles (price-and-branch).
 *
 * <ol>
 *   <li>Solve the LP relaxation (0 ≤ x_c ≤ 1, Σ_{c ∋ u} x_c ≤ 1) over the cycles found so far (GLOP)
 *       and read the dual price π(u) of every owner constraint.
 *   <li>{@link PricingSearch} looks for cycles with W(c) − Σ π(u) &gt; 0 and adds them.
 *   <li>Repeat until pricing finds none. The LP value is then an upper bound on the optimum of the
 *       whole problem, not only of the generated cycles.
 *   <li>CP-SAT chooses the best integer packing among the generated cycles. Its value is a lower
 *       bound; the gap to the LP bound is reported, so the result is never called optimal without
 *       proof.
 * </ol>
 */
public final class ColumnGenerationSolver {
    /** Outcome of one run. */
    public record Result(Solution solution, double lpValue, boolean lpProven, int iterations, int columns) {}

    private static final double PRICING_SHARE = 0.6;

    private final int columnsPerIteration;
    private final long pricingNodeLimit;
    private final CpSatSolver integerSolver;

    public ColumnGenerationSolver() {
        this(50, 50_000_000L, 1);
    }

    public ColumnGenerationSolver(int columnsPerIteration, long pricingNodeLimit, int workers) {
        this.columnsPerIteration = columnsPerIteration;
        this.pricingNodeLimit = pricingNodeLimit;
        this.integerSolver = new CpSatSolver(workers);
        Loader.loadNativeLibraries();
    }

    public String name() {
        return "colgen";
    }

    public Result solve(Graph graph, int k, Budget budget) {
        long start = System.nanoTime();
        long deadline = start + budget.timeLimit().toNanos();
        // Column generation may use at most this share of the budget; the rest is kept for the integer solve.
        long pricingDeadline = start + (long) (budget.timeLimit().toNanos() * PRICING_SHARE);
        Map<String, Cycle> columns = new LinkedHashMap<>();
        Map<Integer, Double> duals = Map.of();
        double lpValue = Double.POSITIVE_INFINITY;
        boolean lpProven = false;
        int iterations = 0;
        while (System.nanoTime() < pricingDeadline) {
            iterations++;
            PricingSearch.Result priced = PricingSearch.find(graph, k, duals, columnsPerIteration, pricingNodeLimit);
            int added = 0;
            for (Cycle c : priced.cycles()) {
                if (columns.putIfAbsent(c.canonicalKey(), c) == null) {
                    added++;
                }
            }
            if (added == 0) {
                lpProven = priced.complete();
                break;
            }
            Lp lp = solveLp(List.copyOf(columns.values()));
            lpValue = lp.value;
            duals = lp.duals;
        }
        if (columns.isEmpty()) {
            lpValue = 0;
        }
        List<Cycle> candidates = List.copyOf(columns.values());
        Duration left = Duration.ofNanos(Math.max(deadline - System.nanoTime(), 1_000_000L));
        Solution integer = integerSolver.solve(candidates, Budget.of(left));
        long upper = trivialBound(graph);
        if (lpProven) {
            upper = Math.min(upper, (long) Math.floor(lpValue + 1e-6));
        }
        upper = Math.max(upper, integer.value());
        Solution solution = new Solution(name(), integer.cycles(), integer.value(), upper, integer.value() == upper,
                Duration.ofNanos(System.nanoTime() - start), integer.nodesExplored());
        return new Result(solution, lpValue, lpProven, iterations, candidates.size());
    }

    private record Lp(double value, Map<Integer, Double> duals) {}

    private static Lp solveLp(List<Cycle> cycles) {
        MPSolver lp = MPSolver.createSolver("GLOP");
        MPObjective objective = lp.objective();
        Map<Integer, MPConstraint> byOwner = new TreeMap<>();
        for (Cycle c : cycles) {
            MPVariable x = lp.makeNumVar(0, 1, "x_" + c.canonicalKey());
            objective.setCoefficient(x, c.weight());
            for (int owner : c.owners()) {
                byOwner.computeIfAbsent(owner, o -> lp.makeConstraint(Double.NEGATIVE_INFINITY, 1, "u_" + o)).setCoefficient(x, 1);
            }
        }
        objective.setMaximization();
        MPSolver.ResultStatus status = lp.solve();
        if (status != MPSolver.ResultStatus.OPTIMAL) {
            throw new IllegalStateException("LP status " + status);
        }
        Map<Integer, Double> duals = new HashMap<>();
        byOwner.forEach((owner, constraint) -> duals.put(owner, Math.max(0, constraint.dualValue())));
        double value = objective.value();
        lp.delete();
        return new Lp(value, duals);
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
