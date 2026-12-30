package rs.swapverse.core.preference.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.listing.domain.Condition;

/** One version of what an owner wants. Only that of a draft is changed in place. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "preference_set")
public class PreferenceSet {
    @EmbeddedId
    private PreferenceSetId id;

    /** Any of them is fine. */
    @ManyToMany
    @JoinTable(name = "preference_rule", joinColumns = {
            @JoinColumn(name = "listing_id", referencedColumnName = "listing_id"),
            @JoinColumn(name = "preference_version", referencedColumnName = "version_no")},
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    @OrderBy("id")
    private Set<Category> categories = new LinkedHashSet<>();

    @Column(nullable = false)
    private boolean acceptRelated;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Condition minCondition;

    @Column(nullable = false)
    private long maxPayMinor;

    private Long maxReceiveMinor;

    @Column(nullable = false)
    private int maxDistanceKm;

    /** Ids of listings the owner marked with "I want this". */
    @ElementCollection
    @CollectionTable(name = "preference_favourite", joinColumns = {
            @JoinColumn(name = "listing_id", referencedColumnName = "listing_id"),
            @JoinColumn(name = "preference_version", referencedColumnName = "version_no")})
    @Column(name = "favourite_listing_id", nullable = false)
    private Set<Long> favourites = new HashSet<>();

    public PreferenceSet(long listingId, int versionNo, Preferences wanted, Set<Long> favourites) {
        this.id = new PreferenceSetId(listingId, versionNo);
        set(wanted, favourites);
    }

    public void fill(Preferences wanted, Set<Long> newFavourites) {
        set(wanted, newFavourites);
    }

    private void set(Preferences wanted, Set<Long> newFavourites) {
        categories.retainAll(wanted.categories());
        categories.addAll(wanted.categories());
        acceptRelated = wanted.acceptRelated();
        minCondition = wanted.minCondition();
        maxPayMinor = wanted.maxPayMinor();
        maxReceiveMinor = wanted.maxReceiveMinor();
        maxDistanceKm = wanted.maxDistanceKm();
        favourites.retainAll(newFavourites);
        favourites.addAll(newFavourites);
    }

    public Preferences wanted() {
        return new Preferences(Set.copyOf(categories), acceptRelated, minCondition, maxPayMinor, maxReceiveMinor, maxDistanceKm);
    }
}
