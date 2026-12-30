package rs.swapverse.graph.weight;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MarketStateTest {
    private static final Wish WANTS_BIKE = new Wish(Set.of(10), Condition.GOOD, 10_000, 30, Set.of());

    private static Offer bike(int id, long value) {
        return new Offer(id, id, 10, Condition.GOOD, value, 44.8, 20.46);
    }

    @Test
    @DisplayName("A better new offer pushes out the worst kept one; removing it brings that one back as a fresh edge")
    void keepsBestOffersAsListingsComeAndGo() {
        MarketState market = new MarketState(Map.of(10, 1), 2);
        market.add(bike(1, 50_000), WANTS_BIKE);
        market.add(bike(2, 54_000), WANTS_BIKE);
        market.add(bike(3, 58_000), WANTS_BIKE);
        assertArrayEquals(new int[] {2, 3}, market.incoming(1));

        market.add(bike(4, 50_500), WANTS_BIKE);
        assertArrayEquals(new int[] {4, 2}, market.incoming(1));

        market.drainFresh();
        market.remove(4);
        assertArrayEquals(new int[] {2, 3}, market.incoming(1));
        FreshChanges fresh = market.drainFresh();
        assertEquals(Set.of(), fresh.listings());
        assertEquals(Map.of(1, Set.of(3), 2, Set.of(3), 3, Set.of(1)), fresh.edges());
    }

    @Test
    @DisplayName("Questions about an offer that is not on the market see everything that fits, not only the best kept ones")
    void answersWithoutChangingTheMarket() {
        MarketState market = new MarketState(Map.of(10, 1), 2);
        for (int id = 1; id <= 4; id++) {
            market.add(bike(id, 50_000 + 1_000 * id), WANTS_BIKE);
        }
        market.drainFresh();
        Offer asking = bike(9, 50_000);

        assertEquals(List.of(1, 2, 3), market.offersFor(asking, WANTS_BIKE, 3).stream().map(Incoming::from).toList());
        assertEquals(Set.of(1, 2, 3, 4), market.receiversOf(asking));
        assertEquals(Set.of(), market.receiversOf(bike(9, 90_000)), "too much to pay for everybody");
        assertEquals(Set.of(2, 3, 4), market.receiversOf(bike(1, 50_000)), "never its own owner");
        assertFalse(market.contains(9));
        assertTrue(market.drainFresh().listings().isEmpty());
    }

    @Test
    @DisplayName("A paused listing has no edges, and after resuming the edges are as if it had never left")
    void pauseAndResume() {
        List<Offer> all = List.of(bike(1, 50_000), bike(2, 50_500), bike(3, 54_000), bike(4, 58_000), bike(5, 51_000));
        MarketState market = new MarketState(Map.of(10, 1), 2);
        all.forEach(o -> market.add(o, WANTS_BIKE));
        market.drainFresh();

        market.pause(2);
        assertFalse(market.contains(2));
        assertTrue(market.isPaused(2));
        assertTrue(market.listingsOf(2).isEmpty());
        assertSameEdges(rebuilt(all.stream().filter(o -> o.listingId() != 2).toList()), market);

        market.resume(2);
        assertFalse(market.isPaused(2));
        assertTrue(market.drainFresh().listings().contains(2));
        assertSameEdges(rebuilt(all), market);
    }

    @Test
    @DisplayName("A declined offer gives way to the next best one until it is added to the market anew")
    void declinedOfferStaysAwayUntilChanged() {
        MarketState market = new MarketState(Map.of(10, 1), 2);
        List.of(bike(1, 50_000), bike(2, 50_500), bike(3, 54_000), bike(4, 58_000))
                .forEach(o -> market.add(o, WANTS_BIKE));
        assertArrayEquals(new int[] {2, 3}, market.incoming(1));

        market.drainFresh();
        market.decline(2, 1);
        assertArrayEquals(new int[] {3, 4}, market.incoming(1));
        assertEquals(Map.of(1, Set.of(4)), market.drainFresh().edges());
        assertTrue(market.outgoing(2).contains(3));

        market.pause(2);
        market.resume(2);
        assertArrayEquals(new int[] {3, 4}, market.incoming(1));

        market.remove(2);
        market.add(bike(2, 50_200), WANTS_BIKE);
        assertArrayEquals(new int[] {2, 3}, market.incoming(1));
    }

    @Test
    @DisplayName("A favourite outside the wanted categories is offered first, also when it comes to the market later")
    void favouriteAddedLater() {
        Offer guitar = new Offer(9, 9, 20, Condition.DAMAGED, 52_000, 44.8, 20.46);
        MarketState market = new MarketState(Map.of(10, 1, 20, 2), 2);
        market.add(bike(1, 50_000), new Wish(Set.of(10), Condition.GOOD, 10_000, 30, Set.of(9)));
        market.add(bike(2, 50_500), WANTS_BIKE);
        assertArrayEquals(new int[] {2}, market.incoming(1));

        market.add(guitar, WANTS_BIKE);
        assertArrayEquals(new int[] {9, 2}, market.incoming(1));
        assertEquals(3, market.level(9, 1));
        assertEquals(Set.of(1), market.outgoing(9));

        market.pause(9);
        assertArrayEquals(new int[] {2}, market.incoming(1));
        market.resume(9);
        assertArrayEquals(new int[] {9, 2}, market.incoming(1));

        market.remove(1);
        market.pause(9);
        market.resume(9);
        assertEquals(Set.of(), market.outgoing(9));
    }

    private static MarketState rebuilt(List<Offer> offers) {
        Map<Integer, Wish> wishes = new HashMap<>();
        offers.forEach(o -> wishes.put(o.listingId(), WANTS_BIKE));
        return MarketState.build(offers, wishes, Map.of(10, 1), 2);
    }

    private static void assertSameEdges(MarketState expected, MarketState actual) {
        assertEquals(expected.listings(), actual.listings());
        for (int b : expected.listings()) {
            assertArrayEquals(expected.incoming(b), actual.incoming(b), "offers kept by " + b);
            assertEquals(expected.outgoing(b), actual.outgoing(b), "receivers of " + b);
        }
    }
}
