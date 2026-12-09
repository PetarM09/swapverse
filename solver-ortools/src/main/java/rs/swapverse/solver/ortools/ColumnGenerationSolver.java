package rs.swapverse.solver.ortools;

import com.google.ortools.Loader;
import com.google.ortools.linearsolver.MPConstraint;
import com.google.ortools.linearsolver.MPObjective;
import com.google.ortools.linearsolver.MPSolver;
import com.google.ortools.linearsolver.MPVariable;
import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import rs.swapverse.graph.BoundedCycleFinder;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Edge;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.pricing.PricingResult;
import rs.swapverse.graph.pricing.PricingSearch;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.Solution;

/**
 * Cycle packing for long cycles (K up to 10) without enumerating all cycles.
 *
 * <ol>
 *   <li><b>Short cycles.</b> For K &le; 3 all cycles are enumerated and packed with CP-SAT. For a
 *       larger K the heaviest cycles of length at most 3 (up to a cap, since their number grows
 *       quickly with market density) only seed the LP.
 *   <li><b>Column generation.</b> Solve the LP relaxation of the cycle formulation (GLOP) over the
 *       cycles found so far, read the dual price π(u) of every owner and let {@link PricingSearch}
 *       add cycles with W(c) − Σ π(u) &gt; 0. A fast heuristic search is tried first and the exact one
 *       only when it finds nothing. When the exact search finds none, the LP value is an upper bound
 *       on the optimum of the whole problem; before that, every complete exact round still gives the
 *       Lagrangian bound LP + (owners / 2) · max rc.
 *   <li><b>LP diving.</b> Cycles the LP takes more than half of are fixed to 1 and the LP is re-solved until its
 *       solution is integral, pricing new cycles among the owners not fixed yet before each step. This
 *       incumbent LB is usually very close to the LP value.
 *   <li><b>Early stop.</b> If the incumbent is within the acceptable gap of the LP bound, it is
 *       returned right away.
 *   <li><b>Reduced-cost enumeration.</b> With LP optimal, every integer solution S satisfies
 *       value(S) ≤ LP + Σ_{c ∈ S} rc(c), and all reduced costs rc(c) are ≤ 0. A cycle with
 *       rc(c) &lt; −(LP − LB) therefore cannot be part of a better solution. Pricing collects
 *       all remaining cycles (rc ≥ −(LP − LB)).
 *   <li><b>Integer solve.</b> CP-SAT over those cycles only, started from the incumbent. If the
 *       enumeration was complete and CP-SAT proves optimality on that set, the result is a proven
 *       global optimum; otherwise the LP value is reported as the upper bound.
 * </ol>
 */
public final class ColumnGenerationSolver {
    /** Outcome of one run. */
    public record Result(Solution solution, double lpValue, boolean lpProven, int iterations, int columns,
                         boolean enumerationComplete) {}

    private static final int BASE_K = 3;
    private static final double BASE_SHARE = 0.1;
    private static final double GENERATION_SHARE = 0.5;
    private static final double SUPPORT_SHARE = 0.15;
    private static final double ENUMERATION_SHARE = 0.05;
    private static final int ENUMERATION_CAP = 30_000;
    private static final int BASE_CAP = 2_000;
    private static final int BEAM = 3;

    private final int columnsPerIteration;
    private final CpSatSolver integerSolver;

    /** 200 cycles per pricing round; CP-SAT uses every available core. */
    public ColumnGenerationSolver() {
        this(200, Runtime.getRuntime().availableProcessors());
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
        return solve(graph, k, budget, 0);
    }

