package rs.swapverse.graph.live;

/** The listing leaves the market for good: withdrawn, changed (added again as new) or gone elsewhere. */
public record ListingWithdrawn(int listingId) implements MarketEvent {}
