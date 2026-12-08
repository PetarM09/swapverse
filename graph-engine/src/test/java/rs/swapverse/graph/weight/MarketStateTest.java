package rs.swapverse.graph.weight;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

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
        MarketState.Fresh fresh = market.drainFresh();
        assertEquals(Set.of(), fresh.listings());
        assertEquals(Map.of(1, Set.of(3), 2, Set.of(3), 3, Set.of(1)), fresh.edges());
    }
}
