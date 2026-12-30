package rs.swapverse.core.preference.domain;

import java.util.Set;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.listing.domain.Condition;

/**
 * What the owner wants for a listing. The limits are strict; the condition may be one step worse, as a weaker match.
 *
 * @param maxReceiveMinor null for no limit
 */
public record Preferences(Set<Category> categories, boolean acceptRelated, Condition minCondition, long maxPayMinor,
                          Long maxReceiveMinor, int maxDistanceKm) {
    private static final int USUAL_DISTANCE_KM = 5;

    /** Before the owner has said anything. */
    public static Preferences initial(Short distanceFromProfile) {
        return new Preferences(Set.of(), false, Condition.GOOD, 0, null,
                distanceFromProfile == null ? USUAL_DISTANCE_KM : distanceFromProfile);
    }
}
