package rs.swapverse.core.listing.web;

import java.util.List;
import java.util.Map;
import rs.swapverse.core.listing.domain.ListingStatus;

/** Counts are for every status, whatever the filter. */
public record MyListingPageResponse(List<MyListingResponse> items, int page, int size, long total,
                                    Map<ListingStatus, Long> counts) {}
