package rs.swapverse.core.category;

import java.util.List;

/** Listings are the active ones in this category and below it. */
record Category(String slug, String name, long listings, List<Category> children) {}
