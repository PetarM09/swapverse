package rs.swapverse.core.listing;

import java.time.Instant;
import rs.swapverse.core.category.CategoryName;
import rs.swapverse.core.photo.Photo;
import rs.swapverse.core.place.Place;

/** One listing in a list. */
record ListingCard(long id, String title, CategoryName category, Condition condition, long valueMinor, boolean courier,
                   Photo photo, Place place, Double distanceKm, Instant publishedAt) {}
