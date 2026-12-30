package rs.swapverse.core.preference;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.account.repo.ProfileRepository;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.category.repo.CategoryRepository;
import rs.swapverse.core.common.exception.ValidationException;
import rs.swapverse.core.listing.OwnListings;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.market.MarketFeed;
import rs.swapverse.core.preference.domain.PreferenceSet;
import rs.swapverse.core.preference.domain.Preferences;
import rs.swapverse.core.preference.repo.PreferenceSetRepository;
import rs.swapverse.core.preference.web.ChangePreferencesRequest;
import rs.swapverse.core.preference.web.PreferencesResponse;

/** What an owner wants for a listing. A draft has one version that changes, a published listing gets a new one. */
@Service
@RequiredArgsConstructor
public class PreferenceService {
    static final Set<ListingStatus> CHANGEABLE = EnumSet.of(ListingStatus.DRAFT, ListingStatus.ACTIVE, ListingStatus.PAUSED);

    private final PreferenceSetRepository preferences;
    private final OwnListings listings;
    private final CategoryRepository categories;
    private final ProfileRepository profiles;
    private final MarketFeed market;

    @Transactional(readOnly = true)
    public PreferencesResponse get(long owner, long listingId) {
        return of(listings.find(owner, listingId));
    }

    @Transactional
    public PreferencesResponse change(long owner, long listingId, ChangePreferencesRequest change) {
        Listing listing = listings.lock(owner, listingId, CHANGEABLE);
        boolean draft = listing.getStatus() == ListingStatus.DRAFT;
        if (!draft && !Objects.equals(listing.getPreferencesNo(), change.basedOn())) {
            throw OwnListings.changed(listing.getStatus());
        }
        Preferences wanted = checked(change, draft);
        PreferenceSet before = listing.getPreferences();
        if (before != null && before.wanted().equals(wanted)) {
            return PreferencesResponse.of(before);
        }
        return PreferencesResponse.of(save(listing, wanted, before == null ? Set.of() : before.getFavourites()));
    }

    /** What is wanted for a listing, also before the owner has saved anything. */
    public PreferencesResponse of(Listing listing) {
        PreferenceSet saved = listing.getPreferences();
        return saved == null ? PreferencesResponse.of(null, initial(listing)) : PreferencesResponse.of(saved);
    }

    /** Saves only the wishes; everything else stays as it is. The listing has to be locked. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void changeFavourites(Listing listing, Set<Long> favourites) {
        PreferenceSet before = listing.getPreferences();
        save(listing, before == null ? initial(listing) : before.wanted(), favourites);
    }

    /** Part of deleting a draft. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void delete(Listing draft) {
        listings.forgetPreferences(draft.getId()); // it must stop pointing to them first
        preferences.deleteAllOfListing(draft.getId());
    }

    private PreferenceSet save(Listing listing, Preferences wanted, Set<Long> favourites) {
        PreferenceSet before = listing.getPreferences();
        if (before != null && listing.getStatus() == ListingStatus.DRAFT) {
            before.fill(wanted, favourites);
            return before;
        }
        int version = before == null ? 1 : listing.getPreferencesNo() + 1;
        PreferenceSet next = preferences.saveAndFlush(new PreferenceSet(listing.getId(), version, wanted, favourites));
        listing.setPreferencesNo(version);
        if (listing.getStatus() != ListingStatus.DRAFT) {
            market.changed(listing.getId());
        }
        return next;
    }

    private Preferences initial(Listing listing) {
        return Preferences.initial(profiles.findById(listing.getOwner().getId()).map(Profile::getMaxDistanceKm).orElse(null));
    }

    private Preferences checked(ChangePreferencesRequest change, boolean draft) {
        Set<Category> wanted = new HashSet<>(categories.findAllPreciseBySlugIn(change.categories()));
        if (wanted.size() < change.categories().size()) {
            throw new ValidationException("categories", "Izaberi najpreciznije kategorije iz spiska");
        }
        if (wanted.isEmpty() && !draft) {
            throw new ValidationException("categories", "Dodaj bar jednu kategoriju");
        }
        if (change.maxPayMinor() % 100 != 0) {
            throw new ValidationException("maxPayMinor", "Unesi ceo broj dinara");
        }
        if (change.maxReceiveMinor() != null && change.maxReceiveMinor() % 100 != 0) {
            throw new ValidationException("maxReceiveMinor", "Unesi ceo broj dinara");
        }
        return new Preferences(wanted, change.acceptRelated(), change.minCondition(), change.maxPayMinor(),
                change.maxReceiveMinor(), change.maxDistanceKm());
    }
}
