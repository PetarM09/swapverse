package rs.swapverse.graph.adaptive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.GreedySolver;
import rs.swapverse.graph.weight.Condition;
import rs.swapverse.graph.weight.MarketState;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;

class MatchingRoundsTest {
    private final MarketState market = new MarketState(Map.of(), 50);
    private final MatchingRounds rounds = new MatchingRounds(market, new GreedySolver(), 5, 100, 10, 1_000_000);

    private static Offer offer(int id, int category) {
        return new Offer(id, id, category, Condition.GOOD, 1_000, 44.8, 20.46);
    }

    private static Wish wants(int category) {
        return new Wish(Set.of(category), Condition.GOOD, 0, 30, Set.of());
    }

    private void add(int id, int category, int wanted) {
        market.add(offer(id, category), wants(wanted));
    }

    @Test
    @DisplayName("A declined offer is not proposed again, but both sides are proposed with others")
    void declinedOfferIsNotRepeated() {
        add(1, 10, 11);
        add(2, 11, 10);
        assertEquals(1, rounds.run(Budget.unlimited()).proposals().size());
        assertFalse(rounds.isFree(1));

        rounds.decline(2);

        assertTrue(rounds.isFree(1));
        assertEquals(0, rounds.run(Budget.unlimited()).proposals().size());

        add(3, 10, 11);
        assertEquals(Set.of(2, 3), listingsOfNextProposal());
        add(4, 11, 10);
        assertEquals(Set.of(1, 4), listingsOfNextProposal());
    }

    private Set<Integer> listingsOfNextProposal() {
        List<Proposal> next = rounds.run(Budget.unlimited()).proposals();
        assertEquals(1, next.size());
        return Set.copyOf(next.getFirst().cycle().vertices());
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

    @Test
    @DisplayName("When a proposal expires, those who did not answer are paused and come back after resuming")
    void expiredProposalPausesSilentListings() {
        add(1, 10, 11);
        add(2, 11, 12);
        add(3, 12, 10);
        Proposal p = rounds.run(Budget.unlimited()).proposals().getFirst();
        rounds.accept(1);

        assertEquals(Set.of(2, 3), Set.copyOf(rounds.expire(p.id())));

        assertTrue(rounds.isFree(1));
        assertTrue(market.isPaused(2));
        assertTrue(market.isPaused(3));
        assertTrue(rounds.openProposals().isEmpty());
        assertEquals(0, rounds.run(Budget.unlimited()).proposals().size());

        rounds.resume(2);
        rounds.resume(3);
        assertEquals(1, rounds.run(Budget.unlimited()).proposals().size());
    }

    @Test
    @DisplayName("Pausing a listing in a proposal drops the proposal and releases the others")
    void pausingDropsProposal() {
        add(1, 10, 11);
        add(2, 11, 10);
        rounds.run(Budget.unlimited());

        rounds.pause(2);

        assertTrue(rounds.openProposals().isEmpty());
        assertTrue(rounds.isFree(1));
        assertFalse(market.contains(2));
    }

    @Test
    @DisplayName("After a restart, restored proposals keep their ids and answers and new ids continue after them")
    void restoredProposalsKeepIdsAndAnswers() {
        add(1, 10, 11);
        add(2, 11, 10);
        Cycle cycle = rounds.run(Budget.unlimited()).proposals().getFirst().cycle();

        MarketState rebuilt = MarketState.build(List.of(offer(1, 10), offer(2, 11), offer(3, 12), offer(4, 13)),
                Map.of(1, wants(11), 2, wants(10), 3, wants(13), 4, wants(12)), Map.of(), 50);
        MatchingRounds restarted = new MatchingRounds(rebuilt, new GreedySolver(), 5, 100, 10, 1_000_000);
        restarted.restore(List.of(new OpenProposal(new Proposal(41, cycle), Set.of(1))));
        rebuilt.markFresh(3); // arrived after the last round before the restart

        List<Proposal> next = restarted.run(Budget.unlimited()).proposals();
        assertEquals(1, next.size());
        assertEquals(42, next.getFirst().id());
        assertEquals(Set.of(3, 4), Set.copyOf(next.getFirst().cycle().vertices()));
        assertFalse(restarted.isFree(1));
        assertTrue(restarted.accept(2));
        assertFalse(rebuilt.contains(1));
    }
}
