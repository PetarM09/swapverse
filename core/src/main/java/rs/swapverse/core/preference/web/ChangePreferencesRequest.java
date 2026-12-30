package rs.swapverse.core.preference.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;
import rs.swapverse.core.listing.domain.Condition;

/** All of it at once. {@code basedOn} is the version the person was looking at, null for a draft. */
public record ChangePreferencesRequest(
        Integer basedOn,
        @NotNull(message = "Izaberi kategorije") @Size(max = 100, message = "Najviše 100 kategorija")
        Set<@NotNull(message = CATEGORY) @Pattern(regexp = "[a-z0-9-]*", message = CATEGORY) String> categories,
        @NotNull(message = "Izaberi da li može i srodna kategorija") Boolean acceptRelated,
        @NotNull(message = "Izaberi stanje") Condition minCondition,
        @NotNull(message = "Unesi koliko najviše doplaćuješ") @Min(value = 0, message = CASH) @Max(value = MAX_CASH, message = CASH)
        Long maxPayMinor,
        @Min(value = 0, message = CASH) @Max(value = MAX_CASH, message = CASH) Long maxReceiveMinor,
        @NotNull(message = DISTANCE) @Min(value = 1, message = DISTANCE) @Max(value = 20, message = DISTANCE) Integer maxDistanceKm) {
    static final String CATEGORY = "Izaberi kategorije iz spiska";
    static final String CASH = "Unesi iznos od 0 do 100.000.000 din";
    static final String DISTANCE = "Izaberi od 1 do 20 km";
    static final long MAX_CASH = 10_000_000_000L;
}
