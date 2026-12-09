package rs.swapverse.graph.weight;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompatibilityIndexTest {
    // Category 10 "bikes" and 11 "scooters" share parent 1; the receiver offers a guitar (20).
    private static final Map<Integer, Integer> PARENT = Map.of(10, 1, 11, 1, 20, 2);
    private static final Offer RECEIVER = new Offer(100, 1, 20, Condition.GOOD, 50_000, 44.80, 20.46);
    private static final Wish WANTS_BIKE = new Wish(Set.of(10), Condition.GOOD, 10_000, 30, Set.of());

    private static Offer bike(int id, int category, long value, double latitude, boolean courier) {
        return new Offer(id, id, category, Condition.GOOD, value, latitude, 20.46, courier);
    }

    @Test
    @DisplayName("Keeps the best offers: better fit first, then the closer value")
    void keepsBestOffers() {
        List<Offer> offers = List.of(RECEIVER,
                bike(1, 11, 50_000, 44.80, false),  // related category, not asked for
                bike(2, 10, 54_000, 44.80, false),  // level 3, 4 000 apart
                bike(3, 10, 49_000, 44.80, false),  // level 3, 1 000 apart
                bike(4, 10, 50_000, 43.30, false)); // level 3, but about 170 km away in person

        List<CompatibilityIndex.Incoming> best = new CompatibilityIndex(offers, PARENT).incoming(RECEIVER, WANTS_BIKE, 2);

        assertEquals(List.of(new CompatibilityIndex.Incoming(3, 3), new CompatibilityIndex.Incoming(2, 3)), best);
    }
}
