package rs.swapverse.graph.weight;

/**
 * A listing as the matching sees it. The value is in para; with {@code courier} the distance does not
 * matter if the other side also uses a courier.
 */
public record Offer(int listingId, int ownerId, int categoryId, Condition condition,
                    long valueMinor, double latitude, double longitude, boolean courier) {

    public Offer(int listingId, int ownerId, int categoryId, Condition condition,
                 long valueMinor, double latitude, double longitude) {
        this(listingId, ownerId, categoryId, condition, valueMinor, latitude, longitude, false);
    }
}
