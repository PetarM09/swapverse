package rs.swapverse.core.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Wrong sign-ins of one address, also when it has no account. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "sign_in_attempt")
public class SignInAttempt {
    @Id
    private String email;

    @Column(nullable = false)
    private int failed;

    @Column(nullable = false)
    private Instant expiresAt;
}
