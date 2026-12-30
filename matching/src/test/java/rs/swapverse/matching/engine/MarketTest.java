package rs.swapverse.matching.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import rs.swapverse.messages.ListingChanged;
import rs.swapverse.messages.ListingState;
import rs.swapverse.messages.MarketListing;
import rs.swapverse.messages.MarketSnapshot;
import rs.swapverse.messages.MarketWish;
import rs.swapverse.messages.Match;
import rs.swapverse.messages.MatchLevel;
import rs.swapverse.messages.MatchQuery;
import rs.swapverse.messages.MatchReason;
import rs.swapverse.messages.MatchResult;
import rs.swapverse.messages.Neighbours;

class MarketTest {
    private static final long BICYCLES = 11;
    private static final long GUITARS = 21;
    private static final long ELECTRIC_GUITARS = 22;
    private static final long CAMERAS = 31;
    private static final Map<Long, Long> PARENTS = Map.of(BICYCLES, 1L, GUITARS, 2L, ELECTRIC_GUITARS, 2L, CAMERAS, 3L);

    private final Market market = new Market();

    @BeforeEach
    void emptyMarket() {
        market.load(new MarketSnapshot(100, PARENTS, List.of()));
    }

    @Test
    void circleClosesWhenTheLastListingArrives() {
        market.apply(on(101, listing(1, GUITARS, 20_000, CAMERAS)));
        market.apply(on(102, listing(2, CAMERAS, 20_000, BICYCLES)));
        assertThat(market.circles(1)).isEmpty();

        market.apply(on(103, listing(3, BICYCLES, 20_000, GUITARS)));

        // the guitar goes to the owner of the bicycle, the bicycle to the owner of the camera
        assertThat(market.circles(3)).containsExactly(List.of(1, 3, 2));
        assertThat(market.circles(99)).as("not on the market").isEmpty();
    }

    @Test
    void olderAndRepeatedMessagesChangeNothing() {
        ListingChanged newer = on(105, listing(1, GUITARS, 25_000, CAMERAS));
        assertThat(market.apply(newer)).isTrue();
        assertThat(market.apply(newer)).as("delivered twice").isFalse();
        assertThat(market.apply(on(104, listing(1, GUITARS, 20_000, CAMERAS)))).as("overtaken").isFalse();
        assertThat(market.apply(on(100, listing(2, GUITARS, 20_000, CAMERAS)))).as("already in the snapshot").isFalse();
        assertThat(market.apply(on(106, listing(1, GUITARS, 25_000, CAMERAS)))).as("the same as before").isFalse();
        assertThat(cashFor(listing(9, CAMERAS, 25_000, GUITARS))).containsExactly(0L);

        assertThat(market.apply(new ListingChanged(107, 1, ListingState.GONE, null))).isTrue();
        assertThat(market.apply(newer)).as("it does not come back").isFalse();
        assertThat(market.size()).isZero();
    }

    @Test
    void changedListingReplacesTheOldOne() {
        market.apply(on(101, listing(1, GUITARS, 20_000, CAMERAS)));
        market.apply(on(102, listing(1, GUITARS, 26_000, CAMERAS)));

        assertThat(market.size()).isEqualTo(1);
        assertThat(cashFor(listing(9, CAMERAS, 25_000, GUITARS))).containsExactly(100_000L);
    }

    @Test
    void pausedListingIsNotOfferedUntilItReturns() {
        MarketListing guitar = listing(1, GUITARS, 20_000, CAMERAS);
        MarketListing camera = listing(2, CAMERAS, 20_000, GUITARS);
        market.load(new MarketSnapshot(200, PARENTS, List.of(on(200, camera), new ListingChanged(200, 1, ListingState.PAUSED, guitar))));
        assertThat(market.size()).isEqualTo(1);
        assertThat(market.matches(new MatchQuery(camera, 5)).total()).isZero();

        market.apply(on(201, guitar));
        assertThat(market.matches(new MatchQuery(camera, 5)).total()).isEqualTo(1);
        assertThat(market.circles(1)).containsExactly(List.of(1, 2));

        market.apply(new ListingChanged(202, 1, ListingState.PAUSED, listing(1, GUITARS, 21_000, CAMERAS)));
        assertThat(market.size()).as("changed while it was paused").isEqualTo(1);
        market.apply(on(203, listing(1, GUITARS, 21_000, CAMERAS)));
        assertThat(cashFor(camera)).containsExactly(100_000L);
    }

