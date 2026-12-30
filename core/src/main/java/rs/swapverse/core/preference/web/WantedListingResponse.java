package rs.swapverse.core.preference.web;

import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.web.ListingCardResponse;
import rs.swapverse.core.photo.web.PhotoResponse;
import rs.swapverse.core.place.domain.Place;

public record WantedListingResponse(long id, String title, long valueMinor, PhotoResponse photo, String ownerFirstName,
                                    Double distanceKm) {
    /** @param near the place distances are measured from, or null */
    public static WantedListingResponse of(Listing listing, Place near) {
        return new WantedListingResponse(listing.getId(), listing.getVersion().getTitle(), listing.getVersion().getValueMinor(),
                PhotoResponse.of(listing.getVersion().getPhotoIds().getFirst()), listing.getOwner().getFirstName(),
                ListingCardResponse.distance(near, listing.getOwnerProfile().getPlace()));
    }
}
