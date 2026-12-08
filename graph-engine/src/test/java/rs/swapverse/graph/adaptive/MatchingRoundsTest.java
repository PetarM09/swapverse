package rs.swapverse.graph.adaptive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.GreedySolver;
import rs.swapverse.graph.weight.Condition;
import rs.swapverse.graph.weight.MarketState;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;

class MatchingRoundsTest {
    private final MarketState market = new MarketState(Map.of(), 50);
    private final MatchingRounds rounds = new MatchingRounds(market, new GreedySolver(), 5, 100, 10, 1_000_000);

    private void add(int id, int category, int wanted) {
        market.add(new Offer(id, id, category, Condition.GOOD, 1_000, 44.8, 20.46),
                new Wish(Set.of(wanted), Condition.GOOD, 0, 30, Set.of()));
    }

    @Test
    @DisplayName("A declined proposal releases its listings and the next round proposes them again")
    void declinedProposalComesBack() {
        add(1, 10, 11);
        add(2, 11, 10);
        assertEquals(1, rounds.run(Budget.unlimited()).proposals().size());
        assertFalse(rounds.isFree(1));
        assertEquals(0, rounds.run(Budget.unlimited()).proposals().size());

        rounds.decline(2);

        assertTrue(rounds.isFree(1));
        assertEquals(1, rounds.run(Budget.unlimited()).proposals().size());
    }

    @Test
    @DisplayName("When everyone accepts, the exchange happens and its listings leave the market")
    void acceptedProposalTrades() {
        add(1, 10, 11);
        add(2, 11, 10);
        rounds.run(Budget.unlimited());

        assertFalse(rounds.accept(1));
        assertTrue(rounds.accept(2));

        assertFalse(market.contains(1));
        assertFalse(market.contains(2));
        assertTrue(rounds.openProposals().isEmpty());
    }
}
