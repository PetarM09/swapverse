package rs.swapverse.core.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.account.domain.Account;
import rs.swapverse.core.account.domain.AccountStatus;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.account.repo.AccountRepository;
import rs.swapverse.core.account.repo.ProfileRepository;
import rs.swapverse.core.auth.domain.CountedAttempt;
import rs.swapverse.core.auth.web.AccountResponse;
import rs.swapverse.core.auth.web.SignUpRequest;
import rs.swapverse.core.common.exception.ApiException;
import rs.swapverse.core.common.exception.ConflictException;
import rs.swapverse.core.common.exception.ValidationException;

@Service
public class AuthService {
    private static final int BCRYPT_BYTES = 72;

    private final AccountRepository accounts;
    private final ProfileRepository profiles;
    private final SignInAttemptService attempts;
    private final PasswordEncoder passwords;
    private final String hashOfNobody;

    public AuthService(AccountRepository accounts, ProfileRepository profiles, SignInAttemptService attempts,
                       PasswordEncoder passwords) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.attempts = attempts;
        this.passwords = passwords;
        this.hashOfNobody = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public AccountResponse signUp(SignUpRequest person) {
        if (tooLong(person.password())) {
            throw new ValidationException("password", "Lozinka je predugačka");
        }
        String email = normalized(person.email());
        if (accounts.findByEmail(email).isPresent()) {
            throw emailTaken();
        }
        Account account = Account.builder().email(email).passwordHash(passwords.encode(person.password()))
                .firstName(person.firstName()).lastName(person.lastName()).termsAcceptedAt(Instant.now()).build();
        try {
            accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException e) { // two people at the same moment
            throw emailTaken();
        }
        profiles.save(new Profile(account.getId()));
        return AccountResponse.of(account);
    }

    /** Not a transaction: a wrong attempt has to stay counted. */
    public AccountResponse signIn(String address, String password) {
        String email = normalized(address);
        CountedAttempt attempt = attempts.count(email);
        if (!attempt.allowed()) {
            throw tooManyAttempts(attempt);
        }
        Optional<Account> found = accounts.findByEmail(email).filter(a -> a.getStatus() != AccountStatus.DEACTIVATED);
        // an unknown address takes as long as a known one
        boolean matches = passwords.matches(password, found.map(Account::getPasswordHash).orElse(hashOfNobody));
        if (found.isEmpty() || !matches || tooLong(password)) {
            throw attempt.left() == 0 ? tooManyAttempts(attempt)
                    : new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "E-adresa i lozinka se ne poklapaju")
                            .with("attemptsLeft", attempt.left());
        }
        attempts.clear(email);
        if (found.get().getStatus() == AccountStatus.SUSPENDED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Nalog je zaustavljen");
        }
        return AccountResponse.of(found.get());
    }

    private static ApiException emailTaken() {
        return new ConflictException("EMAIL_TAKEN", "Ova adresa već ima nalog");
    }

    private static ApiException tooManyAttempts(CountedAttempt attempt) {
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
