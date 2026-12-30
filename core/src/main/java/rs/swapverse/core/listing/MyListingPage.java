package rs.swapverse.core.listing;

import java.util.List;
import java.util.Map;

/** Counts are for every status, whatever the filter. */
record MyListingPage(List<MyListing> items, int page, int size, long total, Map<ListingStatus, Long> counts) {}
