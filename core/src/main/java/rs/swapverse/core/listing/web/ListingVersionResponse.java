package rs.swapverse.core.listing.web;

import java.time.Instant;
import java.util.List;
import rs.swapverse.core.category.web.CategoryNameResponse;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.listing.domain.ListingVersion;
import rs.swapverse.core.photo.web.PhotoResponse;

public record ListingVersionResponse(int version, Instant createdAt, String title, String description,
                                     List<CategoryNameResponse> category, Condition condition, long valueMinor,
                                     boolean courier, List<PhotoResponse> photos) {
    public static ListingVersionResponse of(ListingVersion version) {
        return new ListingVersionResponse(version.getId().versionNo(), version.getCreatedAt(), version.getTitle(),
                version.getDescription(), CategoryNameResponse.path(version.getCategory()), version.getCondition(),
                version.getValueMinor(), version.isCourier(), PhotoResponse.of(version.getPhotoIds()));
    }
}
