package rs.swapverse.core.listing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import rs.swapverse.core.account.domain.Account;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.common.domain.BaseEntity;
import rs.swapverse.core.preference.domain.PreferenceSet;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "listing")
public class Listing extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private Account owner;

    /** The profile has the same id as the account. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", insertable = false, updatable = false)
    private Profile ownerProfile;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ListingStatus status = ListingStatus.DRAFT;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /** When it first came to the market; null for a draft. */
    private Instant publishedAt;

    @Column(name = "current_version")
    private Integer versionNo;

    /** What people see now; null for a draft. Read by its number, so a new version is seen after the next load. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id", referencedColumnName = "listing_id", insertable = false, updatable = false)
    @JoinColumn(name = "current_version", referencedColumnName = "version_no", insertable = false, updatable = false)
    private ListingVersion version;

    /** Which version of the preferences holds now; null for a draft without any. */
    @Setter
    @Column(name = "current_preferences")
    private Integer preferencesNo;

    /** Read by its number, like the version. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id", referencedColumnName = "listing_id", insertable = false, updatable = false)
    @JoinColumn(name = "current_preferences", referencedColumnName = "version_no", insertable = false, updatable = false)
    private PreferenceSet preferences;

    public Listing(Account owner) {
        this.owner = owner;
    }

    public void show(ListingVersion newVersion) {
        this.versionNo = newVersion.getId().versionNo();
    }

    public void publish(ListingVersion first, Instant now) {
        show(first);
        this.publishedAt = now;
        this.status = ListingStatus.ACTIVE;
    }
}
