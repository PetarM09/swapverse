package rs.swapverse.core.preference.domain;

import rs.swapverse.core.account.domain.AccountStatus;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingStatus;

/** GONE means that the wanted listing is not on the market now; the others are about the listing given for it. */
public enum WishState {
    WAITING, DRAFT, PAUSED, GONE;

    public static WishState of(Listing mine, Listing wanted) {
        boolean onMarket = wanted.getStatus() == ListingStatus.ACTIVE || wanted.getStatus() == ListingStatus.RESERVED;
        if (!onMarket || wanted.getOwner().getStatus() != AccountStatus.ACTIVE) {
            return GONE;
        }
        return switch (mine.getStatus()) {
            case DRAFT -> DRAFT;
            case PAUSED -> PAUSED;
            default -> WAITING;
        };
    }
}
