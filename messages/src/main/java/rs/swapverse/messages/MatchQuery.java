package rs.swapverse.messages;

/** Asks what the owner of {@code listing} could get for it. The listing need not be on the market. */
public record MatchQuery(MarketListing listing, int size) {}
