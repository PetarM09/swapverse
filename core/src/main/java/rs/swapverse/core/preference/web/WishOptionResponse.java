package rs.swapverse.core.preference.web;

import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.photo.web.PhotoResponse;
import rs.swapverse.core.preference.domain.Trade;
import rs.swapverse.core.preference.domain.WishBlock;

/** One of my listings, and whether I could give it for the wanted one. */
public record WishOptionResponse(long listingId, String title, PhotoResponse photo, long netCashMinor, double distanceKm,
                                 Long limit, WishBlock blocked, boolean wished) {
    public static WishOptionResponse of(Listing mine, Listing wanted) {
        Trade trade = Trade.of(mine, wanted);
        return new WishOptionResponse(mine.getId(), mine.getVersion().getTitle(),
                PhotoResponse.of(mine.getVersion().getPhotoIds().getFirst()), trade.netCashMinor(),
                Math.round(trade.distanceKm() * 10) / 10.0, trade.limit(), trade.blocked(),
                mine.getPreferences().getFavourites().contains(wanted.getId()));
    }
}
