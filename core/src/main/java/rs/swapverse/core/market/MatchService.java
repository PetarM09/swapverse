package rs.swapverse.core.market;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.swapverse.core.account.domain.Profile;
import rs.swapverse.core.account.repo.ProfileRepository;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.category.repo.CategoryRepository;
import rs.swapverse.core.common.exception.FieldProblem;
import rs.swapverse.core.common.exception.ValidationException;
import rs.swapverse.core.listing.OwnListings;
import rs.swapverse.core.listing.domain.Listing;
import rs.swapverse.core.listing.domain.ListingContent;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.listing.repo.ListingDraftRepository;
import rs.swapverse.core.listing.repo.ListingRepository;
import rs.swapverse.core.listing.web.ListingCardResponse;
import rs.swapverse.core.market.web.MatchResponse;
import rs.swapverse.core.market.web.MatchesResponse;
import rs.swapverse.core.market.web.PreviewRequest;
import rs.swapverse.core.place.domain.Place;
import rs.swapverse.core.preference.domain.PreferenceSet;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MarketWish;
import rs.swapverse.messages.MatchLevel;
import rs.swapverse.messages.MatchQuery;
import rs.swapverse.messages.MatchResult;
import rs.swapverse.messages.Neighbours;

/** What fits a listing of a person. The matching service decides, so screens show what it would really offer. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MatchService {
    private final OwnListings ownListings;
    private final ListingRepository listings;
    private final ListingDraftRepository drafts;
    private final CategoryRepository categories;
    private final ProfileRepository profiles;
    private final MatchingClient matching;

    /** With what is saved. */
    public MatchesResponse matches(long owner, long id, int size) {
        Listing mine = ownListings.find(owner, id);
        PreferenceSet wants = mine.getPreferences();
        if (wants == null) {
            throw new ValidationException("categories", "Dodaj bar jednu kategoriju koju tražiš");
        }
        return ask(mine, null, null, wish(wants), size);
    }

    /** With what the owner is just choosing; nothing is saved. */
    public MatchesResponse preview(long owner, long id, PreviewRequest wants, int size) {
        Listing mine = ownListings.find(owner, id);
        Set<Long> wanted = categories.findAllPreciseBySlugIn(wants.categories()).stream()
                .map(Category::getId).collect(Collectors.toSet());
        if (wanted.size() < wants.categories().size()) {
            throw new ValidationException("categories", "Izaberi najpreciznije kategorije iz spiska");
        }
        Set<Long> favourites = mine.getPreferences() == null ? Set.of() : Set.copyOf(mine.getPreferences().getFavourites());
        return ask(mine, wants.valueMinor(), wants.courier(), new MarketWish(wanted, wants.acceptRelated(), wants.minCondition().name(),
                wants.maxPayMinor(), wants.maxReceiveMinor(), wants.maxDistanceKm(), favourites), size);
    }

    /** What the owner of a published listing would accept for it, and who would accept it. */
    public Neighbours neighbours(long owner, long id) {
        Listing mine = ownListings.find(owner, id);
        if (!Set.of(ListingStatus.ACTIVE, ListingStatus.RESERVED, ListingStatus.PAUSED).contains(mine.getStatus())) {
            throw new ValidationException("offer", "Izaberi objavljen oglas");
        }
        return matching.neighbours(marketListing(mine, null, null, wish(mine.getPreferences())));
    }

    private MatchesResponse ask(Listing mine, Long value, Boolean courier, MarketWish wish, int size) {
        MatchResult found = matching.matches(new MatchQuery(marketListing(mine, value, courier, wish), size));
        Place near = place(mine);
        // the search can be a moment behind, so what has just left the market is not shown
        Map<Long, Listing> shown = listings.findAllById(found.best().stream().map(match -> match.listingId()).toList()).stream()
                .filter(listing -> listing.getStatus() == ListingStatus.ACTIVE || listing.getStatus() == ListingStatus.RESERVED)
                .collect(Collectors.toMap(Listing::getId, Function.identity()));
        List<MatchResponse> best = found.best().stream().filter(match -> shown.containsKey(match.listingId()))
                .map(match -> new MatchResponse(ListingCardResponse.of(shown.get(match.listingId()), near),
                        match.level(), match.reasons(), match.netCashMinor())).toList();
        return new MatchesResponse(found.total(), found.levels().get(MatchLevel.EXCELLENT), found.levels().get(MatchLevel.GOOD),
                found.levels().get(MatchLevel.WEAK), found.byCourier(), best);
    }

    private MarketListing marketListing(Listing mine, Long value, Boolean courier, MarketWish wish) {
        ListingContent content = mine.getStatus() == ListingStatus.DRAFT
                ? drafts.findById(mine.getId()).orElseThrow().content() : mine.getVersion().content();
        Long valueMinor = value != null ? value : content.valueMinor();
        Place place = place(mine);
        List<FieldProblem> missing = new ArrayList<>();
        if (content.category() == null) {
            missing.add(new FieldProblem("category", "Izaberi kategoriju"));
        }
        if (content.condition() == null) {
            missing.add(new FieldProblem("condition", "Izaberi stanje"));
        }
        if (valueMinor == null) {
            missing.add(new FieldProblem("valueMinor", "Unesi vrednost"));
        }
        if (place == null) {
            missing.add(new FieldProblem("place", "Izaberi svoj deo grada u profilu"));
        }
        if (!missing.isEmpty()) {
            throw new ValidationException(missing);
        }
        return new MarketListing(mine.getId(), mine.getOwner().getId(),
                categories.findPreciseBySlug(content.category()).orElseThrow().getId(), content.condition().name(), valueMinor,
                place.getLatitude().doubleValue(), place.getLongitude().doubleValue(), courier != null ? courier : content.courier(), wish);
    }

    private Place place(Listing mine) {
        return profiles.findById(mine.getOwner().getId()).map(Profile::getPlace).orElse(null);
    }

    private static MarketWish wish(PreferenceSet saved) {
        return new MarketWish(saved.getCategories().stream().map(Category::getId).collect(Collectors.toSet()),
                saved.isAcceptRelated(), saved.getMinCondition().name(), saved.getMaxPayMinor(), saved.getMaxReceiveMinor(),
                saved.getMaxDistanceKm(), Set.copyOf(saved.getFavourites()));
    }
}
