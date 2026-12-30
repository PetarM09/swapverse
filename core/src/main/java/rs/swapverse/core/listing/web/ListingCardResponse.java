package rs.swapverse.core.listing.web;

import java.time.Instant;
import java.util.List;
import rs.swapverse.core.category.web.CategoryNameResponse;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingVersion;
import rs.swapverse.core.photo.web.PhotoResponse;
import rs.swapverse.core.place.domain.Place;
import rs.swapverse.core.place.web.PlaceResponse;
import rs.swapverse.core.preference.web.PreferencesResponse;

/** One listing in a list. */
public record ListingCardResponse(long id, String title, CategoryNameResponse category, Condition condition, long valueMinor,
                                  boolean courier, PhotoResponse photo, List<CategoryNameResponse> wants, PlaceResponse place,
                                  Double distanceKm, Instant publishedAt, Boolean acceptsOffer) {
    public static ListingCardResponse of(Listing listing, Place near) {
        return of(listing, near, null);
    }

    /**
     * @param near         the place distances are measured from, or null
     * @param acceptsOffer would its owner accept what the person offers; null if nothing is offered
     */
    public static ListingCardResponse of(Listing listing, Place near, Boolean acceptsOffer) {
        ListingVersion version = listing.getVersion();
        Place place = listing.getOwnerProfile().getPlace();
        return new ListingCardResponse(listing.getId(), version.getTitle(), CategoryNameResponse.of(version.getCategory()),
                version.getCondition(), version.getValueMinor(), version.isCourier(),
                PhotoResponse.of(version.getPhotoIds().getFirst()), PreferencesResponse.of(listing.getPreferences()).categories(),
                PlaceResponse.of(place), distance(near, place), listing.getPublishedAt(), acceptsOffer);
    }

    /** Between the centres of two parts of town, to 0.1 km; null without a place to measure from. */
    public static Double distance(Place from, Place to) {
        return from == null ? null : Math.round(from.distanceKm(to) * 10) / 10.0;
    }
}
