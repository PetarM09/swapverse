package rs.swapverse.graph.weight;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import rs.swapverse.graph.Graph;

/**
 * Rules for edge {@code a -> b}: does the owner of {@code b} accept {@code a}, and how good is it.
 *
 * The edge exists if the cash to add or receive fits the limits, the owners are close enough or both
 * use a courier, the owner did not turn a down before, and a is either a favourite or it fits: its
 * category was asked for (a related one only if the owner allows it) and its condition is at most one
 * step below the wanted one. A damaged item fits only an owner who asked for damaged ones.
 *
 * Level 3 means a favourite, or the wanted condition and about the same value; 2 means one of the two
 * is missing, 1 both. A related category is always level 1.
 *
 * The weight is M + level with M = 2n + 1, so one more person in an exchange is always worth more
 * than any better fit.
 */
public final class CompatibilityRules {
    public static final int EQUAL_VALUE_PERCENT = 15;
    private static final double EARTH_RADIUS_KM = 6371.0;

    private CompatibilityRules() {}

    /** Level 1..3 of edge {@code a -> b}, or empty if the owner of {@code b} does not accept {@code a}. */
    public static Optional<Integer> level(Offer a, Offer b, Wish receiverWish, Map<Integer, Integer> parentOf) {
        if (a.ownerId() == b.ownerId() || receiverWish.declined().contains(a.listingId())) {
            return Optional.empty();
        }
        long cash = a.valueMinor() - b.valueMinor();
        if (cash > receiverWish.maxCashMinor() || -cash > receiverWish.maxReceiveMinor()
                || !reachable(a, b, receiverWish)) {
            return Optional.empty();
        }
        if (receiverWish.favourites().contains(a.listingId())) {
            return Optional.of(3);
        }
        boolean exactCategory = receiverWish.categories().contains(a.categoryId());
        Integer parent = parentOf.get(a.categoryId());
        boolean relatedCategory = receiverWish.acceptRelated() && parent != null
                && receiverWish.categories().stream().anyMatch(c -> parent.equals(parentOf.get(c)));
        int conditionGap = a.condition().stepsBelow(receiverWish.minCondition());
        boolean unwantedDamage = a.condition() == Condition.DAMAGED && conditionGap > 0;
        if (!(exactCategory || relatedCategory) || conditionGap > 1 || unwantedDamage) {
            return Optional.empty();
        }
        if (!exactCategory) {
            return Optional.of(1);
        }
        int missing = (conditionGap <= 0 ? 0 : 1) + (equalValue(a.valueMinor(), b.valueMinor()) ? 0 : 1);
        return Optional.of(3 - missing);
    }

    public static long weight(int level, int listings) {
        return 2L * listings + 1 + level;
    }

    /** Builds the graph of a small market, keeping the best {@code limit} offers of each listing. */
    public static Graph build(List<Offer> offers, Map<Integer, Wish> wishByListing, Map<Integer, Integer> parentOf,
                              int limit) {
        return MarketGraph.build(offers, wishByListing, parentOf, limit).subgraph(id -> true);
    }

    static boolean reachable(Offer a, Offer b, Wish receiverWish) {
        return (a.courier() && b.courier()) || distanceKm(a, b) <= receiverWish.maxDistanceKm();
    }

    public static boolean equalValue(long x, long y) {
        long max = Math.max(Math.abs(x), Math.abs(y));
        return Math.abs(x - y) * 100 <= max * EQUAL_VALUE_PERCENT;
    }

    /** Great-circle distance (haversine). */
    public static double distanceKm(Offer a, Offer b) {
        double dLat = Math.toRadians(b.latitude() - a.latitude());
        double dLon = Math.toRadians(b.longitude() - a.longitude());
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(a.latitude())) * Math.cos(Math.toRadians(b.latitude())) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(h));
    }
}
