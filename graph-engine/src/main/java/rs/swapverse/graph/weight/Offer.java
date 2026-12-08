package rs.swapverse.graph.weight;

/**
 * What the compatibility rules need to know about a listing.
 *
 * @param valueMinor estimated value in minor currency units (para)
 * @param latitude approximate location of the owner
 */
public record Offer(int listingId, int ownerId, int categoryId, Condition condition,
                    long valueMinor, double latitude, double longitude) {}
