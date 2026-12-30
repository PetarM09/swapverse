package rs.swapverse.core.category;

import java.util.List;

/** The path goes from the group down to the category itself. */
record CategoryDetails(String slug, String name, long listings, List<Category> children, List<CategoryName> path) {}
