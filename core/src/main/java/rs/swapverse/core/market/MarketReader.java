package rs.swapverse.core.market;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import rs.swapverse.core.category.domain.Category;
import rs.swapverse.core.category.repo.CategoryRepository;
import rs.swapverse.core.listing.domain.ListingStatus;
import rs.swapverse.core.market.repo.ListingLink;
import rs.swapverse.core.market.repo.MarketRepository;
import rs.swapverse.core.market.repo.MarketRow;
import rs.swapverse.messages.ListingChanged;
import rs.swapverse.messages.ListingState;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MarketSnapshot;
import rs.swapverse.messages.MarketWish;

/** Reads listings for the matching service. */
@Component
public class MarketReader {
    private static final int AT_ONCE = 5000;

    private final MarketRepository market;
    private final CategoryRepository categories;
    private final TransactionTemplate oneMoment;

    public MarketReader(MarketRepository market, CategoryRepository categories, PlatformTransactionManager transactions) {
        this.market = market;
        this.categories = categories;
        this.oneMoment = new TransactionTemplate(transactions);
        oneMoment.setReadOnly(true);
        oneMoment.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
    }

    /**
     * How the given listings stand now. The revision is taken before they are read, so a higher one never
     * brings an older state.
     */
    public List<ListingChanged> read(Collection<Long> ids) {
        return read(market.nextRevision(), ids);
    }

    /** The whole market as it was at one moment, after its revision was taken. */
    public MarketSnapshot snapshot() {
        long revision = market.nextRevision();
        return oneMoment.execute(status -> {
            Map<Long, Long> parents = categories.findAll().stream().filter(category -> category.getParent() != null)
                    .collect(Collectors.toMap(Category::getId, category -> category.getParent().getId()));
            List<Long> ids = market.findAllIds();
            List<ListingChanged> listings = new ArrayList<>(ids.size());
            for (int from = 0; from < ids.size(); from += AT_ONCE) {
                read(revision, ids.subList(from, Math.min(from + AT_ONCE, ids.size()))).stream()
                        .filter(listing -> listing.state() != ListingState.GONE).forEach(listings::add);
            }
            return new MarketSnapshot(revision, parents, listings);
        });
    }

    private List<ListingChanged> read(long revision, Collection<Long> ids) {
        Map<Long, MarketRow> rows = market.findRows(ids).stream().collect(Collectors.toMap(MarketRow::id, row -> row));
        Map<Long, Set<Long>> wanted = byListing(market.findWantedCategories(ids));
        Map<Long, Set<Long>> favourites = byListing(market.findFavourites(ids));
        return ids.stream().map(id -> {
            MarketRow row = rows.get(id);
            if (row == null) {
                return new ListingChanged(revision, id, ListingState.GONE, null);
            }
            MarketWish wish = new MarketWish(wanted.getOrDefault(id, Set.of()), row.acceptRelated(), row.minCondition().name(),
                    row.maxPayMinor(), row.maxReceiveMinor(), row.maxDistanceKm(), favourites.getOrDefault(id, Set.of()));
            return new ListingChanged(revision, id,
                    row.status() == ListingStatus.PAUSED ? ListingState.PAUSED : ListingState.ON_MARKET,
                    new MarketListing(id, row.ownerId(), row.categoryId(), row.condition().name(), row.valueMinor(),
                            row.latitude().doubleValue(), row.longitude().doubleValue(), row.courier(), wish));
        }).toList();
    }

    private static Map<Long, Set<Long>> byListing(List<ListingLink> links) {
        return links.stream().collect(Collectors.groupingBy(ListingLink::listingId,
                Collectors.mapping(ListingLink::wantedId, Collectors.toSet())));
    }
}
