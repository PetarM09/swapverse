package rs.swapverse.core.account.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import rs.swapverse.core.place.domain.Place;

/** What a person tells about themselves; has the same id as the account. */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "user_profile")
public class Profile {
    @Id
    @Column(name = "user_id")
    private Long accountId;

    @Column(name = "bio")
    private String about;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "place_id")
    private Place place;

    private Short maxDistanceKm;

    public Profile(long accountId) {
        this.accountId = accountId;
    }
}
