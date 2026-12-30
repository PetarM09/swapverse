package rs.swapverse.core.preference.web;

import rs.swapverse.core.preference.domain.WishState;

/** @param listingTitle empty for a draft without a title */
public record WishResponse(WantedListingResponse wanted, long listingId, String listingTitle, WishState state) {}
