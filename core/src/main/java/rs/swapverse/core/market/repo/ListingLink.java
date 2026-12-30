package rs.swapverse.core.market.repo;

/** A listing and the id of something its owner wants: a category or another listing. */
public record ListingLink(Long listingId, Long wantedId) {}
