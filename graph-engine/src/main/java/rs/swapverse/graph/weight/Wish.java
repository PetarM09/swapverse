package rs.swapverse.graph.weight;

import java.util.Set;

/**
 * What the owner of a listing accepts in exchange for it, as entered when the listing was posted.
 *
 * @param categories wanted categories; only these pass, unless {@code acceptRelated}
 * @param minCondition wanted condition; one step worse still passes, at a lower level
 * @param maxCashMinor the most this owner is willing to pay on top, in minor units
 * @param maxDistanceKm the farthest this owner is willing to go for an exchange in person
 * @param favourites listings marked with a heart; they always get the top level
 * @param acceptRelated the owner also accepts a related category (same parent), at the lowest level
 */
public record Wish(Set<Integer> categories, Condition minCondition, long maxCashMinor, double maxDistanceKm,
                   Set<Integer> favourites, boolean acceptRelated) {
    public Wish {
        categories = Set.copyOf(categories);
        favourites = Set.copyOf(favourites);
    }

    /** A wish for exactly the given categories. */
    public Wish(Set<Integer> categories, Condition minCondition, long maxCashMinor, double maxDistanceKm,
                Set<Integer> favourites) {
        this(categories, minCondition, maxCashMinor, maxDistanceKm, favourites, false);
    }
}
