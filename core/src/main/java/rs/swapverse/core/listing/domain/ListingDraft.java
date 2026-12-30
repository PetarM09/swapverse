package rs.swapverse.core.listing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;
import rs.swapverse.core.category.domain.Category;

/** What the owner has filled in so far. Publishing turns it into version 1. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "listing_draft")
public class ListingDraft {
    @Id
    private Long listingId;

    @Column(nullable = false)
    private String title = "";

    @Column(nullable = false)
    private String description = "";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_code")
    private Condition condition;

    @Column(name = "estimated_value_minor")
    private Long valueMinor;

    @Column(nullable = false)
    private boolean courier;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<UUID> photoIds = List.of();

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public ListingDraft(long listingId) {
        this.listingId = listingId;
    }

    public void fill(ListingContent content, Category category) {
        this.title = content.title();
        this.description = content.description();
        this.category = category;
        this.condition = content.condition();
        this.valueMinor = content.valueMinor();
        this.courier = content.courier();
        this.photoIds = List.copyOf(content.photos());
    }

    public ListingContent content() {
        return new ListingContent(title, description, category == null ? null : category.getSlug(), condition, valueMinor,
                courier, List.copyOf(photoIds));
    }
}
