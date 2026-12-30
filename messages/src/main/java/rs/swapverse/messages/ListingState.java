package rs.swapverse.messages;

/** Where a listing is for the matching service. */
public enum ListingState {
    ON_MARKET,
    /** Off the market, but it can come back unchanged. */
    PAUSED,
    GONE
}
