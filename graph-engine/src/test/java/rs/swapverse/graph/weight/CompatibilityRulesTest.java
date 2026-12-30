package rs.swapverse.graph.weight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CompatibilityRulesTest {
    // Category 10 "bikes" and 11 "scooters" share parent 1 "sport"; 20 "guitars" has parent 2.
    private static final Map<Integer, Integer> PARENT = Map.of(10, 1, 11, 1, 20, 2);
    private static final Offer RECEIVER = new Offer(100, 1, 20, Condition.GOOD, 50_000, 44.8, 20.4);
    private static final Wish WANTS_BIKE = new Wish(Set.of(10), Condition.GOOD, 10_000, 50, Set.of());

    private static Offer offer(int category, Condition condition, long value) {
        return new Offer(200, 2, category, condition, value, 44.8, 20.5);
    }

    private static Optional<Integer> level(Offer a) {
        return CompatibilityRules.level(a, RECEIVER, WANTS_BIKE, PARENT);
    }

    @Test
    @DisplayName("Exact category, good enough condition and equal value is level 3")
    void perfectFit() {
        assertEquals(Optional.of(3), level(offer(10, Condition.LIKE_NEW, 52_000)));
    }

    @Test
    @DisplayName("Missing the wanted condition or an equal value is level 2, missing both is level 1")
    void partialFit() {
        assertEquals(Optional.of(2), level(offer(10, Condition.USED, 50_000)));
        assertEquals(Optional.of(1), level(offer(10, Condition.USED, 60_000)));
    }

    @DisplayName("A related category is no match unless the receiver accepts related ones, and then only level 1")
    @Test
    void relatedCategoryOnlyWhenAccepted() {
        Offer scooter = offer(11, Condition.NEW, 50_000);
        Wish alsoRelated = new Wish(Set.of(10), Condition.GOOD, 10_000, 50, Set.of(), true);

        assertTrue(level(scooter).isEmpty());
        assertEquals(Optional.of(1), CompatibilityRules.level(scooter, RECEIVER, alsoRelated, PARENT));
    }

    @Test
    @DisplayName("Unrelated category, condition two steps worse or too much cash removes the edge")
    void filter() {
        assertTrue(level(offer(20, Condition.GOOD, 50_000)).isEmpty());
        assertTrue(level(offer(10, Condition.DAMAGED, 50_000)).isEmpty());
        assertTrue(level(offer(10, Condition.GOOD, 70_000)).isEmpty());
    }

    @Test
    @DisplayName("A damaged item is offered only to an owner who asked for damaged ones")
    void damagedOnlyWhenAsked() {
        Offer damaged = offer(10, Condition.DAMAGED, 50_000);
        Wish used = new Wish(Set.of(10), Condition.USED, 10_000, 50, Set.of());
        Wish anyCondition = new Wish(Set.of(10), Condition.DAMAGED, 10_000, 50, Set.of());

        assertTrue(CompatibilityRules.level(damaged, RECEIVER, used, PARENT).isEmpty());
        assertEquals(Optional.of(3), CompatibilityRules.level(damaged, RECEIVER, anyCondition, PARENT));
    }

    @Test
    @DisplayName("The owner never receives more cash than allowed, and by default there is no limit")
    void receivedCashIsLimited() {
        Wish atMost4000 = new Wish(Set.of(10), Condition.GOOD, 10_000, 4_000, 50, Set.of(), false, Set.of());

        assertEquals(Optional.of(3), CompatibilityRules.level(offer(10, Condition.GOOD, 46_000), RECEIVER, atMost4000, PARENT));
        assertTrue(CompatibilityRules.level(offer(10, Condition.GOOD, 45_999), RECEIVER, atMost4000, PARENT).isEmpty());
        assertEquals(Optional.of(2), level(offer(10, Condition.GOOD, 1_000)));
    }

    @Test
    @DisplayName("A favourite is a perfect fit in any category and condition, but cash and distance limits still hold")
    void favouriteIgnoresCategoryAndCondition() {
        Wish wish = new Wish(Set.of(10), Condition.NEW, 10_000, 4_000, 50, Set.of(200), false, Set.of());
        Offer far = new Offer(200, 2, 20, Condition.DAMAGED, 50_000, 43.3, 21.9);

        assertEquals(Optional.of(3), CompatibilityRules.level(offer(20, Condition.DAMAGED, 60_000), RECEIVER, wish, PARENT));
        assertTrue(CompatibilityRules.level(offer(20, Condition.DAMAGED, 60_001), RECEIVER, wish, PARENT).isEmpty());
        assertTrue(CompatibilityRules.level(offer(20, Condition.DAMAGED, 45_999), RECEIVER, wish, PARENT).isEmpty());
        assertTrue(CompatibilityRules.level(far, RECEIVER, wish, PARENT).isEmpty());
        assertTrue(CompatibilityRules.level(offer(20, Condition.DAMAGED, 50_000), RECEIVER, wish.withDeclined(200), PARENT).isEmpty());
    }

    @Test
    @DisplayName("Distance limits exchanges in person, but not when both sides use a courier")
    void courierIgnoresDistance() {
        Offer far = new Offer(200, 2, 10, Condition.GOOD, 50_000, 43.3, 21.9, false); // about 200 km away
        Offer farByCourier = new Offer(200, 2, 10, Condition.GOOD, 50_000, 43.3, 21.9, true);
        Offer receiverByCourier = new Offer(100, 1, 20, Condition.GOOD, 50_000, 44.8, 20.4, true);

        assertTrue(level(far).isEmpty());
        assertTrue(level(farByCourier).isEmpty());
        assertEquals(Optional.of(3), CompatibilityRules.level(farByCourier, receiverByCourier, WANTS_BIKE, PARENT));
    }

    @Test
    @DisplayName("One more trader always outweighs a better fit for fewer traders")
    void moreTradersWin() {
        int n = 6;
        long fourPoorFits = 4 * CompatibilityRules.weight(1, n);
        long threePerfectFits = 3 * CompatibilityRules.weight(3, n);

        assertTrue(fourPoorFits > threePerfectFits);
    }
}
