package rs.swapverse.core.listing;

import java.time.Instant;
import java.util.List;
import rs.swapverse.core.category.CategoryName;
import rs.swapverse.core.photo.Photo;

record ListingVersion(int version, Instant createdAt, String title, String description, List<CategoryName> category,
                      Condition condition, long valueMinor, boolean courier, List<Photo> photos) {}
