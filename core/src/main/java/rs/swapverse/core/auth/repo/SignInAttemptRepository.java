package rs.swapverse.core.auth.repo;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import rs.swapverse.core.auth.domain.SignInAttempt;

@Repository
public interface SignInAttemptRepository extends JpaRepository<SignInAttempt, String> {
    /** One statement, so attempts sent at the same time are all counted. */
    @Query(nativeQuery = true, value = """
            INSERT INTO sign_in_attempt AS a (email, failed, expires_at) VALUES (:email, 1, now() + interval '15 minutes')
            ON CONFLICT (email) DO UPDATE SET
             failed = CASE WHEN a.expires_at <= now() THEN 1 ELSE least(a.failed, :limit) + 1 END,
             expires_at = CASE WHEN a.expires_at <= now() OR a.failed < :limit THEN now() + interval '15 minutes'
                               ELSE a.expires_at END
            RETURNING failed AS "number", cast(ceil(extract(epoch FROM expires_at - now())) AS bigint) AS "secondsToWait\"""")
    AttemptRow count(String email, int limit);

    @Modifying
    @Query("DELETE FROM SignInAttempt a WHERE a.email = :email")
    void deleteByEmail(String email);

    @Modifying
    @Query("DELETE FROM SignInAttempt a WHERE a.expiresAt <= :time")
    void deleteExpired(Instant time);
}
