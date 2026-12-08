package rs.swapverse.graph.weight;

/**
 * What the compatibility rules need to know about a listing.
 *
 * @param valueMinor estimated value in minor currency units (para)
 * @param latitude approximate location of the owner
 * @param courier the owner sends and receives this exchange by courier, so distance does not matter
 *     when the other side does the same; otherwise the exchange is in person
 */
public record Offer(int listingId, int ownerId, int categoryId, Condition condition,
                    long valueMinor, double latitude, double longitude, boolean courier) {

    /** An offer exchanged in person. */
    public Offer(int listingId, int ownerId, int categoryId, Condition condition,
                 long valueMinor, double latitude, double longitude) {
        this(listingId, ownerId, categoryId, condition, valueMinor, latitude, longitude, false);
    }
}
