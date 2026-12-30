package rs.swapverse.core.listing.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import rs.swapverse.core.listing.domain.Condition;
import rs.swapverse.core.listing.domain.ListingContent;

/** Null means that the field stays as it is. */
public record ChangeDraftRequest(
        @Size(max = 70, message = "Najviše 70 znakova")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Samo tekst u jednom redu") String title,
        @Size(max = 2000, message = "Najviše 2000 znakova")
        @Pattern(regexp = "[^\\x00]*", message = "Samo tekst") String description,
        @Pattern(regexp = "[a-z0-9-]*", message = "Ta kategorija ne postoji") String category,
        Condition condition,
        @Min(value = 100, message = VALUE) @Max(value = 10_000_000_000L, message = VALUE) Long valueMinor,
        Boolean courier,
        @Size(max = 8, message = "Najviše 8 slika") List<@NotNull(message = "Slika ne postoji") UUID> photos) {
    static final String VALUE = "Od 1 do 100.000.000 dinara";

    public ChangeDraftRequest {
        title = title == null ? null : title.strip();
        description = description == null ? null : description.strip();
    }

    public ListingContent over(ListingContent before) {
        return new ListingContent(title == null ? before.title() : title,
                description == null ? before.description() : description,
                category == null ? before.category() : category,
                condition == null ? before.condition() : condition,
                valueMinor == null ? before.valueMinor() : valueMinor,
                courier == null ? before.courier() : courier,
                photos == null ? before.photos() : photos);
    }
}
