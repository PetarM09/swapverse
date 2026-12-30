package rs.swapverse.core.category.web;

import java.util.List;
import rs.swapverse.core.category.domain.Category;

public record CategoryNameResponse(String slug, String name) {
    public static CategoryNameResponse of(Category category) {
        return new CategoryNameResponse(category.getSlug(), category.getName());
    }

    /** From the group down; empty for no category. */
    public static List<CategoryNameResponse> path(Category category) {
        return category == null ? List.of() : category.path().stream().map(CategoryNameResponse::of).toList();
    }
}
