package rs.swapverse.core.listing;

import java.time.Instant;
import java.util.List;
import rs.swapverse.core.category.CategoryName;
import rs.swapverse.core.photo.Photo;
import rs.swapverse.core.place.Place;

/** A listing as everybody sees it. The distance is null when there is no place to measure from. */
record Listing(long id, int version, String title, String description, List<CategoryName> category, Condition condition,
               long valueMinor, boolean courier, List<Photo> photos, Person owner, Place place, Double distanceKm,
               Instant publishedAt) {}
