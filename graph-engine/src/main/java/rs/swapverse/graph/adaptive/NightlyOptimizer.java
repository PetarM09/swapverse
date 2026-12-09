package rs.swapverse.graph.adaptive;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.weight.CompatibilityRules;
import rs.swapverse.graph.weight.MarketState;

/**
 * Nightly optimization over the free listings that the rounds of the day left on the market.
 *
 * <p>A region (a district) small enough is solved whole. A larger one is never cut into fixed parts,
 * since a cycle across a fixed border would be lost for good. Instead it is improved window by window:
 * a window is a group of about {@code windowSize} listings whose owners are linked by edges, grown
 * from a seed owner. The cycles that leave the window are kept, the rest of the window is solved
 * again, and the new solution replaces the old one only if it trades more people, or as many with a
 * better fit. Windows are drawn so that every owner is covered {@code coverage} times, each time from
 * other seeds, so a cycle cut by one window lies inside another. The result is therefore never worse
 * than the start, and every window that is solved can only improve it.
 *
 * <p>A last, national step does the same over the listings left untraded that have an edge to
 * another region: exchanges by courier and those across a district border.
 */
public final class NightlyOptimizer {
    /** Solves the packing problem of one window, given as a graph with weights M + level. */
    @FunctionalInterface
    public interface WindowSolver {
        List<Cycle> solve(Graph window, Budget budget);
    }

    /** Chosen cycles, how many windows were solved and how many of them improved the solution. */
    public record Result(List<Cycle> cycles, int windows, int improved) {
        public int participants() {
            return cycles.stream().mapToInt(Cycle::length).sum();
        }
    }

    private static final double NATIONAL_SHARE = 0.2;
    private static final long MIN_WINDOW_NANOS = 100_000_000L;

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

    /**
     * Improves {@code start} (owner-disjoint cycles of free listings, possibly none) over all free
     * listings. {@code regionOf} maps a listing to its region.
     */
    public Result run(List<Cycle> start, IntPredicate free, IntUnaryOperator regionOf, Duration budget) {
        long begin = System.nanoTime();
        Run run = new Run(start, free);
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
        return new Result(List.copyOf(run.cycles), run.solved, run.improved);
    }

    @FunctionalInterface
    private interface EdgeFilter {
        boolean allows(int from, int to);
    }

    /** State of one nightly run: the free listings by owner, the owner graph and the current cycles. */
    private final class Run {
        final Map<Integer, List<Integer>> listingsOfOwner = new TreeMap<>();
        final Map<Integer, Set<Integer>> neighbours = new HashMap<>();
        final IntPredicate free;
        final List<Cycle> cycles;
        final Random random = new Random(1);
        int solved;
        int improved;

        Run(List<Cycle> start, IntPredicate free) {
            this.free = free;
            this.cycles = new ArrayList<>(start);
            for (int listing : market.listings()) {
                if (free.test(listing)) {
                    listingsOfOwner.computeIfAbsent(market.offer(listing).ownerId(), o -> new ArrayList<>()).add(listing);
                }
            }
            for (List<Integer> ls : listingsOfOwner.values()) {
                for (int b : ls) {
                    int receiver = market.offer(b).ownerId();
                    for (int a : market.incoming(b)) {
                        if (free.test(a)) {
                            int giver = market.offer(a).ownerId();
                            neighbours.computeIfAbsent(receiver, o -> new HashSet<>()).add(giver);
                            neighbours.computeIfAbsent(giver, o -> new HashSet<>()).add(receiver);
                        }
                    }
                }
            }
            for (Cycle c : start) {
                for (int v : c.vertices()) {
                    if (!free.test(v) || !market.contains(v)) {
                        throw new IllegalArgumentException("Start uses listing " + v + " that is not free");
                    }
                }
            }
        }

        long listings(Set<Integer> owners) {
            return owners.stream().mapToLong(o -> listingsOfOwner.get(o).size()).sum();
        }

