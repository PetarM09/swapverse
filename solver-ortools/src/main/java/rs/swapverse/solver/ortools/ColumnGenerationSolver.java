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
import rs.swapverse.graph.solver.GreedySolver;
import rs.swapverse.graph.solver.Solution;

/**
 * Cycle packing for long cycles (K up to 10) without enumerating all cycles.
 *
 * <ol>
 *   <li><b>Column generation.</b> Solve the LP relaxation of the cycle formulation (GLOP) over the
 *       cycles found so far, read the dual price π(u) of every owner and let {@link PricingSearch}
 *       add cycles with W(c) − Σ π(u) &gt; 0. When pricing finds none, the LP value is an upper bound
 *       on the optimum of the whole problem.
 *   <li><b>First integer solution.</b> Greedy over the generated cycles gives a lower bound LB.
 *   <li><b>Reduced-cost enumeration.</b> With LP optimal, every integer solution S satisfies
 *       value(S) ≤ LP + Σ_{c ∈ S} rc(c), and all reduced costs rc(c) are ≤ 0. A cycle with
 *       rc(c) &lt; −(LP − LB) therefore cannot be part of a solution better than LB. Pricing collects
 *       all remaining cycles (rc ≥ −(LP − LB)).
 *   <li><b>Integer solve.</b> CP-SAT over those cycles, started from the greedy solution. If the
 *       enumeration was complete and CP-SAT proves optimality on that set, the result is a proven
 *       global optimum; otherwise the LP value is reported as the upper bound.
 * </ol>
 */
public final class ColumnGenerationSolver {
    /** Outcome of one run. */
    public record Result(Solution solution, double lpValue, boolean lpProven, int iterations, int columns,
                         boolean enumerationComplete) {}

    private static final double GENERATION_SHARE = 0.5;
    private static final double ENUMERATION_SHARE = 0.2;
    private static final int ENUMERATION_CAP = 30_000;

    private final int columnsPerIteration;
    private final CpSatSolver integerSolver;

    public ColumnGenerationSolver() {
        this(50, 1);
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
        long generationEnd = start + (long) (total * GENERATION_SHARE);
        long enumerationEnd = start + (long) (total * (GENERATION_SHARE + ENUMERATION_SHARE));
        long deadline = start + total;

        // 1. Column generation.
        Map<String, Cycle> columns = new LinkedHashMap<>();
        Map<Integer, Double> duals = Map.of();
        double lpValue = 0;
        boolean lpProven = false;
        int iterations = 0;
        while (System.nanoTime() < generationEnd) {
            iterations++;
            PricingSearch.Result priced = PricingSearch.find(graph, k, duals, columnsPerIteration, until(generationEnd));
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

        // 2. First integer solution.
        List<Cycle> greedy = new GreedySolver().solve(List.copyOf(columns.values())).cycles();
        long lowerBound = greedy.stream().mapToLong(Cycle::weight).sum();

        // 3. Every cycle that can still improve on the greedy solution.
        boolean enumerationComplete = false;
        if (lpProven) {
            double gap = lpValue - lowerBound;
            PricingSearch.Result near = PricingSearch.find(graph, k, duals, ENUMERATION_CAP, -gap - 1e-6, until(enumerationEnd));
            enumerationComplete = near.complete() && near.cycles().size() < ENUMERATION_CAP;
            near.cycles().forEach(c -> columns.putIfAbsent(c.canonicalKey(), c));
        }

        // 4. Integer solve.
        List<Cycle> candidates = List.copyOf(columns.values());
        Solution integer = integerSolver.solve(candidates, Budget.of(until(deadline)), greedy);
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

    private static Duration until(long deadline) {
        return Duration.ofNanos(Math.max(deadline - System.nanoTime(), 1_000_000L));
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
