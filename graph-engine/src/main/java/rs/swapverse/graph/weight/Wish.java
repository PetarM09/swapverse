package rs.swapverse.graph.weight;

import java.util.HashSet;
import java.util.Set;

/**
 * What the owner of a listing wants for it: categories, the lowest condition, how much cash they
 * would add, how far they would go, favourite listings, and whether a related category is fine.
 * Listings in {@code declined} were already offered and turned down, so they are not offered again.
 */
public record Wish(Set<Integer> categories, Condition minCondition, long maxCashMinor, double maxDistanceKm,
                   Set<Integer> favourites, boolean acceptRelated, Set<Integer> declined) {
    public Wish {
        categories = Set.copyOf(categories);
        favourites = Set.copyOf(favourites);
        declined = Set.copyOf(declined);
    }

    public Wish(Set<Integer> categories, Condition minCondition, long maxCashMinor, double maxDistanceKm,
                Set<Integer> favourites, boolean acceptRelated) {
        this(categories, minCondition, maxCashMinor, maxDistanceKm, favourites, acceptRelated, Set.of());
    }

    public Wish(Set<Integer> categories, Condition minCondition, long maxCashMinor, double maxDistanceKm,
                Set<Integer> favourites) {
        this(categories, minCondition, maxCashMinor, maxDistanceKm, favourites, false);
    }

    Wish withDeclined(int listingId) {
        Set<Integer> more = new HashSet<>(declined);
        more.add(listingId);
        return new Wish(categories, minCondition, maxCashMinor, maxDistanceKm, favourites, acceptRelated, more);
    }

    Wish withoutDeclined(int listingId) {
        Set<Integer> fewer = new HashSet<>(declined);
        fewer.remove(listingId);
        return new Wish(categories, minCondition, maxCashMinor, maxDistanceKm, favourites, acceptRelated, fewer);
    }
}