    @Test
    void matchesAreCountedAndExplained() {
        market.apply(on(101, listing(1, GUITARS, 20_000, CAMERAS)));
        market.apply(on(102, listing(2, GUITARS, 28_000, CAMERAS)));
        market.apply(on(103, with(listing(3, GUITARS, 28_000, CAMERAS), "USED", 45.25)));
        market.apply(on(104, with(listing(4, ELECTRIC_GUITARS, 20_000, CAMERAS), "NEW", 45.25)));
        market.apply(on(105, with(listing(5, CAMERAS, 24_000, GUITARS), "DAMAGED", 45.25)));
        market.apply(on(106, with(listing(6, GUITARS, 20_000, CAMERAS), "GOOD", 46.0)));
        MarketListing mine = listing(9, BICYCLES, 20_000, GUITARS);
        MarketWish wish = new MarketWish(Set.of(GUITARS), true, "GOOD", 1_000_000L, null, 10, Set.of(5L));

        MatchResult found = market.matches(new MatchQuery(wanting(mine, wish), 20));

        assertThat(found.best()).extracting(Match::listingId).containsExactly(5L, 1L, 6L, 2L, 4L, 3L);
        assertThat(found.best()).extracting(Match::reasons).containsExactly(List.of(MatchReason.FAVOURITE), List.of(MatchReason.FITS),
                List.of(MatchReason.FITS), List.of(MatchReason.VALUE_FAR), List.of(MatchReason.RELATED),
                List.of(MatchReason.CONDITION_LOWER, MatchReason.VALUE_FAR));
        assertThat(found.levels()).isEqualTo(Map.of(MatchLevel.EXCELLENT, 3, MatchLevel.GOOD, 1, MatchLevel.WEAK, 2));
        assertThat(found.byCourier()).as("number 6 is 80 km away").isEqualTo(1);
        assertThat(market.matches(new MatchQuery(wanting(mine, wish), 2))).satisfies(two -> {
            assertThat(two.total()).isEqualTo(6);
            assertThat(two.best()).hasSize(2);
        });
    }

    @Test
    void sameSnapshotGivesTheSameAnswersInAnyOrder() {
        List<ListingChanged> listings = new ArrayList<>();
        long[] categories = {BICYCLES, GUITARS, CAMERAS};
        for (int id = 1; id <= 60; id++) {
            listings.add(on(100, listing(id, categories[id % 3], 20_000 + id * 37 % 900, categories[(id + 1 + id % 2) % 3])));
        }
        List<List<Integer>> circles = new ArrayList<>();
        market.load(new MarketSnapshot(100, PARENTS, listings));
        for (int id = 1; id <= 60; id++) {
            circles.addAll(market.circles(id));
        }
        assertThat(circles).isNotEmpty();

        Collections.shuffle(listings, new Random(7));
        Market other = new Market();
        other.load(new MarketSnapshot(100, PARENTS, listings));
        List<List<Integer>> again = new ArrayList<>();
        for (int id = 1; id <= 60; id++) {
            again.addAll(other.circles(id));
        }
        assertThat(again).isEqualTo(circles);
    }

    @Test
    void neighboursGoBothWays() {
        market.apply(on(101, listing(1, GUITARS, 20_000, BICYCLES)));
        market.apply(on(102, listing(2, GUITARS, 20_000, CAMERAS)));
        market.apply(on(103, listing(3, CAMERAS, 20_000, BICYCLES)));

        Neighbours around = market.neighbours(listing(9, BICYCLES, 20_000, GUITARS));

        assertThat(around.offers()).containsExactly(1L, 2L);
        assertThat(around.receivers()).containsExactlyInAnyOrder(1L, 3L);
    }

    @Test
    void nothingIsAnsweredBeforeTheMarketIsLoaded() {
        Market starting = new Market();

        assertThat(starting.isLoaded()).isFalse();
        assertThatThrownBy(() -> starting.circles(1)).isInstanceOf(MarketNotLoadedException.class);
    }

    private List<Long> cashFor(MarketListing listing) {
        return market.matches(new MatchQuery(listing, 5)).best().stream().map(Match::netCashMinor).toList();
    }

    private static ListingChanged on(long revision, MarketListing listing) {
        return new ListingChanged(revision, listing.listingId(), ListingState.ON_MARKET, listing);
    }

    /** Every listing has its own owner. The value is in dinars. */
    private static MarketListing listing(long id, long category, long value, long wanted) {
        return new MarketListing(id, 1000 + id, category, "GOOD", value * 100, 45.25, 19.84, true,
                new MarketWish(Set.of(wanted), false, "GOOD", 1_000_000L, 1_000_000L, 10, Set.of()));
    }

    private static MarketListing with(MarketListing l, String condition, double latitude) {
        return new MarketListing(l.listingId(), l.ownerId(), l.categoryId(), condition, l.valueMinor(), latitude, l.longitude(),
                l.courier(), l.wish());
    }

    private static MarketListing wanting(MarketListing l, MarketWish wish) {
        return new MarketListing(l.listingId(), l.ownerId(), l.categoryId(), l.condition(), l.valueMinor(), l.latitude(),
                l.longitude(), l.courier(), wish);
    }
}
