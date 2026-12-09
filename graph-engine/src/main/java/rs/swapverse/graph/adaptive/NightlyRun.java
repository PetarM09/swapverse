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
 * State of one run of the {@link NightlyOptimizer}: the free listings by owner, the graph of owners
 * linked by edges and the current cycles, which every improved window replaces in part.
 */
final class NightlyRun {
    private static final long MIN_WINDOW_NANOS = 100_000_000L;

    private final MarketState market;
    private final WindowSolver solver;
    private final int windowSize;
    private final int coverage;
    final Map<Integer, List<Integer>> listingsOfOwner = new TreeMap<>();
    final Map<Integer, Set<Integer>> neighbours = new HashMap<>();
    final IntPredicate free;
    final List<Cycle> cycles;
    final Random random = new Random(1);
    int solved;
    int improved;

    NightlyRun(MarketState market, WindowSolver solver, int windowSize, int coverage, List<Cycle> start,
            IntPredicate free) {
        this.market = market;
        this.solver = solver;
        this.windowSize = windowSize;
        this.coverage = coverage;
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
