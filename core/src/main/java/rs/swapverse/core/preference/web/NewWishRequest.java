package rs.swapverse.core.preference.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** @param listingIds what the person would give for it */
public record NewWishRequest(
        @NotNull(message = "Izaberi oglas koji želiš") Long wantedId,
        @NotNull(message = CHOOSE) @Size(min = 1, max = 20, message = CHOOSE) Set<@NotNull(message = CHOOSE) Long> listingIds) {
    static final String CHOOSE = "Izaberi od 1 do 20 svojih predmeta";
}
