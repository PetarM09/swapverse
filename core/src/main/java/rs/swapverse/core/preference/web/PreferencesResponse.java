package rs.swapverse.core.preference.web;

import java.util.Comparator;
import java.util.List;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.category.web.CategoryNameResponse;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.preference.domain.PreferenceSet;
import rs.swapverse.core.preference.domain.Preferences;

/** The version is null until the owner saves something. */
public record PreferencesResponse(Integer version, List<CategoryNameResponse> categories, boolean acceptRelated,
                                  Condition minCondition, long maxPayMinor, Long maxReceiveMinor, int maxDistanceKm) {
    public static PreferencesResponse of(PreferenceSet saved) {
        return of(saved.getId().versionNo(), saved.wanted());
    }

    public static PreferencesResponse of(Integer version, Preferences wanted) {
        return new PreferencesResponse(version, wanted.categories().stream().sorted(Comparator.comparing(Category::getId))
                .map(CategoryNameResponse::of).toList(), wanted.acceptRelated(), wanted.minCondition(), wanted.maxPayMinor(),
                wanted.maxReceiveMinor(), wanted.maxDistanceKm());
    }
}
