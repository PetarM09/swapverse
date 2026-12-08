package rs.swapverse.graph.weight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.IntPredicate;
import rs.swapverse.graph.Cycle;

/**
 * Cycles of the live market that pass through at least one fresh listing.
 *
 * <p>Between two rounds only fresh listings can be part of a new cycle (see {@link MarketState}), so
 * a round searches from them alone instead of from the whole market. For a fresh listing s:
 *
 * <ol>
 *   <li>a breadth-first search backwards over incoming edges gives, for every listing v, the fewest
 *       edges d(v) from v back to s (only up to K − 1);
 *   <li>a depth-first search forwards from s extends a path only to a listing v with
 *       length + d(v) ≤ K, so every path it extends can still close into a cycle of at most K
 *       listings. Listings must be free (not in an open proposal) and owners distinct.
 * </ol>
 *
 * <p>The best {@code perListing} cycles of each fresh listing (and {@code perEdge} of each fresh
 * edge, which is far more common and usually adds little) are kept, ranked by the number of
 * traders and then by the sum of fit levels (the order of the weights M + level), and the work per
 * fresh listing is capped at {@code nodeBudget} search nodes (a tenth of that per fresh edge), so a
 * round has a predictable cost.
 * Weights use M = 2n + 1 for the n listings that appear in the returned cycles.
 */
public final class FreshCycleSearch {
    /** Cycles found, and whether no fresh listing hit its node budget. */
    public record Result(List<Cycle> cycles, boolean complete, long nodes) {}

    private record Found(int[] vertices, int levels) {}

    private static final Comparator<Found> WORST_FIRST = Comparator
            .comparingInt((Found f) -> f.vertices().length)
            .thenComparingInt(Found::levels);

    private final MarketState market;
    private final int k;
    private final int perListing;
    private final int perEdge;
    private final long edgeNodeBudget;

    /** A fresh edge gets this many times fewer search nodes than a fresh listing. */
    static final int EDGE_BUDGET_SHARE = 10;
    private final long nodeBudget;

    public FreshCycleSearch(MarketState market, int k, int perListing, int perEdge, long nodeBudget) {
        if (k < 2 || perListing < 1 || perEdge < 1 || nodeBudget < 1) {
            throw new IllegalArgumentException("k >= 2, perListing >= 1, perEdge >= 1 and nodeBudget >= 1");
        }
        this.market = market;
        this.k = k;
        this.perListing = perListing;
        this.perEdge = perEdge;
        this.edgeNodeBudget = Math.max(1, nodeBudget / EDGE_BUDGET_SHARE);
        this.nodeBudget = nodeBudget;
    }

    /**
     * Cycles of free listings that pass through a fresh listing or use a fresh edge. Starts are
     * searched in parallel.
     */
    public Result find(MarketState.Fresh fresh, IntPredicate free) {
        List<Start> starts = new ArrayList<>();
        for (int s : fresh.listings()) {
            if (market.contains(s) && free.test(s)) {
                starts.add(new Start(s, null, free));
            }
        }
        fresh.edges().forEach((b, froms) -> {
            if (market.contains(b) && free.test(b)) {
                starts.add(new Start(b, froms, free));
            }
        });
        starts.parallelStream().forEach(Start::run);
        Map<String, Found> all = new LinkedHashMap<>();
        boolean complete = true;
        long nodes = 0;
        for (Start start : starts) {
            complete &= start.complete;
            nodes += start.nodes;
            List<Found> best = new ArrayList<>(start.best);
            best.sort(WORST_FIRST.reversed());
            for (Found f : best) {
                List<Integer> vertices = new ArrayList<>(f.vertices().length);
                for (int v : f.vertices()) {
                    vertices.add(v);
                }
                all.putIfAbsent(Cycle.canonicalKey(vertices), f);
            }
        }
        Set<Integer> listings = new HashSet<>();
        all.values().forEach(f -> {
            for (int v : f.vertices()) {
                listings.add(v);
            }
        });
        List<Cycle> cycles = new ArrayList<>(all.size());
        for (Found f : all.values()) {
            List<Integer> vertices = new ArrayList<>(f.vertices().length);
            Set<Integer> owners = new HashSet<>();
            for (int v : f.vertices()) {
                vertices.add(v);
                owners.add(market.offer(v).ownerId());
            }
            long weight = (long) f.vertices().length * (2L * listings.size() + 1) + f.levels();
            cycles.add(new Cycle(Cycle.canonicalRotation(vertices), owners, weight));
        }
        return new Result(cycles, complete, nodes);
    }

