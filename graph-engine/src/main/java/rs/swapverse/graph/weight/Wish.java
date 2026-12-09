package rs.swapverse.graph.weight;

import java.util.Set;

/**
 * What the owner of a listing wants for it: categories, the lowest condition, how much cash they
 * would add, how far they would go, favourite listings, and whether a related category is fine.
 */
public record Wish(Set<Integer> categories, Condition minCondition, long maxCashMinor, double maxDistanceKm,
                   Set<Integer> favourites, boolean acceptRelated) {
    public Wish {
        categories = Set.copyOf(categories);
        favourites = Set.copyOf(favourites);
    }

    public Wish(Set<Integer> categories, Condition minCondition, long maxCashMinor, double maxDistanceKm,
                Set<Integer> favourites) {
        this(categories, minCondition, maxCashMinor, maxDistanceKm, favourites, false);
    }
}
