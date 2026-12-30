package rs.swapverse.core.listing;

import java.time.Instant;
import java.util.List;
import rs.swapverse.core.category.CategoryName;
import rs.swapverse.core.photo.Photo;

/** A listing as its owner sees it. A draft has no version and may have gaps. */
record MyListing(long id, ListingStatus status, Integer version, String title, String description,
                 List<CategoryName> category, Condition condition, Long valueMinor, boolean courier, List<Photo> photos,
                 Instant createdAt, Instant publishedAt, Instant changedAt) {
    Content content() {
        return new Content(title, description, category.isEmpty() ? null : category.getLast().slug(), condition,
                valueMinor, courier, photos.stream().map(Photo::id).toList());
    }
}
