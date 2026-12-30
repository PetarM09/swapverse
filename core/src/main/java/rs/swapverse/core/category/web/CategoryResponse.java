package rs.swapverse.core.category.web;

import java.util.List;

/** Listings are the active ones in this category and below it. */
public record CategoryResponse(String slug, String name, long listings, List<CategoryResponse> children) {}