    /**
     * Like {@link #solve(Graph, int, Budget)}, but stops as soon as the incumbent is within
     * {@code acceptableGap} of the proven LP bound. With weights M + level, a gap below M means
     * that no solution can include more traders than the one returned.
     */
    public Result solve(Graph graph, int k, Budget budget, long acceptableGap) {
        long start = System.nanoTime();
        long total = budget.timeLimit().toNanos();
        long baseEnd = start + (long) (total * BASE_SHARE);
        long generationEnd = start + (long) (total * (BASE_SHARE + GENERATION_SHARE));
        long supportEnd = start + (long) (total * (BASE_SHARE + GENERATION_SHARE + SUPPORT_SHARE));
        long enumerationEnd = start + (long) (total * (BASE_SHARE + GENERATION_SHARE + SUPPORT_SHARE + ENUMERATION_SHARE));
        long deadline = start + total;

        // 0. Short cycles. For K <= BASE_K they are the whole problem and are packed exactly.
        if (k <= BASE_K) {
            List<Cycle> all = BoundedCycleFinder.find(graph, k);
            Solution s = rename(integerSolver.solve(all, Budget.of(until(deadline))), start);
            return new Result(s, Double.NaN, false, 0, all.size(), true);
        }
        //    Otherwise the heaviest of them (at most BASE_CAP) only seed the LP.
        List<Cycle> base = PricingSearch.find(graph, BASE_K, Map.of(), BASE_CAP, Double.NEGATIVE_INFINITY,
                until(baseEnd)).cycles();

        // 1. Column generation for longer cycles, starting from the short ones.
        Map<String, Cycle> columns = new LinkedHashMap<>();
        Map<Integer, Double> duals = Map.of();
        double lpValue = 0;
        boolean lpProven = false;
        int iterations = 0;
        long maxCycles = graph.vertices().stream().map(graph::owner).distinct().count() / 2;
        double lagrangeBound = Double.POSITIVE_INFINITY;
        LpMaster lp = new LpMaster();
        Solution incumbent = new Solution(name(), List.of(), 0, 0, false, Duration.ZERO, 0);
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
                // Cheap heuristic pricing first; the exact search only when it finds nothing.
                int added = addNew(PricingSearch.findGreedy(graph, k, duals, columnsPerIteration, BEAM,
                        until(generationEnd)), columns, lp);
                if (added == 0) {
                    PricingResult exact = PricingSearch.find(graph, k, duals, columnsPerIteration, until(generationEnd));
                    added = addNew(exact, columns, lp);
                    if (exact.complete() && added > 0) {
                        // Every cycle has rc <= the best one found, and a solution has at most maxCycles cycles.
                        double bestRc = reducedCost(exact.cycles().getFirst(), duals);
                        lagrangeBound = Math.min(lagrangeBound, lpValue + maxCycles * bestRc);
                    }
                    if (added == 0) {
                        lpProven = exact.complete();
                        break;
                    }
                }
                lpValue = lp.solve();
                duals = lp.duals();
            }
            // 2. A better lower bound by LP diving: repeatedly fix the cycles the LP takes (almost)
            //    fully and re-solve, until the LP solution is integral.
            if (!columns.isEmpty()) {
                List<Cycle> dived = lp.dive(supportEnd, diveRepricer(graph, k, columns, supportEnd));
                long value = dived.stream().mapToLong(Cycle::weight).sum();
                if (value > incumbent.value()) {
                    incumbent = new Solution("dive", dived, value, Math.max(value, incumbent.upperBound()), false, Duration.ZERO, 0);
                }
            }
        } finally {
            lp.close();
        }

        long floorLp = lpProven ? (long) Math.floor(lpValue + 1e-6) : Long.MAX_VALUE;
        if (lpProven && floorLp - incumbent.value() <= acceptableGap) {
            Solution s = new Solution(name(), incumbent.cycles(), incumbent.value(), Math.max(floorLp, incumbent.value()),
                    incumbent.value() >= floorLp, Duration.ofNanos(System.nanoTime() - start), 0)
                    .requireValid(List.copyOf(columns.values()));
            return new Result(s, lpValue, true, iterations, columns.size(), false);
        }

        // 3. Every cycle that can still improve on the incumbent (reduced-cost fixing).
        long lowerBound = incumbent.value();
        boolean enumerationComplete = false;
        if (lpProven) {
            double gap = lpValue - lowerBound;
            PricingResult near = PricingSearch.find(graph, k, duals, ENUMERATION_CAP, -gap - 1e-6, until(enumerationEnd));
            enumerationComplete = near.complete() && near.cycles().size() < ENUMERATION_CAP;
            near.cycles().forEach(c -> columns.putIfAbsent(c.canonicalKey(), c));
        }

        // 4. Integer solve over the cycles that can still improve on the incumbent, started from it,
        //    never returning anything worse.
        List<Cycle> candidates = lpProven
                ? improving(columns.values(), duals, lpValue - lowerBound, incumbent.cycles())
                : List.copyOf(columns.values());
        long target = lpProven ? Math.max(floorLp - acceptableGap, 0) : Long.MAX_VALUE;
        Solution integer = integerSolver.solve(candidates, Budget.of(until(deadline)), incumbent.cycles(), target);
        if (integer.value() < incumbent.value()) {
            integer = incumbent;
        }
        boolean proven = enumerationComplete && integer.optimalityProven();
        long upper = trivialBound(graph);
        if (lpProven) {
            upper = Math.min(upper, (long) Math.floor(lpValue + 1e-6));
        } else if (lagrangeBound < upper) {
            upper = (long) Math.floor(lagrangeBound + 1e-6);
        }
        upper = proven ? integer.value() : Math.max(upper, integer.value());
        Solution solution = new Solution(name(), integer.cycles(), integer.value(), upper, integer.value() == upper,
                Duration.ofNanos(System.nanoTime() - start), integer.nodesExplored())
                .requireValid(List.copyOf(columns.values()));
        return new Result(solution, lpValue, lpProven, iterations, candidates.size(), enumerationComplete);
    }

    private static int addNew(PricingResult priced, Map<String, Cycle> columns, LpMaster lp) {
        int added = 0;
        for (Cycle c : priced.cycles()) {
            if (columns.putIfAbsent(c.canonicalKey(), c) == null) {
                lp.add(c);
                added++;
            }
        }
        return added;
    }

    private static double reducedCost(Cycle c, Map<Integer, Double> duals) {
        return c.weight() - c.owners().stream().mapToDouble(o -> duals.getOrDefault(o, 0.0)).sum();
    }

    /** Cycles with reduced cost at least −gap, plus the hint; the rest cannot beat the lower bound. */
    private static List<Cycle> improving(Collection<Cycle> columns, Map<Integer, Double> duals, double gap, List<Cycle> hint) {
        Map<String, Cycle> kept = new LinkedHashMap<>();
        hint.forEach(c -> kept.put(c.canonicalKey(), c));
        for (Cycle c : columns) {
            double rc = reducedCost(c, duals);
            if (rc >= -gap - 1e-6) {
                kept.putIfAbsent(c.canonicalKey(), c);
            }
        }
        return List.copyOf(kept.values());
    }

    private Solution rename(Solution s, long start) {
        return new Solution(name(), s.cycles(), s.value(), s.upperBound(), s.optimalityProven(),
                Duration.ofNanos(System.nanoTime() - start), s.nodesExplored());
    }

    private static Duration until(long deadline) {
        return Duration.ofNanos(Math.max(deadline - System.nanoTime(), 1_000_000L));
    }

    /** New cycles among owners not yet used, under the given duals (empty if there are none). */
    @FunctionalInterface
    private interface Repricer {
        List<Cycle> price(Map<Integer, Double> duals, Set<Integer> usedOwners);
    }

    /**
     * Repricer for the dive: heuristic pricing on the graph without the listings of owners already
     * fixed. Only cycles that are not columns yet are returned (and recorded in {@code columns}).
     */
    private Repricer diveRepricer(Graph graph, int k, Map<String, Cycle> columns, long deadline) {
        Graph residual = new Graph();
        Map<Integer, List<Integer>> listingsOf = new HashMap<>();
        for (int v : graph.vertices()) {
            residual.vertex(v, graph.owner(v));
            listingsOf.computeIfAbsent(graph.owner(v), o -> new ArrayList<>()).add(v);
        }
        for (int v : graph.vertices()) {
            for (Edge e : graph.outgoing(v)) {
                residual.edge(v, e.to(), e.weight());
            }
        }
        Set<Integer> removed = new HashSet<>();
        return (duals, usedOwners) -> {
            for (int owner : usedOwners) {
                if (removed.add(owner)) {
                    listingsOf.getOrDefault(owner, List.of()).forEach(residual::removeVertex);
                }
            }
            if (residual.edgeCount() == 0 || System.nanoTime() >= deadline) {
                return List.of();
            }
            List<Cycle> fresh = new ArrayList<>();
            for (Cycle c : PricingSearch.findGreedy(residual, k, duals, columnsPerIteration, BEAM, until(deadline)).cycles()) {
                if (columns.putIfAbsent(c.canonicalKey(), c) == null) {
                    fresh.add(c);
                }
            }
            return fresh;
        };
    }

    /** LP relaxation of the cycle formulation; columns are added in place and the LP is re-solved. */
    private static final class LpMaster {
        private final MPSolver lp = MPSolver.createSolver("GLOP");
        private final MPObjective objective = lp.objective();
        private final Map<Integer, MPConstraint> byOwner = new TreeMap<>();
        private final List<MPVariable> vars = new ArrayList<>();
        private final List<Cycle> cycles = new ArrayList<>();

        LpMaster() {
            objective.setMaximization();
        }

        void add(Cycle c) {
            MPVariable x = lp.makeNumVar(0, 1, "x_" + c.canonicalKey());
            objective.setCoefficient(x, c.weight());
            for (int owner : c.owners()) {
                byOwner.computeIfAbsent(owner, o -> lp.makeConstraint(Double.NEGATIVE_INFINITY, 1, "u_" + o)).setCoefficient(x, 1);
            }
            vars.add(x);
            cycles.add(c);
        }

        /**
         * LP diving: fix every cycle with x &gt; 0.5 to 1, or else the one with the largest fractional
         * x, re-solve, and repeat until the LP solution is integral or time runs out. Fixed cycles are
         * kept owner-disjoint, so the LP stays feasible. Before each step {@code repricer} may add cycles among the
         * owners not fixed yet, so the dive is not limited to the columns generated so far. Bounds
         * are restored afterwards.
         */
        List<Cycle> dive(long deadline, Repricer repricer) {
            List<Integer> fixed = new ArrayList<>();
            Set<Integer> usedOwners = new HashSet<>();
            try {
                while (System.nanoTime() < deadline) {
                    solve();
                    List<Cycle> priced = repricer.price(duals(), usedOwners);
                    if (!priced.isEmpty()) {
                        priced.forEach(this::add);
                        solve();
                    }
                    double[] x = new double[vars.size()];
                    for (int i = 0; i < x.length; i++) {
                        x[i] = vars.get(i).solutionValue(); // read all values before changing the model
                    }
                    List<Integer> above = new ArrayList<>();
                    int fractional = -1;
                    for (int i = 0; i < x.length; i++) {
                        if (vars.get(i).lb() >= 1 || !Collections.disjoint(usedOwners, cycles.get(i).owners())) {
                            continue;
                        }
                        if (x[i] > 0.5) {
                            above.add(i);
                        } else if (x[i] > 1e-6 && (fractional < 0 || x[i] > x[fractional])) {
                            fractional = i;
                        }
                    }
                    // Within LP tolerances two cycles slightly above 0.5 may still share an owner, so the
                    // largest ones are fixed first and any cycle that conflicts with them is skipped.
                    above.sort((a, b) -> Double.compare(x[b], x[a]));
                    if (above.isEmpty()) {
                        if (fractional < 0) {
                            break; // integral
                        }
                        above.add(fractional);
                    }
                    for (int i : above) {
                        if (Collections.disjoint(usedOwners, cycles.get(i).owners())) {
                            vars.get(i).setLb(1);
                            fixed.add(i);
                            usedOwners.addAll(cycles.get(i).owners());
                        }
                    }
                }
                List<Cycle> chosen = new ArrayList<>();
                Set<Integer> owners = new HashSet<>();
                for (int i : fixed) {
                    if (Collections.disjoint(owners, cycles.get(i).owners())) {
                        owners.addAll(cycles.get(i).owners());
                        chosen.add(cycles.get(i));
                    }
                }
                return chosen;
            } finally {
                fixed.forEach(i -> vars.get(i).setLb(0));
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
            for (Edge e : graph.outgoing(v)) {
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
