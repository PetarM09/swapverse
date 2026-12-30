package rs.swapverse.core.listing;

/** Half of the values are between low and high. All four are null when there are too few listings to tell. */
record ValueRange(long listings, Long minMinor, Long lowMinor, Long highMinor, Long maxMinor) {}
