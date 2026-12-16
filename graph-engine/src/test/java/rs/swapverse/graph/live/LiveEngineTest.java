package rs.swapverse.graph.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.adaptive.MatchingRounds;
import rs.swapverse.graph.adaptive.OpenProposal;
import rs.swapverse.graph.adaptive.Proposal;
import rs.swapverse.graph.solver.GreedySolver;
import rs.swapverse.graph.weight.Condition;
import rs.swapverse.graph.weight.MarketState;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;

class LiveEngineTest {
    private static final Instant START = Instant.parse("2026-12-16T10:00:00Z");
    private static final Duration DAY = Duration.ofHours(24);

    private final MutableClock clock = new MutableClock(START);
    private final MarketState market = new MarketState(Map.of(), 50);

    private LiveEngine engine(MarketState m, Duration window) {
        MatchingRounds rounds = new MatchingRounds(m, new GreedySolver(), 5, 100, 10, 1_000_000);
        return new LiveEngine(m, rounds, new LiveConfig(window, DAY, Duration.ofSeconds(1)), clock);
    }

    private static ListingAdded listing(int id, int category, int wanted) {
        return new ListingAdded(new Offer(id, id, category, Condition.GOOD, 1_000, 44.8, 20.46),
                new Wish(Set.of(wanted), Condition.GOOD, 0, 30, Set.of()));
    }

    private static Proposal created(List<Effect> effects) {
        assertEquals(1, effects.size(), effects.toString());
        return assertInstanceOf(ProposalCreated.class, effects.getFirst()).proposal();
    }

    @Test
    @DisplayName("A listing that closes a cycle is proposed only once the window has passed")
    void proposesAfterWindow() {
        LiveEngine engine = engine(market, Duration.ofSeconds(30));
        assertTrue(engine.handle(listing(1, 10, 11)).isEmpty());
        clock.advance(Duration.ofSeconds(10));
        assertTrue(engine.handle(listing(2, 11, 10)).isEmpty());
        clock.advance(Duration.ofSeconds(19));
        assertTrue(engine.handle(new Tick()).isEmpty());

        clock.advance(Duration.ofSeconds(1));
        List<Effect> effects = engine.handle(new Tick());

        Proposal p = created(effects);
        assertEquals(Set.of(1, 2), Set.copyOf(p.cycle().vertices()));
        assertEquals(START.plusSeconds(30).plus(DAY), ((ProposalCreated) effects.getFirst()).expiresAt());
    }

    @Test
    @DisplayName("At the deadline, those who did not answer are paused and the others are free again")
    void deadlinePausesSilentListings() {
        LiveEngine engine = engine(market, Duration.ZERO);
        engine.handle(listing(1, 10, 11));
        engine.handle(listing(2, 11, 12));
        Proposal p = created(engine.handle(listing(3, 12, 10)));
        engine.handle(new ProposalAccepted(p.id(), 1));

        clock.advance(DAY);
        List<Effect> effects = engine.handle(new Tick());

        ProposalExpired expired = assertInstanceOf(ProposalExpired.class, effects.getFirst());
        assertEquals(Set.of(2, 3), Set.copyOf(expired.pausedListings()));
        assertTrue(market.isPaused(2));
        assertTrue(market.isPaused(3));
        assertTrue(market.contains(1));
        assertTrue(engine.deadlines().isEmpty());
    }

    @Test
    @DisplayName("Withdrawing a listing cancels its proposal and the partner is proposed with someone else")
    void withdrawalCancelsProposal() {
        LiveEngine engine = engine(market, Duration.ZERO);
        engine.handle(listing(1, 10, 11));
        Proposal first = created(engine.handle(listing(2, 11, 10)));
        assertTrue(engine.handle(listing(3, 11, 10)).isEmpty());

        List<Effect> effects = engine.handle(new ListingWithdrawn(2));

        assertEquals(2, effects.size(), effects.toString());
        assertEquals(new ProposalCancelled(first.id(), 2, CancelReason.WITHDRAWN), effects.getFirst());
        Proposal second = assertInstanceOf(ProposalCreated.class, effects.getLast()).proposal();
        assertEquals(Set.of(1, 3), Set.copyOf(second.cycle().vertices()));
        assertFalse(market.contains(2));
    }

    @Test
    @DisplayName("After a restart, open proposals keep their ids and answers and deadlines move by the downtime")
    void restoreFromSnapshot() {
        LiveEngine before = engine(market, Duration.ZERO);
        before.handle(listing(1, 10, 11));
        Proposal p = created(before.handle(listing(2, 11, 10)));
        before.handle(new ProposalAccepted(p.id(), 1));
        Instant deadline = before.deadlines().get(p.id());

        clock.advance(Duration.ofHours(3));
        MarketState rebuilt = MarketState.build(List.of(listing(1, 10, 11).offer(), listing(2, 11, 10).offer()),
                Map.of(1, listing(1, 10, 11).wish(), 2, listing(2, 11, 10).wish()), Map.of(), 50);
        LiveEngine after = engine(rebuilt, Duration.ZERO);
        List<Effect> moved = after.restore(List.of(new OpenProposal(p, Set.of(1))), Map.of(p.id(), deadline),
                Duration.ofHours(2), List.of());

        assertEquals(List.of(new DeadlineMoved(p.id(), deadline.plus(Duration.ofHours(2)))), moved);
        assertEquals(List.of(new AnswerRejected(p.id() + 1, 2)), after.handle(new ProposalAccepted(p.id() + 1, 2)));
        assertEquals(List.of(new ExchangeAgreed(p.id())), after.handle(new ProposalAccepted(p.id(), 2)));
        assertFalse(rebuilt.contains(1));
    }

    @Test
    @DisplayName("An answer after the deadline is rejected and changes nothing")
    void lateAnswerIsRejected() {
        LiveEngine engine = engine(market, Duration.ZERO);
        engine.handle(listing(1, 10, 11));
        Proposal p = created(engine.handle(listing(2, 11, 10)));

        clock.advance(DAY.plusHours(1));
        List<Effect> effects = engine.handle(new ProposalAccepted(p.id(), 1));

        assertEquals(2, effects.size(), effects.toString());
        assertEquals(p.id(), assertInstanceOf(ProposalExpired.class, effects.getFirst()).proposalId());
        assertEquals(new AnswerRejected(p.id(), 1), effects.getLast());
        assertTrue(market.isPaused(1));
        assertTrue(market.isPaused(2));
    }
}
