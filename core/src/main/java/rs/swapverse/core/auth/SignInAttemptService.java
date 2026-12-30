package rs.swapverse.core.auth;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.auth.domain.CountedAttempt;
import rs.swapverse.core.auth.repo.AttemptRow;
import rs.swapverse.core.auth.repo.SignInAttemptRepository;

/**
 * Counts sign-ins by address. An attempt is counted before the password is checked, so many of them sent
 * at the same time cannot get around the limit. After the last allowed one the address waits.
 */
@Service
@RequiredArgsConstructor
public class SignInAttemptService {
    private final SignInAttemptRepository attempts;

    @Transactional
    public CountedAttempt count(String email) {
        AttemptRow row = attempts.count(email, CountedAttempt.LIMIT);
        return new CountedAttempt(row.getNumber(), row.getSecondsToWait());
    }

    @Transactional
    public void clear(String email) {
        attempts.deleteByEmail(email);
    }

    @Transactional
    @Scheduled(fixedDelayString = "PT1H")
    public void deleteExpired() {
        attempts.deleteExpired(Instant.now());
    }
}
