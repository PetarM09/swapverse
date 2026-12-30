package rs.swapverse.core.category;

/** Listings are only those directly in this category. */
record CategoryRow(long id, Long parentId, String slug, String name, long listings) {}
