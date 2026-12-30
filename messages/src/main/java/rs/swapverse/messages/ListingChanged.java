package rs.swapverse.messages;

/**
 * How a listing stands now, not what was done to it, so a message can be repeated or skipped. Of two
 * messages about the same listing the one with the higher revision is newer.
 *
 * @param listing null if the listing is gone
 */
public record ListingChanged(long revision, long listingId, ListingState state, MarketListing listing) {}
