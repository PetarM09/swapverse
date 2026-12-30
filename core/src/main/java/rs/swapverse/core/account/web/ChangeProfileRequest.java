package rs.swapverse.core.account.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Null means that the field stays as it is. */
public record ChangeProfileRequest(
        @Size(min = 1, max = 50, message = "Od 1 do 50 znakova")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Samo slova") String firstName,
        @Size(min = 1, max = 50, message = "Od 1 do 50 znakova")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Samo slova") String lastName,
        @Size(max = 300, message = "Najviše 300 znakova")
        @Pattern(regexp = "[^\\x00]*", message = "Samo tekst") String about,
        Integer placeId,
        @Min(value = 1, message = "Od 1 do 20 km") @Max(value = 20, message = "Od 1 do 20 km") Integer maxDistanceKm) {
    public ChangeProfileRequest {
        firstName = firstName == null ? null : firstName.strip();
        lastName = lastName == null ? null : lastName.strip();
        about = about == null ? null : about.strip();
    }
}
