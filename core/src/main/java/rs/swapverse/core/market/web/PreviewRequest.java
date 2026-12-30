package rs.swapverse.core.market.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;
import rs.swapverse.core.listing.domain.Condition;

/**
 * What the owner is just choosing. A limit that is not sent is not chosen yet, so nothing is left out
 * because of it. Without a value or courier those of the listing count.
 */
public record PreviewRequest(
        @NotNull(message = "Izaberi kategorije") @Size(max = 100, message = "Najviše 100 kategorija")
        Set<@NotNull(message = CATEGORY) @Pattern(regexp = "[a-z0-9-]*", message = CATEGORY) String> categories,
        @NotNull(message = "Izaberi da li može i srodna kategorija") Boolean acceptRelated,
        @NotNull(message = "Izaberi stanje") Condition minCondition,
        @Min(value = 0, message = AMOUNT) Long maxPayMinor,
        @Min(value = 0, message = AMOUNT) Long maxReceiveMinor,
        @Min(value = 1, message = "Najmanje 1 km") Integer maxDistanceKm,
        @Min(value = 1, message = AMOUNT) @Max(value = MAX_VALUE, message = AMOUNT) Long valueMinor,
        Boolean courier) {
    static final String CATEGORY = "Izaberi kategorije iz spiska";
    static final String AMOUNT = "Unesi iznos do 100.000.000 din";
    static final long MAX_VALUE = 10_000_000_000L;
}
