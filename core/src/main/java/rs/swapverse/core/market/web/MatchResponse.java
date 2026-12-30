package rs.swapverse.core.market.web;

import java.util.List;
import rs.swapverse.core.listing.web.ListingCardResponse;
import rs.swapverse.messages.MatchLevel;
import rs.swapverse.messages.MatchReason;

/** A listing that fits, and what the owner would pay (positive) or receive (negative) with it. */
public record MatchResponse(ListingCardResponse listing, MatchLevel level, List<MatchReason> reasons, long netCashMinor) {}
