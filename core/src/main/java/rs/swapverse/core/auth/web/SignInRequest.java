package rs.swapverse.core.auth.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignInRequest(
        @NotNull(message = "Unesi e-adresu") @Size(max = 254, message = "Adresa je predugačka")
        @Email(regexp = SignUpRequest.EMAIL, message = "Adresa nije ispravna") String email,
        @NotNull(message = "Unesi lozinku") @Size(min = 1, max = 1000, message = "Unesi lozinku") String password,
        @NotNull(message = "Nedostaje izbor") Boolean remember) {
    public SignInRequest {
        email = email == null ? null : email.strip();
    }

    @Override
    public String toString() {
        return "SignInRequest[...]"; // never the password in a log
    }
}
