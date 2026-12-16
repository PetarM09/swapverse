package rs.swapverse.graph.adaptive;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.weight.MarketState;

/**
 * Nightly optimization of the listings that stayed free during the day. A small region is solved
 * whole. A larger one is not split by fixed borders, because a cycle across a border would be lost;
 * instead it is improved window by window, where a window is a group of owners linked by edges. A
 * window's new solution is taken only if more people trade, or as many with a better fit, so the
 * result never gets worse. At the end the same is done for listings that connect two regions.
 */
public final class NightlyOptimizer {
    private static final double NATIONAL_SHARE = 0.2;

    private final MarketState market;
    private final WindowSolver solver;
    private final int windowSize;
    private final int coverage;

    public NightlyOptimizer(MarketState market, WindowSolver solver, int windowSize, int coverage) {
        if (windowSize < 2 || coverage < 1) {
            throw new IllegalArgumentException("windowSize >= 2 and coverage >= 1");
        }
        this.market = market;
        this.solver = solver;
        this.windowSize = windowSize;
        this.coverage = coverage;
    }

    /** Improves {@code start} over all free listings; {@code regionOf} gives the region of a listing. */
    public NightlyResult run(List<Cycle> start, IntPredicate free, IntUnaryOperator regionOf, Duration budget) {
        long begin = System.nanoTime();
        NightlyRun run = new NightlyRun(market, solver, windowSize, coverage, start, free);
        Map<Integer, List<Integer>> ownersByRegion = new TreeMap<>();
        for (int owner : run.listingsOfOwner.keySet()) {
            int region = regionOf.applyAsInt(run.listingsOfOwner.get(owner).getFirst());
            ownersByRegion.computeIfAbsent(region, r -> new ArrayList<>()).add(owner);
        }

        List<Set<Integer>> windows = new ArrayList<>();
        List<Integer> regionOfWindow = new ArrayList<>();
        for (Map.Entry<Integer, List<Integer>> e : ownersByRegion.entrySet()) {
            for (Set<Integer> w : run.windows(e.getValue())) {
                windows.add(w);
                regionOfWindow.add(e.getKey());
            }
        }
        long regional = (long) (budget.toNanos() * (1 - NATIONAL_SHARE));
        long listingsInWindows = windows.stream().mapToLong(run::listings).sum();
        for (int i = 0; i < windows.size(); i++) {
            Set<Integer> w = windows.get(i);
            int region = regionOfWindow.get(i);
            long share = regional * run.listings(w) / Math.max(1, listingsInWindows);
            run.improve(w, (a, b) -> regionOf.applyAsInt(a) == region && regionOf.applyAsInt(b) == region, share);
        }

        // National step: untraded owners with a listing that has an edge to another region.
        Set<Integer> traded = run.tradedOwners();
        List<Integer> crossing = new ArrayList<>();
        for (int owner : run.listingsOfOwner.keySet()) {
            if (!traded.contains(owner) && run.crossesRegion(owner, regionOf)) {
                crossing.add(owner);
            }
        }
        long left = budget.toNanos() - (System.nanoTime() - begin);
        List<Set<Integer>> national = run.windows(crossing);
        long inNational = national.stream().mapToLong(run::listings).sum();
        for (Set<Integer> w : national) {
            run.improve(w, (a, b) -> true, Math.max(0, left) * run.listings(w) / Math.max(1, inNational));
        }
        return new NightlyResult(List.copyOf(run.cycles), run.solved, run.improved);
    }
}
