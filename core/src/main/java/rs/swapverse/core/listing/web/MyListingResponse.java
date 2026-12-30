package rs.swapverse.core.listing.web;

import java.time.Instant;
import java.util.List;
import rs.swapverse.core.category.web.CategoryNameResponse;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingDraft;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.listing.domain.ListingVersion;
import rs.swapverse.core.photo.web.PhotoResponse;
import rs.swapverse.core.preference.web.PreferencesResponse;

/** A listing as its owner sees it. A draft has no version and may have gaps. */
public record MyListingResponse(long id, ListingStatus status, Integer version, String title, String description,
                                List<CategoryNameResponse> category, Condition condition, Long valueMinor, boolean courier,
                                List<PhotoResponse> photos, PreferencesResponse wants, Instant createdAt,
                                Instant publishedAt, Instant changedAt) {
    public static MyListingResponse of(Listing listing, ListingDraft draft, PreferencesResponse wants) {
        return new MyListingResponse(listing.getId(), listing.getStatus(), null, draft.getTitle(), draft.getDescription(),
                CategoryNameResponse.path(draft.getCategory()), draft.getCondition(), draft.getValueMinor(), draft.isCourier(),
                PhotoResponse.of(draft.getPhotoIds()), wants, listing.getCreatedAt(), null, draft.getUpdatedAt());
    }

    public static MyListingResponse of(Listing listing, ListingVersion version, PreferencesResponse wants) {
        return new MyListingResponse(listing.getId(), listing.getStatus(), listing.getVersionNo(), version.getTitle(),
                version.getDescription(), CategoryNameResponse.path(version.getCategory()), version.getCondition(),
                version.getValueMinor(), version.isCourier(), PhotoResponse.of(version.getPhotoIds()), wants,
                listing.getCreatedAt(), listing.getPublishedAt(), version.getCreatedAt());
    }
}
