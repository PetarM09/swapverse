package rs.swapverse.core.auth.web;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignUpRequest(
        @NotBlank(message = "Unesi ime") @Size(max = 50, message = "Najviše 50 znakova")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Samo slova") String firstName,
        @NotBlank(message = "Unesi prezime") @Size(max = 50, message = "Najviše 50 znakova")
        @Pattern(regexp = "\\P{Cntrl}*", message = "Samo slova") String lastName,
        @NotNull(message = "Unesi e-adresu") @Size(max = 254, message = "Adresa je predugačka")
        @Email(regexp = EMAIL, message = "Adresa nije ispravna") String email,
        @NotNull(message = "Unesi lozinku") @Size(min = 12, message = "Najmanje 12 znakova") String password,
        @NotNull(message = ACCEPT) @AssertTrue(message = ACCEPT) Boolean acceptsTerms) {
    private static final String ACCEPT = "Potrebno je da prihvatiš uslove";
    static final String EMAIL = "[^\\s\\p{Cntrl}@]+@[^\\s\\p{Cntrl}@]+\\.[^\\s\\p{Cntrl}@]+";

    public SignUpRequest {
        firstName = firstName == null ? null : firstName.strip();
        lastName = lastName == null ? null : lastName.strip();
        email = email == null ? null : email.strip();
    }

    @Override
    public String toString() {
        return "SignUpRequest[...]"; // never the password in a log
    }
}
