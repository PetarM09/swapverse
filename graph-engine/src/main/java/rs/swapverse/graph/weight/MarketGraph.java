package rs.swapverse.graph.weight;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import rs.swapverse.graph.Graph;

/**
 * Compatibility graph of a whole market in compact form: plain arrays instead of maps, so 500 000
 * listings with 50 offers each take about 125 MB.
 *
 * <p>Edges are stored per receiving listing (incoming, compressed sparse rows) with their fit level
 * 1..3 in one byte. Weights are not stored: they depend on the size of the problem being solved
 * (M = 2n + 1), so they are computed when a part of the market is handed to a solver with
 * {@link #subgraph}.
 */
public final class MarketGraph {
    private final int[] ids;
    private final int[] owners;
    private final int[] inStart;
    private final int[] inFrom;
    private final byte[] inLevel;

    private MarketGraph(int[] ids, int[] owners, int[] inStart, int[] inFrom, byte[] inLevel) {
        this.ids = ids;
        this.owners = owners;
        this.inStart = inStart;
        this.inFrom = inFrom;
        this.inLevel = inLevel;
    }

    /** Builds the graph of a snapshot, keeping the best {@code limit} offers of every listing. */
    public static MarketGraph build(List<Offer> offers, Map<Integer, Wish> wishByListing, Map<Integer, Integer> parentOf,
                                    int limit) {
        Offer[] sorted = offers.toArray(Offer[]::new);
        Arrays.sort(sorted, (x, y) -> Integer.compare(x.listingId(), y.listingId()));
        int n = sorted.length;
        int[] ids = new int[n];
        int[] owners = new int[n];
        for (int i = 0; i < n; i++) {
            ids[i] = sorted[i].listingId();
            owners[i] = sorted[i].ownerId();
        }
        CompatibilityIndex index = new CompatibilityIndex(offers, parentOf);
        List<List<CompatibilityIndex.Incoming>> incoming = Arrays.stream(sorted).parallel()
                .map(b -> {
                    Wish wish = wishByListing.get(b.listingId());
                    return wish == null ? List.<CompatibilityIndex.Incoming>of() : index.incoming(b, wish, limit);
                })
                .toList();
        int[] inStart = new int[n + 1];
        for (int i = 0; i < n; i++) {
            inStart[i + 1] = Math.addExact(inStart[i], incoming.get(i).size());
        }
        int[] inFrom = new int[inStart[n]];
        byte[] inLevel = new byte[inStart[n]];
        for (int i = 0; i < n; i++) {
            int e = inStart[i];
            for (CompatibilityIndex.Incoming in : incoming.get(i)) {
                inFrom[e] = Arrays.binarySearch(ids, in.from());
                inLevel[e++] = (byte) in.level();
            }
        }
        return new MarketGraph(ids, owners, inStart, inFrom, inLevel);
    }

    public int listingCount() {
        return ids.length;
    }

    public long edgeCount() {
        return inFrom.length;
    }

    /**
     * The part of the market made of the listings accepted by {@code keep} and the edges between
     * them, as a {@link Graph} for the solvers, with weights M + level for M = 2 · (its listings) + 1.
     */
    public Graph subgraph(IntPredicate keep) {
        boolean[] kept = new boolean[ids.length];
        int count = 0;
        for (int i = 0; i < ids.length; i++) {
            if (keep.test(ids[i])) {
                kept[i] = true;
                count++;
            }
        }
        Graph g = new Graph();
        for (int i = 0; i < ids.length; i++) {
            if (kept[i]) {
                g.vertex(ids[i], owners[i]);
            }
        }
        for (int b = 0; b < ids.length; b++) {
            if (!kept[b]) {
                continue;
            }
            for (int e = inStart[b]; e < inStart[b + 1]; e++) {
                int a = inFrom[e];
                if (kept[a]) {
                    g.edge(ids[a], ids[b], CompatibilityRules.weight(inLevel[e], count));
                }
            }
        }
        return g;
    }
}
