package rs.swapverse.core.listing.web;

import java.time.Instant;
import rs.swapverse.core.category.web.CategoryNameResponse;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingVersion;
import rs.swapverse.core.photo.web.PhotoResponse;
import rs.swapverse.core.place.domain.Place;
import rs.swapverse.core.place.web.PlaceResponse;

/** One listing in a list. */
public record ListingCardResponse(long id, String title, CategoryNameResponse category, Condition condition, long valueMinor,
                                  boolean courier, PhotoResponse photo, PlaceResponse place, Double distanceKm,
                                  Instant publishedAt) {
    /** @param near the place distances are measured from, or null */
    public static ListingCardResponse of(Listing listing, Place near) {
        ListingVersion version = listing.getVersion();
        Place place = listing.getOwnerProfile().getPlace();
        return new ListingCardResponse(listing.getId(), version.getTitle(), CategoryNameResponse.of(version.getCategory()),
                version.getCondition(), version.getValueMinor(), version.isCourier(),
                PhotoResponse.of(version.getPhotoIds().getFirst()), PlaceResponse.of(place), ListingResponse.distance(near, place),
                listing.getPublishedAt());
    }
}
