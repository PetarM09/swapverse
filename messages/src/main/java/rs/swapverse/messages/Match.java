package rs.swapverse.messages;

import java.util.List;

/**
 * An offer that a listing could be given for.
 *
 * @param netCashMinor positive if the owner of the listing would pay, negative if they would receive
 */
public record Match(long listingId, MatchLevel level, List<MatchReason> reasons, long netCashMinor) {}