    /**
     * The search from one fresh listing s; with {@code closingFrom}, only cycles whose last edge comes
     * into s from one of those listings (the fresh edges into s).
     */
    private final class Start {
        private final int s;
        private final Set<Integer> closingFrom;
        private final IntPredicate free;
        private final Map<Integer, Integer> distanceBack = new HashMap<>();
        /** Free listings with an edge into s, and the level of that edge. */
        private final Map<Integer, Integer> intoStart = new HashMap<>();
        private final PriorityQueue<Found> best = new PriorityQueue<>(WORST_FIRST);
        private final int[] path = new int[k];
        private final Set<Integer> owners = new HashSet<>();
        private long nodes;
        private boolean complete;

        Start(int s, Set<Integer> closingFrom, IntPredicate free) {
            this.s = s;
            this.closingFrom = closingFrom;
            this.free = free;
        }

        void run() {
            for (int u : market.incoming(s)) {
                if (free.test(u) && (closingFrom == null || closingFrom.contains(u))) {
                    intoStart.put(u, market.level(u, s));
                }
            }
            distancesBack();
            path[0] = s;
            owners.add(market.offer(s).ownerId());
            complete = extend(1, 0);
            distanceBack.clear(); // only the best cycles are kept until the merge
            intoStart.clear();
        }

        /** d(v): fewest edges from v back to s, the last one into s being an allowed closing edge. */
        private void distancesBack() {
            distanceBack.put(s, 0);
            List<Integer> layer = new ArrayList<>();
            for (int u : intoStart.keySet()) {
                distanceBack.put(u, 1);
                layer.add(u);
            }
            for (int d = 2; d < k && !layer.isEmpty(); d++) {
                List<Integer> next = new ArrayList<>();
                for (int v : layer) {
                    for (int u : market.incoming(v)) {
                        if (free.test(u) && !distanceBack.containsKey(u)) {
                            distanceBack.put(u, d);
                            next.add(u);
                        }
                    }
                }
                layer = next;
            }
        }

        /** Returns false if the node budget ran out. */
        private boolean extend(int length, int levels) {
            if (++nodes > (closingFrom == null ? nodeBudget : edgeNodeBudget)) {
                return false;
            }
            int v = path[length - 1];
            Integer closing = intoStart.get(v);
            if (length >= 2 && closing != null) {
                keep(length, levels + closing);
            }
            if (length == k) {
                return true;
            }
            Set<Integer> next = market.outgoing(v);
            if (length == k - 1) {
                // the next listing must close the cycle right after: only listings with an edge into s
                for (int b : intoStart.keySet()) {
                    if (next.contains(b) && !step(length, levels, v, b)) {
                        return false;
                    }
                }
                return true;
            }
            for (int b : next) {
                if (b == s) {
                    continue;
                }
                Integer back = distanceBack.get(b);
                if (back != null && length + back <= k && !step(length, levels, v, b)) {
                    return false;
                }
            }
            return true;
        }

        /** Extends the path from v to b if b is free and its owner is new. Returns false on budget. */
        private boolean step(int length, int levels, int v, int b) {
            if (!free.test(b)) {
                return true;
            }
            int owner = market.offer(b).ownerId();
            if (!owners.add(owner)) {
                return true;
            }
            path[length] = b;
            boolean ok = extend(length + 1, levels + market.level(v, b));
            owners.remove(owner);
            return ok;
        }

        private void keep(int length, int levels) {
            Found f = new Found(java.util.Arrays.copyOf(path, length), levels);
            if (best.size() < (closingFrom == null ? perListing : perEdge)) {
                best.add(f);
            } else if (WORST_FIRST.compare(f, best.peek()) > 0) {
                best.poll();
                best.add(f);
            }
        }
    }
}
