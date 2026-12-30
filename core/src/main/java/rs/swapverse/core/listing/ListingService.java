package rs.swapverse.core.listing;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.account.repo.ProfileRepository;
import rs.swapverse.core.auth.security.SignedIn;
import rs.swapverse.core.category.repo.CategoryRepository;
import rs.swapverse.core.common.exception.NotFoundException;
import rs.swapverse.core.common.exception.ValidationException;
import rs.swapverse.core.common.web.PageResponse;
import rs.swapverse.core.listing.repo.ListingRepository;
import rs.swapverse.core.listing.repo.ListingSpecifications;
import rs.swapverse.core.listing.web.ListingCardResponse;
import rs.swapverse.core.listing.web.ListingFilter;
import rs.swapverse.core.listing.web.ListingResponse;
import rs.swapverse.core.listing.web.ListingSort;
import rs.swapverse.core.listing.web.ValueRangeResponse;
import rs.swapverse.core.market.MatchService;
import rs.swapverse.core.place.domain.Place;
import rs.swapverse.core.place.repo.PlaceRepository;
import rs.swapverse.messages.Neighbours;

/** Listings for everybody: only published ones of people whose account is active. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListingService {
    private final ListingRepository listings;
    private final CategoryRepository categories;
    private final ProfileRepository profiles;
    private final PlaceRepository places;
    private final MatchService matches;

    /** @param me null for a guest */
    public PageResponse<ListingCardResponse> find(SignedIn me, ListingFilter filter) {
        if (filter.category() != null) {
            checkCategory(filter.category());
        }
        Place near = measuredFrom(filter.near(), me);
        if (near == null && (filter.maxKm() != null || filter.sort() == ListingSort.NEAREST)) {
            throw new ValidationException("near", "Izaberi deo grada od kog se meri");
        }
        Neighbours neighbours = neighbours(me, filter);
        return PageResponse.of(listings.findAll(ListingSpecifications.matching(filter, near, neighbours, me == null ? null : me.accountId()),
                PageRequest.of(filter.page(), filter.size())), listing -> ListingCardResponse.of(listing, near,
                neighbours == null ? null : neighbours.receivers().contains(listing.getId())));
    }

    public ListingResponse get(SignedIn me, long id, Integer near) {
        Place from = measuredFrom(near, me);
        return listings.findPublic(id).map(listing -> ListingResponse.of(listing, from))
                .orElseThrow(() -> new NotFoundException("Taj oglas ne postoji"));
    }

    public ValueRangeResponse valueRange(String category) {
        checkCategory(category);
        return ValueRangeResponse.of(listings.valueRange(category));
    }

    /** Null if the person did not say which listing they offer. */
    private Neighbours neighbours(SignedIn me, ListingFilter filter) {
        if (me != null && filter.offer() != null) {
            return matches.neighbours(me.accountId(), filter.offer());
        }
        if (filter.offer() != null || filter.accepting() || filter.sort() == ListingSort.BEST) {
            throw new ValidationException("offer", "Izaberi svoj oglas sa kojim se poredi");
        }
        return null;
    }

    private Place measuredFrom(Integer near, SignedIn me) {
        if (near != null) {
            return places.findById(near).orElseThrow(() -> new ValidationException("near", "Izaberi deo grada iz spiska"));
        }
        return me == null ? null : profiles.findById(me.accountId()).map(Profile::getPlace).orElse(null);
    }

    private void checkCategory(String slug) {
        if (!categories.existsBySlug(slug)) {
            throw new ValidationException("category", "Ta kategorija ne postoji");
        }
    }
}
