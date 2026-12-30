package rs.swapverse.core.account;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.place.PlaceRepository;
import rs.swapverse.core.web.ApiException;

@Service
class AccountService {
    private static final int BCRYPT_BYTES = 72;

    private final AccountRepository accounts;
    private final SignInAttempts attempts;
    private final PlaceRepository places;
    private final PasswordEncoder passwords;
    private final String hashOfNobody;

    AccountService(AccountRepository accounts, SignInAttempts attempts, PlaceRepository places, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.attempts = attempts;
        this.places = places;
        this.passwords = passwords;
        this.hashOfNobody = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public Account signUp(SignUpRequest person) {
        if (tooLong(person.password())) {
            throw ApiException.invalid("password", "Lozinka je predugačka");
        }
        try {
            return accounts.create(person, normalized(person.email()), passwords.encode(person.password()));
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Ova adresa već ima nalog");
        }
    }

    /** Not a transaction: a wrong attempt has to stay counted. */
    public Account signIn(String address, String password) {
        String email = normalized(address);
        SignInAttempts.Attempt attempt = attempts.count(email);
        if (!attempt.allowed()) {
            throw tooManyAttempts(attempt);
        }
        Optional<StoredAccount> found = accounts.byEmail(email).filter(a -> !a.status().equals("DEACTIVATED"));
        // an unknown address takes as long as a known one
        boolean matches = passwords.matches(password, found.map(StoredAccount::passwordHash).orElse(hashOfNobody));
        if (found.isEmpty() || !matches || tooLong(password)) {
            throw attempt.left() == 0 ? tooManyAttempts(attempt)
                    : new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "E-adresa i lozinka se ne poklapaju")
                            .with("attemptsLeft", attempt.left());
        }
        attempts.clear(email);
        if (found.get().status().equals("SUSPENDED")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Nalog je zaustavljen");
        }
        return found.get().account();
    }

    public Profile profile(long accountId) {
        return accounts.profile(accountId);
    }

    @Transactional
    public Profile change(long accountId, ProfileChange change) {
        if (change.placeId() != null && !places.exists(change.placeId())) {
            throw ApiException.invalid("placeId", "Izaberi deo grada iz spiska");
        }
        accounts.change(accountId, change);
        return accounts.profile(accountId);
    }

    private static ApiException tooManyAttempts(SignInAttempts.Attempt attempt) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS", "Previše pokušaja, sačekaj malo")
                .withHeader(HttpHeaders.RETRY_AFTER, Long.toString(attempt.secondsToWait()));
    }

    /** bcrypt would ignore the rest. */
    private static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_BYTES;
    }

    private static String normalized(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
