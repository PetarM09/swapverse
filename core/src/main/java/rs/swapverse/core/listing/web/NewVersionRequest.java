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

/** Everything is sent, also what did not change. {@code basedOn} is the version the person was looking at. */
public record NewVersionRequest(
        @NotNull(message = "Osveži stranu, pa pokušaj ponovo") Integer basedOn,
        @NotNull(message = "Unesi naslov") @Size(max = 70, message = "Najviše 70 znakova")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Samo tekst u jednom redu") String title,
        @NotNull(message = "Unesi opis") @Size(max = 2000, message = "Najviše 2000 znakova")
        @Pattern(regexp = "[^\\x00]*", message = "Samo tekst") String description,
        @NotNull(message = "Izaberi kategoriju")
        @Pattern(regexp = "[a-z0-9-]*", message = "Ta kategorija ne postoji") String category,
        @NotNull(message = "Izaberi stanje") Condition condition,
        @NotNull(message = "Unesi vrednost")
        @Min(value = 100, message = ChangeDraftRequest.VALUE) @Max(value = 10_000_000_000L, message = ChangeDraftRequest.VALUE) Long valueMinor,
        @NotNull(message = "Izaberi da li šalješ kurirom") Boolean courier,
        @NotNull(message = "Dodaj bar jednu sliku")
        @Size(max = 8, message = "Najviše 8 slika") List<@NotNull(message = "Slika ne postoji") UUID> photos) {
    public NewVersionRequest {
        title = title == null ? null : title.strip();
        description = description == null ? null : description.strip();
    }

    public ListingContent content() {
        return new ListingContent(title, description, category, condition, valueMinor, courier, photos);
    }
}
