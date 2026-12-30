package rs.swapverse.core.listing.domain;

import java.util.List;
import java.util.UUID;

/** What the owner says about the item, with the slug of the category. In a draft anything can be missing. */
public record ListingContent(String title, String description, String category, Condition condition, Long valueMinor,
                             boolean courier, List<UUID> photos) {}
