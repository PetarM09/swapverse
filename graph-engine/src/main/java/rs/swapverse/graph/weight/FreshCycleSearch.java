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
 * <p>The best {@code perListing} cycles of each fresh listing are kept, ranked by the number of
 * traders and then by the sum of fit levels (the order of the weights M + level), and the work per
 * fresh listing is capped at {@code nodeBudget} search nodes, so a round has a predictable cost.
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
    private final long nodeBudget;

    public FreshCycleSearch(MarketState market, int k, int perListing, long nodeBudget) {
        if (k < 2 || perListing < 1 || nodeBudget < 1) {
            throw new IllegalArgumentException("k >= 2, perListing >= 1 and nodeBudget >= 1");
        }
        this.market = market;
        this.k = k;
        this.perListing = perListing;
        this.nodeBudget = nodeBudget;
    }

    /** Cycles of free listings through the listings of {@code fresh}. */
    public Result find(Set<Integer> fresh, IntPredicate free) {
        Map<String, Found> all = new LinkedHashMap<>();
        boolean complete = true;
        long nodes = 0;
        for (int s : fresh) {
            if (!market.contains(s) || !free.test(s)) {
                continue;
            }
            Start start = new Start(s, free);
            complete &= start.run();
            nodes += start.nodes;
            for (Found f : start.best) {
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

    /** The search from one fresh listing. */
    private final class Start {
        private final int s;
        private final IntPredicate free;
        private final Map<Integer, Integer> distanceBack = new HashMap<>();
        private final PriorityQueue<Found> best = new PriorityQueue<>(WORST_FIRST);
        private final int[] path = new int[k];
        private final Set<Integer> owners = new HashSet<>();
        private long nodes;

        Start(int s, IntPredicate free) {
            this.s = s;
            this.free = free;
        }

        /** Returns false if the node budget ran out. */
        boolean run() {
            distancesBack();
            path[0] = s;
            owners.add(market.offer(s).ownerId());
            return extend(1, 0);
        }

        private void distancesBack() {
            distanceBack.put(s, 0);
            List<Integer> layer = List.of(s);
            for (int d = 1; d < k && !layer.isEmpty(); d++) {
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

        private boolean extend(int length, int levels) {
            if (++nodes > nodeBudget) {
                return false;
            }
            int v = path[length - 1];
            for (int b : market.outgoing(v)) {
                if (b == s) {
                    if (length >= 2) {
                        keep(length, levels + market.level(v, s));
                    }
                    continue;
                }
                Integer back = distanceBack.get(b);
                if (back == null || length + back > k || !free.test(b)) {
                    continue;
                }
                int owner = market.offer(b).ownerId();
                if (!owners.add(owner)) {
                    continue;
                }
                path[length] = b;
                boolean ok = extend(length + 1, levels + market.level(v, b));
                owners.remove(owner);
                if (!ok) {
                    return false;
                }
            }
            return true;
        }

        private void keep(int length, int levels) {
            Found f = new Found(java.util.Arrays.copyOf(path, length), levels);
            if (best.size() < perListing) {
                best.add(f);
            } else if (WORST_FIRST.compare(f, best.peek()) > 0) {
                best.poll();
                best.add(f);
            }
        }
    }
}
