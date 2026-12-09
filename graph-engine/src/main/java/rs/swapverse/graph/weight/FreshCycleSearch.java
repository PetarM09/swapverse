package rs.swapverse.graph.weight;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.weight.FreshCycleStart.Found;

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
    public FreshSearchResult find(FreshChanges fresh, IntPredicate free) {
        List<FreshCycleStart> starts = new ArrayList<>();
        for (int s : fresh.listings()) {
            if (market.contains(s) && free.test(s)) {
                starts.add(new FreshCycleStart(market, k, nodeBudget, perListing, s, null, free));
            }
        }
        fresh.edges().forEach((b, froms) -> {
            if (market.contains(b) && free.test(b)) {
                starts.add(new FreshCycleStart(market, k, edgeNodeBudget, perEdge, b, froms, free));
            }
        });
        starts.parallelStream().forEach(FreshCycleStart::run);
        Map<String, Found> all = new LinkedHashMap<>();
        boolean complete = true;
        long nodes = 0;
        for (FreshCycleStart start : starts) {
            complete &= start.complete();
            nodes += start.nodes();
            List<Found> best = new ArrayList<>(start.best());
            best.sort(FreshCycleStart.WORST_FIRST.reversed());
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
        return new FreshSearchResult(cycles, complete, nodes);
    }
}
