package rs.swapverse.matching.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.weight.CompatibilityIndex;
import rs.swapverse.graph.weight.CompatibilityRules;
import rs.swapverse.graph.weight.FreshChanges;
import rs.swapverse.graph.weight.FreshCycleSearch;
import rs.swapverse.graph.weight.Incoming;
import rs.swapverse.graph.weight.MarketState;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;
import rs.swapverse.messages.ListingChanged;
import rs.swapverse.messages.ListingState;
import rs.swapverse.messages.MarketSnapshot;
import rs.swapverse.messages.Match;
import rs.swapverse.messages.MatchLevel;
import rs.swapverse.messages.MatchQuery;
import rs.swapverse.messages.MatchResult;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.Neighbours;

/**
 * The market of the engine, kept the same as in the core service. One message at a time changes it,
 * and questions wait only while that lasts.
 */
@Component
public class Market {
    private static final int MAX_CIRCLE = 5;
    private static final int CIRCLES = 20;
    private static final long SEARCH_STEPS = 200_000;
    /** Nobody looks through more than this, and a popular listing could have very many. */
    private static final int MOST_MATCHES = 1000;

    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    // the newest message about each listing, also about those that are gone
    private final Map<Long, ListingChanged> newest = new HashMap<>();
    private long snapshotRevision;
    private MarketState state;

    public void load(MarketSnapshot snapshot) {
        List<ListingChanged> active = snapshot.listings().stream().filter(l -> l.state() == ListingState.ON_MARKET).toList();
        Map<Integer, Integer> parents = snapshot.parents().entrySet().stream()
                .collect(Collectors.toMap(e -> Math.toIntExact(e.getKey()), e -> Math.toIntExact(e.getValue())));
        MarketState loaded = MarketState.build(active.stream().map(l -> ListingMapper.offer(l.listing())).toList(),
                active.stream().collect(Collectors.toMap(l -> Math.toIntExact(l.listingId()), l -> ListingMapper.wish(l.listing().wish()))),
                parents, CompatibilityIndex.DEFAULT_LIMIT);
        lock.writeLock().lock();
        try {
            state = loaded;
            snapshotRevision = snapshot.revision();
            newest.clear();
            snapshot.listings().forEach(l -> {
                newest.put(l.listingId(), l);
                if (l.state() == ListingState.PAUSED) {
                    place(l);
                }
            });
            state.drainFresh();
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Returns false if the message says nothing new. */
    public boolean apply(ListingChanged change) {
        lock.writeLock().lock();
        try {
            ListingChanged before = newest.get(change.listingId());
            if (change.revision() <= (before == null ? snapshotRevision : before.revision())) {
                return false;
            }
            newest.put(change.listingId(), change);
            boolean known = before != null && before.state() != ListingState.GONE;
            if (known && before.state() == change.state() && Objects.equals(before.listing(), change.listing())) {
                return false;
            }
            int id = Math.toIntExact(change.listingId());
            if (known && Objects.equals(before.listing(), change.listing())) {
                if (change.state() == ListingState.PAUSED) {
                    state.pause(id);
                } else {
                    state.resume(id);
                }
            } else {
                if (known) {
                    state.remove(id);
                }
                if (change.state() != ListingState.GONE) {
                    place(change);
                }
            }
            state.drainFresh(); // nobody makes proposals yet, so what is fresh has no reader
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean isLoaded() {
        return read(market -> true, false);
    }

    /** Listings on the market now, without the paused ones. */
    public int size() {
        return read(MarketState::listingCount, 0);
    }

    public MatchResult matches(MatchQuery query) {
        Offer receiver = ListingMapper.offer(query.listing());
        Wish wish = ListingMapper.wish(query.listing().wish());
        return read(market -> {
            List<Incoming> found = market.offersFor(receiver, wish, MOST_MATCHES);
            Map<MatchLevel, Integer> levels = new EnumMap<>(MatchLevel.class);
            for (MatchLevel level : MatchLevel.values()) {
                levels.put(level, 0);
            }
            int byCourier = 0;
            for (Incoming i : found) {
                levels.merge(MatchRating.level(i.level()), 1, Integer::sum);
                if (CompatibilityRules.distanceKm(market.offer(i.from()), receiver) > wish.maxDistanceKm()) {
                    byCourier++;
                }
            }
            List<Match> best = found.stream().limit(query.size())
                    .map(i -> MatchRating.match(market.offer(i.from()), i.level(), receiver, wish)).toList();
            return new MatchResult(found.size(), levels, byCourier, best);
        });
    }

    public Neighbours neighbours(MarketListing listing) {
        Offer offer = ListingMapper.offer(listing);
        Wish wish = ListingMapper.wish(listing.wish());
        return read(market -> new Neighbours(
                market.offersFor(offer, wish, MOST_MATCHES).stream().map(i -> (long) i.from()).toList(),
                market.receiversOf(offer).stream().map(Integer::longValue).collect(Collectors.toSet())));
    }

    /** Circles that would close through a listing now, the best first. Nothing is reserved or proposed. */
    public List<List<Integer>> circles(int listingId) {
        return read(market -> {
            if (!market.contains(listingId)) {
                return List.of();
            }
            FreshCycleSearch search = new FreshCycleSearch(market, MAX_CIRCLE, CIRCLES, 1, SEARCH_STEPS);
            List<Cycle> cycles = new ArrayList<>(
                    search.find(new FreshChanges(Set.of(listingId), Map.of()), other -> true).cycles());
            cycles.sort(Comparator.comparingLong(Cycle::weight).reversed());
            return cycles.stream().map(Cycle::vertices).toList();
        });
    }

    private void place(ListingChanged change) {
        Offer offer = ListingMapper.offer(change.listing());
        state.add(offer, ListingMapper.wish(change.listing().wish()));
        if (change.state() == ListingState.PAUSED) {
            state.pause(offer.listingId());
        }
    }

    private <T> T read(Function<MarketState, T> question) {
        T answer = read(question, null);
        if (answer == null) {
            throw new MarketNotLoadedException();
        }
        return answer;
    }

    private <T> T read(Function<MarketState, T> question, T beforeLoading) {
        lock.readLock().lock();
        try {
            return state == null ? beforeLoading : question.apply(state);
        } finally {
            lock.readLock().unlock();
        }
    }
}
