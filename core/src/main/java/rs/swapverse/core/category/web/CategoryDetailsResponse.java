package rs.swapverse.core.category.web;

import java.util.List;

/** The path goes from the group down to the category itself. */
public record CategoryDetailsResponse(String slug, String name, long listings, List<CategoryResponse> children,
                                      List<CategoryNameResponse> path) {}
