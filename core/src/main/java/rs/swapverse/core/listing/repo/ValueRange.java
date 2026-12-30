package rs.swapverse.core.listing.repo;

/** Half of the values are between low and high; all four are null without listings. */
public record ValueRange(long listings, Long min, Long low, Long high, Long max) {}
