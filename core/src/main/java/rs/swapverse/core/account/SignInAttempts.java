package rs.swapverse.core.account;

import java.time.OffsetDateTime;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

/**
 * Counts sign-ins by address. An attempt is counted before the password is checked, so many of them sent
 * at the same time cannot get around the limit. After the last allowed one the address waits.
 */
@Repository
class SignInAttempts {
    static final int LIMIT = 5;
    private static final String WAIT = "interval '15 minutes'";

    record Attempt(int number, long secondsToWait) {
        boolean allowed() {
            return number <= LIMIT;
        }

        int left() {
            return Math.max(0, LIMIT - number);
        }
    }

    private final JdbcClient db;

    SignInAttempts(JdbcClient db) {
        this.db = db;
    }

    Attempt count(String email) {
        return db.sql("""
                INSERT INTO sign_in_attempt AS a (email, failed, expires_at) VALUES (:email, 1, now() + %1$s)
                ON CONFLICT (email) DO UPDATE SET
                 failed = CASE WHEN a.expires_at <= now() THEN 1 ELSE least(a.failed, :limit) + 1 END,
                 expires_at = CASE WHEN a.expires_at <= now() OR a.failed < :limit THEN now() + %1$s ELSE a.expires_at END
                RETURNING failed AS number, ceil(extract(epoch FROM expires_at - now()))::bigint AS seconds_to_wait"""
                .formatted(WAIT)).param("email", email).param("limit", LIMIT).query(Attempt.class).single();
    }

    void clear(String email) {
        db.sql("DELETE FROM sign_in_attempt WHERE email = ?").param(email).update();
    }

    @Scheduled(fixedDelayString = "PT1H")
    void deleteExpired() {
        db.sql("DELETE FROM sign_in_attempt WHERE expires_at <= ?").param(OffsetDateTime.now()).update();
    }
}
