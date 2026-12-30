package rs.swapverse.core.preference.domain;

import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingStatus;

/**
 * What giving one published listing for another would mean for its owner.
 *
 * @param netCashMinor positive if the owner would pay, negative if they would receive
 * @param blocked      null if nothing is in the way
 * @param limit        the limit that is in the way, null if none is
 */
public record Trade(long netCashMinor, double distanceKm, WishBlock blocked, Long limit) {
    public static Trade of(Listing mine, Listing wanted) {
        PreferenceSet terms = mine.getPreferences();
        long cash = wanted.getVersion().getValueMinor() - mine.getVersion().getValueMinor();
        double distance = mine.getOwnerProfile().getPlace().distanceKm(wanted.getOwnerProfile().getPlace());
        boolean byCourier = mine.getVersion().isCourier() && wanted.getVersion().isCourier();
        if (mine.getStatus() == ListingStatus.RESERVED) {
            return new Trade(cash, distance, WishBlock.IN_PROPOSAL, null);
        }
        if (mine.getStatus() == ListingStatus.PAUSED) {
            return new Trade(cash, distance, WishBlock.PAUSED, null);
        }
        if (cash > terms.getMaxPayMinor()) {
            return new Trade(cash, distance, WishBlock.PAY_LIMIT, terms.getMaxPayMinor());
        }
        if (terms.getMaxReceiveMinor() != null && -cash > terms.getMaxReceiveMinor()) {
            return new Trade(cash, distance, WishBlock.RECEIVE_LIMIT, terms.getMaxReceiveMinor());
        }
        if (distance > terms.getMaxDistanceKm() && !byCourier) {
            return new Trade(cash, distance, WishBlock.DISTANCE, (long) terms.getMaxDistanceKm());
        }
        return new Trade(cash, distance, null, null);
    }
}
