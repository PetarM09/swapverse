package rs.swapverse.core.listing.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;
import rs.swapverse.core.category.domain.Category;

/** Never changes: every change of a published listing is a new version. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Immutable
@Table(name = "listing_version")
public class ListingVersion {
    @EmbeddedId
    private ListingVersionId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_code", nullable = false)
    private Condition condition;

    @Column(name = "estimated_value_minor", nullable = false)
    private long valueMinor;

    @Column(nullable = false)
    private boolean courier;

    /** Title, description and names of the categories; the database keeps it in small letters without accents. */
    @ColumnTransformer(write = "unaccent(lower(?))")
    @Column(nullable = false)
    private String searchText;

    @ElementCollection
    @CollectionTable(name = "listing_image", joinColumns = {
            @JoinColumn(name = "listing_id", referencedColumnName = "listing_id"),
            @JoinColumn(name = "version_no", referencedColumnName = "version_no")})
    @OrderColumn(name = "position")
    @Column(name = "photo_id", nullable = false)
    private List<UUID> photoIds = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public ListingVersion(long listingId, int versionNo, ListingContent content, Category category) {
        this.id = new ListingVersionId(listingId, versionNo);
        this.category = category;
        this.title = content.title();
        this.description = content.description();
        this.condition = content.condition();
        this.valueMinor = content.valueMinor();
        this.courier = content.courier();
        this.photoIds.addAll(content.photos());
        this.searchText = title + " " + description + " " + String.join(" ", category.path().stream().map(Category::getName).toList());
    }

    public ListingContent content() {
        return new ListingContent(title, description, category.getSlug(), condition, valueMinor, courier, List.copyOf(photoIds));
    }
}
