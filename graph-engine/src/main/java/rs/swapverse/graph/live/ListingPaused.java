package rs.swapverse.graph.live;

/** The owner paused the listing by hand. */
public record ListingPaused(int listingId) implements MarketEvent {}
