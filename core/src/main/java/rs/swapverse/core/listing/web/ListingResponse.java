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

/** A listing as everybody sees it. The distance is null when there is no place to measure from. */
public record ListingResponse(long id, int version, String title, String description, List<CategoryNameResponse> category,
                              Condition condition, long valueMinor, boolean courier, List<PhotoResponse> photos,
                              OwnerResponse owner, PlaceResponse place, Double distanceKm, Instant publishedAt) {
    public static ListingResponse of(Listing listing, Place near) {
        ListingVersion version = listing.getVersion();
        Place place = listing.getOwnerProfile().getPlace();
        return new ListingResponse(listing.getId(), listing.getVersionNo(), version.getTitle(), version.getDescription(),
                CategoryNameResponse.path(version.getCategory()), version.getCondition(), version.getValueMinor(),
                version.isCourier(), PhotoResponse.of(version.getPhotoIds()), OwnerResponse.of(listing.getOwner()),
                PlaceResponse.of(place), distance(near, place), listing.getPublishedAt());
    }

    /** Between the centres of two parts of town, to 0.1 km. */
    static Double distance(Place from, Place to) {
        return from == null ? null : Math.round(from.distanceKm(to) * 10) / 10.0;
    }
}
