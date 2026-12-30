package rs.swapverse.core.listing.web;

import rs.swapverse.core.listing.repo.ValueRange;

/** The four values are null when there are too few listings to tell. */
public record ValueRangeResponse(long listings, Long minMinor, Long lowMinor, Long highMinor, Long maxMinor) {
    private static final int ENOUGH = 5;

    public static ValueRangeResponse of(ValueRange range) {
        return range.listings() < ENOUGH ? new ValueRangeResponse(range.listings(), null, null, null, null)
                : new ValueRangeResponse(range.listings(), range.min(), range.low(), range.high(), range.max());
    }
}
