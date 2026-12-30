package rs.swapverse.core.preference;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.account.repo.ProfileRepository;
import rs.swapverse.core.common.exception.ConflictException;
import rs.swapverse.core.common.exception.NotFoundException;
import rs.swapverse.core.listing.OwnListings;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingDraft;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.listing.repo.ListingDraftRepository;
import rs.swapverse.core.listing.repo.ListingRepository;
import rs.swapverse.core.place.domain.Place;
import rs.swapverse.core.preference.domain.PreferenceSet;
import rs.swapverse.core.preference.domain.Trade;
import rs.swapverse.core.preference.domain.WishState;
import rs.swapverse.core.preference.web.NewWishRequest;
import rs.swapverse.core.preference.web.WantedListingResponse;
import rs.swapverse.core.preference.web.WishOptionResponse;
import rs.swapverse.core.preference.web.WishResponse;

/** "I want this": a wish always belongs to a listing the person would give for it. */
@Service
@RequiredArgsConstructor
public class WishService {
    private static final int MAX_WISHES = 50;
    private static final Set<ListingStatus> PUBLISHED = EnumSet.of(ListingStatus.ACTIVE, ListingStatus.PAUSED, ListingStatus.RESERVED);
    private static final Set<ListingStatus> OPEN = EnumSet.of(ListingStatus.DRAFT, ListingStatus.ACTIVE, ListingStatus.PAUSED,
            ListingStatus.RESERVED);
    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final ListingRepository listings;
    private final ListingDraftRepository drafts;
    private final ProfileRepository profiles;
    private final OwnListings ownListings;
    private final PreferenceService preferences;

    @Transactional(readOnly = true)
    public List<WishResponse> list(long owner) {
        List<Listing> mine = listings.findAllByOwnerIdAndStatusIn(owner, OPEN, NEWEST);
        Set<Long> wantedIds = mine.stream().flatMap(listing -> favourites(listing).stream()).collect(Collectors.toSet());
        Map<Long, Listing> wanted = listings.findAllById(wantedIds).stream()
                .collect(Collectors.toMap(Listing::getId, Function.identity()));
        Place near = profiles.findById(owner).map(Profile::getPlace).orElse(null);
        List<WishResponse> wishes = new ArrayList<>();
        for (Listing listing : mine) {
            for (Long id : new TreeSet<>(favourites(listing))) {
                wishes.add(new WishResponse(WantedListingResponse.of(wanted.get(id), near), listing.getId(), title(listing),
                        WishState.of(listing, wanted.get(id))));
            }
        }
        return wishes;
    }

    @Transactional(readOnly = true)
    public List<WishOptionResponse> options(long owner, long wantedId) {
        Listing wanted = wanted(owner, wantedId);
        return listings.findAllByOwnerIdAndStatusIn(owner, PUBLISHED, NEWEST).stream()
                .map(mine -> WishOptionResponse.of(mine, wanted)).toList();
    }

    /** All of them or none. The limits of a draft are not final, so they are not checked. */
    @Transactional
    public void add(long owner, NewWishRequest wish) {
        Listing wanted = wanted(owner, wish.wantedId());
        for (long id : new TreeSet<>(wish.listingIds())) { // always in the same order, so two requests do not block each other
            Listing mine = ownListings.lock(owner, id, OPEN);
            Set<Long> favourites = new HashSet<>(favourites(mine));
            if (!favourites.add(wanted.getId())) {
                continue;
            }
            Trade trade = mine.getStatus() == ListingStatus.DRAFT ? null : Trade.of(mine, wanted);
            if (trade != null && trade.blocked() != null) {
                throw new ConflictException("WISH_BLOCKED", "Taj predmet sada ne možeš da daš za ovaj oglas")
                        .with("reason", trade.blocked()).with("listingId", id);
            }
            if (favourites.size() > MAX_WISHES) {
                throw new ConflictException("TOO_MANY_WISHES", "Najviše 50 želja za jedan predmet").with("listingId", id);
            }
            preferences.changeFavourites(mine, favourites);
        }
    }

    @Transactional
    public void delete(long owner, long listingId, long wantedId) {
        Listing mine = ownListings.lock(owner, listingId, PreferenceService.CHANGEABLE);
        Set<Long> favourites = new HashSet<>(favourites(mine));
        if (favourites.remove(wantedId)) {
            preferences.changeFavourites(mine, favourites);
        }
    }

    private Listing wanted(long owner, long id) {
        return listings.findPublic(id).filter(listing -> listing.getOwner().getId() != owner)
                .orElseThrow(() -> new NotFoundException("Taj oglas ne postoji"));
    }

    private String title(Listing listing) {
        return listing.getStatus() == ListingStatus.DRAFT
                ? drafts.findById(listing.getId()).map(ListingDraft::getTitle).orElse("") : listing.getVersion().getTitle();
    }

    private static Set<Long> favourites(Listing listing) {
        PreferenceSet saved = listing.getPreferences();
        return saved == null ? Set.of() : saved.getFavourites();
    }
}
