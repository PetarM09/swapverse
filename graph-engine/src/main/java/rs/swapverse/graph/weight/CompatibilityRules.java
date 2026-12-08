package rs.swapverse.graph.weight;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import rs.swapverse.graph.Graph;

/**
 * Edge weight function (SW-07.2): who accepts what, and how well it fits.
 *
 * <p>For edge {@code a -> b} (listing a would go to the owner of listing b) the rules look at a from
 * the point of view of the receiver, the owner of b, and that owner's {@link Wish} for b.
 *
 * <p><b>Filter</b> (the edge exists only if all hold): a's category is wanted or related (it has the
 * same parent as a wanted category); a's condition is at most one step below the wanted one; the receiver would pay at most
 * {@code maxCashMinor} on top (value(a) − value(b)); the owners are at most {@code maxDistanceKm}
 * apart, unless both listings are exchanged by courier.
 *
 * <p><b>Level</b>: a perfect fit means exactly the wanted category, at least the wanted condition
 * and values within {@value #EQUAL_VALUE_PERCENT}% of each other (no cash needed). Level 3 is a perfect
 * fit or a favourite, level 2 misses exactly one of the three, level 1 misses more.
 *
 * <p><b>Weight</b> = M + level with M = 2n + 1 for n listings. A packing with P traders weighs
 * M·P + L with P ≤ L ≤ 3P, so any packing with one more trader outweighs every packing with fewer:
 * M(P + 1) + (P + 1) &gt; M·P + 3P ⇔ M &gt; 2P − 1, and P ≤ n. The plain sum therefore maximizes the
 * number of traders first and the fit second.
 */
public final class CompatibilityRules {
    public static final int EQUAL_VALUE_PERCENT = 15;
    private static final double EARTH_RADIUS_KM = 6371.0;

    private CompatibilityRules() {}

    /**
     * Level 1..3 of edge {@code a -> b}, or empty if the edge does not pass the filter.
     * {@code parentOf} maps a category to its parent category (roots map to nothing).
     */
    public static Optional<Integer> level(Offer a, Offer b, Wish receiverWish, Map<Integer, Integer> parentOf) {
        if (a.ownerId() == b.ownerId()) {
            return Optional.empty();
        }
        boolean exactCategory = receiverWish.categories().contains(a.categoryId());
        Integer parent = parentOf.get(a.categoryId());
        boolean relatedCategory = parent != null
                && receiverWish.categories().stream().anyMatch(c -> parent.equals(parentOf.get(c)));
        int conditionGap = a.condition().stepsBelow(receiverWish.minCondition());
        long cash = a.valueMinor() - b.valueMinor();
        if (!(exactCategory || relatedCategory)
                || conditionGap > 1
                || cash > receiverWish.maxCashMinor()
                || !reachable(a, b, receiverWish)) {
            return Optional.empty();
        }
        if (receiverWish.favourites().contains(a.listingId())) {
            return Optional.of(3);
        }
        int missing = (exactCategory ? 0 : 1) + (conditionGap <= 0 ? 0 : 1) + (equalValue(a.valueMinor(), b.valueMinor()) ? 0 : 1);
        return Optional.of(3 - Math.min(missing, 2));
    }

    /** Weight of an edge with the given level in a snapshot of {@code listings} listings. */
    public static long weight(int level, int listings) {
        return 2L * listings + 1 + level;
    }

    /**
     * Builds the compatibility graph of a snapshot: for every listing with a wish, the best
     * {@code limit} offers that pass the filter become its incoming edges, with weight M + level.
     * Uses {@link CompatibilityIndex}, so the work grows with the number of candidates actually
     * visited, not with the square of the number of listings.
     */
    public static Graph build(List<Offer> offers, Map<Integer, Wish> wishByListing, Map<Integer, Integer> parentOf,
                              int limit) {
        CompatibilityIndex index = new CompatibilityIndex(offers, parentOf);
        List<List<CompatibilityIndex.Incoming>> incoming = offers.parallelStream()
                .map(b -> {
                    Wish wish = wishByListing.get(b.listingId());
                    return wish == null ? List.<CompatibilityIndex.Incoming>of() : index.incoming(b, wish, limit);
                })
                .toList();
        Graph g = new Graph();
        offers.forEach(o -> g.vertex(o.listingId(), o.ownerId()));
        for (int i = 0; i < offers.size(); i++) {
            int to = offers.get(i).listingId();
            for (CompatibilityIndex.Incoming in : incoming.get(i)) {
                g.edge(in.from(), to, weight(in.level(), offers.size()));
            }
        }
        return g;
    }

    /** Both by courier, or close enough to meet in person. */
    static boolean reachable(Offer a, Offer b, Wish receiverWish) {
        return (a.courier() && b.courier()) || distanceKm(a, b) <= receiverWish.maxDistanceKm();
    }

    private static boolean equalValue(long x, long y) {
        long max = Math.max(Math.abs(x), Math.abs(y));
        return Math.abs(x - y) * 100 <= max * EQUAL_VALUE_PERCENT;
    }

    /** Great-circle distance (haversine). */
    static double distanceKm(Offer a, Offer b) {
        double dLat = Math.toRadians(b.latitude() - a.latitude());
        double dLon = Math.toRadians(b.longitude() - a.longitude());
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a.latitude())) * Math.cos(Math.toRadians(b.latitude())) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(h));
    }
}
