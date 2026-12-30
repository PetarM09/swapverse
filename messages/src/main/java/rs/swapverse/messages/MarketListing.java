package rs.swapverse.messages;

/** Everything the matching service has to know about a listing. The value is in para. */
public record MarketListing(long listingId, long ownerId, long categoryId, String condition, long valueMinor,
                            double latitude, double longitude, boolean courier, MarketWish wish) {}
