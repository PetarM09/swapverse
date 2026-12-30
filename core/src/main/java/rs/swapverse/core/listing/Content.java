package rs.swapverse.core.listing;

import java.util.List;
import java.util.UUID;

/** What the owner says about the item. In a draft anything can be missing. */
record Content(String title, String description, String category, Condition condition, Long valueMinor,
               boolean courier, List<UUID> photos) {
    static final Content EMPTY = new Content("", "", null, null, null, false, List.of());
}
