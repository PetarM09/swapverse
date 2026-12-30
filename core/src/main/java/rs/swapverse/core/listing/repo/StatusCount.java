package rs.swapverse.core.listing.repo;

import rs.swapverse.core.listing.domain.ListingStatus;

public record StatusCount(ListingStatus status, long listings) {}