        /**
         * Windows over {@code owners}: all of them at once if they are few enough, otherwise groups
         * grown along owner edges (staying among {@code owners}) from seeds in random order, so that
         * every owner is covered {@code coverage} times.
         */
        List<Set<Integer>> windows(List<Integer> owners) {
            Set<Integer> scope = new HashSet<>(owners);
            if (listings(scope) <= windowSize) {
                return scope.isEmpty() ? List.of() : List.of(scope);
            }
            List<Set<Integer>> windows = new ArrayList<>();
            for (int pass = 0; pass < coverage; pass++) {
                List<Integer> seeds = new ArrayList<>(owners);
                Collections.shuffle(seeds, random);
                Set<Integer> covered = new HashSet<>();
                for (int seed : seeds) {
                    if (covered.contains(seed)) {
                        continue;
                    }
                    Set<Integer> window = new LinkedHashSet<>();
                    ArrayDeque<Integer> queue = new ArrayDeque<>(List.of(seed));
                    window.add(seed);
                    long size = listingsOfOwner.get(seed).size();
                    while (!queue.isEmpty() && size < windowSize) {
                        int o = queue.poll();
                        for (int n : neighbours.getOrDefault(o, Set.of())) {
                            if (size >= windowSize) {
                                break;
                            }
                            if (scope.contains(n) && window.add(n)) {
                                size += listingsOfOwner.get(n).size();
                                queue.add(n);
                            }
                        }
                    }
                    covered.addAll(window);
                    windows.add(window);
                }
            }
            return windows;
        }

        boolean crossesRegion(int owner, IntUnaryOperator regionOf) {
            for (int b : listingsOfOwner.get(owner)) {
                int region = regionOf.applyAsInt(b);
                for (int a : market.incoming(b)) {
                    if (free.test(a) && regionOf.applyAsInt(a) != region) {
                        return true;
                    }
                }
                for (int r : market.outgoing(b)) {
                    if (free.test(r) && regionOf.applyAsInt(r) != region) {
                        return true;
                    }
                }
            }
            return false;
        }

        Set<Integer> tradedOwners() {
            Set<Integer> owners = new HashSet<>();
            cycles.forEach(c -> owners.addAll(c.owners()));
            return owners;
        }

        /** Re-solves one window, keeping the cycles that leave it; takes the result only if better. */
        void improve(Set<Integer> window, EdgeFilter allowed, long budgetNanos) {
            List<Cycle> inside = new ArrayList<>();
            Set<Integer> blocked = new HashSet<>();
            for (Cycle c : cycles) {
                if (window.containsAll(c.owners())) {
                    inside.add(c);
                } else {
                    blocked.addAll(c.owners());
                }
            }
            List<Integer> listings = new ArrayList<>();
            for (int owner : window) {
                if (!blocked.contains(owner)) {
                    listings.addAll(listingsOfOwner.get(owner));
                }
            }
            Set<Integer> in = new HashSet<>(listings);
            Graph g = new Graph();
            listings.forEach(v -> g.vertex(v, market.offer(v).ownerId()));
            for (int b : listings) {
                for (int a : market.incoming(b)) {
                    if (in.contains(a) && allowed.allows(a, b)) {
                        g.edge(a, b, CompatibilityRules.weight(market.level(a, b), listings.size()));
                    }
                }
            }
            if (g.edgeCount() == 0) {
                return;
            }
            List<Cycle> found = solver.solve(g, Budget.of(Duration.ofNanos(Math.max(MIN_WINDOW_NANOS, budgetNanos))));
            solved++;
            Set<Integer> owners = new HashSet<>();
            for (Cycle c : found) {
                if (!in.containsAll(c.vertices()) || !Collections.disjoint(owners, c.owners())) {
                    throw new IllegalStateException("Window solver returned an invalid packing");
                }
                owners.addAll(c.owners());
            }
            if (better(found, inside)) {
                cycles.removeAll(inside);
                cycles.addAll(found);
                improved++;
            }
        }

        /** More people trade, or as many with a higher sum of fit levels. */
        boolean better(Collection<Cycle> candidate, Collection<Cycle> current) {
            int people = Integer.compare(people(candidate), people(current));
            return people > 0 || (people == 0 && levels(candidate) > levels(current));
        }

        int people(Collection<Cycle> cs) {
            return cs.stream().mapToInt(Cycle::length).sum();
        }

        long levels(Collection<Cycle> cs) {
            long sum = 0;
            for (Cycle c : cs) {
                List<Integer> v = c.vertices();
                for (int i = 0; i < v.size(); i++) {
                    sum += market.level(v.get(i), v.get((i + 1) % v.size()));
                }
            }
            return sum;
        }
    }
}
