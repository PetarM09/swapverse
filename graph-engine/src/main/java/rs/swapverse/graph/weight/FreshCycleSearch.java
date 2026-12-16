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
 * Finds the new cycles of the live market, the ones through a fresh listing or a fresh edge, so a
 * round does not have to search the whole market. From each fresh listing it first goes backwards
 * to know how far every listing is from it, and then forwards only along paths that can still close
 * within K. The work per start is limited and only the best cycles of each start are kept.
 */
public final class FreshCycleSearch {
    private final MarketState market;
    private final int k;
    private final int perListing;
    private final int perEdge;
    private final long edgeNodeBudget;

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
