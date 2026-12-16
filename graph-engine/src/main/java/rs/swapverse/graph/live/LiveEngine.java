package rs.swapverse.graph.live;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import rs.swapverse.graph.adaptive.MatchingRounds;
import rs.swapverse.graph.adaptive.OpenProposal;
import rs.swapverse.graph.adaptive.Proposal;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.weight.MarketState;

/**
 * The live market driven by events. Each event is applied in turn and the engine returns what it
 * decided, so the backend can store it before anyone is told. A search starts once the window has
 * passed since the first fresh change, and a proposal that is not answered by its deadline expires.
 *
 * The engine is not thread-safe: one writer hands it all events, which keeps a proposal and a
 * withdrawal of one of its listings from crossing. It knows nothing about the database; time comes
 * from the given clock.
 */
public final class LiveEngine {
    private final MarketState market;
    private final MatchingRounds rounds;
    private final LiveConfig config;
    private final Clock clock;
    private final Map<Long, Instant> deadlines = new HashMap<>();
    private Instant freshSince;

    /** {@code rounds} must work on {@code market}. */
    public LiveEngine(MarketState market, MatchingRounds rounds, LiveConfig config, Clock clock) {
        this.market = market;
        this.rounds = rounds;
        this.config = config;
        this.clock = clock;
    }

    public List<Effect> handle(MarketEvent event) {
        Instant now = clock.instant();
        List<Effect> effects = new ArrayList<>();
        // expired first, so a late answer finds its proposal already closed
        expireDue(now, effects);
        switch (event) {
            case ListingAdded e -> {
                if (!market.contains(e.offer().listingId()) && !market.isPaused(e.offer().listingId())) {
                    market.add(e.offer(), e.wish());
                }
            }
            case ListingWithdrawn e -> {
                if (market.contains(e.listingId()) || market.isPaused(e.listingId())) {
                    cancelled(e.listingId(), CancelReason.WITHDRAWN, effects);
                    rounds.withdraw(e.listingId());
                }
            }
            case ListingPaused e -> {
                if (market.contains(e.listingId())) {
                    cancelled(e.listingId(), CancelReason.PAUSED, effects);
                    rounds.pause(e.listingId());
                }
            }
            case ListingResumed e -> {
                if (market.isPaused(e.listingId())) {
                    rounds.resume(e.listingId());
                }
            }
            case ProposalAccepted e -> {
                if (!isOpenWith(e.proposalId(), e.listingId())) {
                    effects.add(new AnswerRejected(e.proposalId(), e.listingId()));
                } else if (rounds.accept(e.listingId())) {
                    effects.add(new ExchangeAgreed(e.proposalId()));
                }
            }
            case ProposalDeclined e -> {
                if (!isOpenWith(e.proposalId(), e.listingId())) {
                    effects.add(new AnswerRejected(e.proposalId(), e.listingId()));
                } else {
                    effects.add(new ProposalCancelled(e.proposalId(), e.listingId(), CancelReason.DECLINED));
                    rounds.decline(e.listingId());
                }
            }
            case Tick t -> { }
        }
        deadlines.keySet().retainAll(rounds.openProposals().keySet());
        searchIfDue(now, effects);
        return List.copyOf(effects);
    }

    /**
     * Brings the engine back after a restart, right after the market is built from the snapshot. Open
     * proposals keep their ids and answers, and their deadlines move by {@code downtime}. Listings
     * that changed after the last round before the restart are searched again.
     */
    public List<Effect> restore(List<OpenProposal> open, Map<Long, Instant> expiresAt, Duration downtime,
                                Collection<Integer> changedSinceLastRound) {
        for (OpenProposal o : open) {
            if (!expiresAt.containsKey(o.proposal().id())) {
                throw new IllegalArgumentException("No deadline for proposal " + o.proposal().id());
            }
        }
        rounds.restore(open);
        List<Effect> effects = new ArrayList<>();
        for (OpenProposal o : open) {
            long id = o.proposal().id();
            Instant deadline = expiresAt.get(id).plus(downtime);
            deadlines.put(id, deadline);
            if (downtime.isPositive()) {
                effects.add(new DeadlineMoved(id, deadline));
            }
        }
        changedSinceLastRound.forEach(market::markFresh);
        return List.copyOf(effects);
    }

    public Map<Long, Instant> deadlines() {
        return Map.copyOf(deadlines);
    }

    private void expireDue(Instant now, List<Effect> effects) {
        List<Long> due = deadlines.entrySet().stream()
                .filter(d -> !d.getValue().isAfter(now))
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
        for (long id : due) {
            deadlines.remove(id);
            effects.add(new ProposalExpired(id, rounds.expire(id)));
        }
    }

    private void cancelled(int listingId, CancelReason reason, List<Effect> effects) {
        Optional<Proposal> p = rounds.openProposalOf(listingId);
        p.ifPresent(proposal -> effects.add(new ProposalCancelled(proposal.id(), listingId, reason)));
    }

    private boolean isOpenWith(long proposalId, int listingId) {
        Proposal p = rounds.openProposals().get(proposalId);
        return p != null && p.cycle().vertices().contains(listingId);
    }

    private void searchIfDue(Instant now, List<Effect> effects) {
        if (!market.hasFresh()) {
            freshSince = null; // what was fresh is gone again, e.g. withdrawn
            return;
        }
        if (freshSince == null) {
            freshSince = now;
        }
        if (now.isBefore(freshSince.plus(config.window()))) {
            return;
        }
        freshSince = null;
        Instant expiresAt = now.plus(config.answerTime());
        for (Proposal p : rounds.run(Budget.of(config.roundBudget())).proposals()) {
            deadlines.put(p.id(), expiresAt);
            effects.add(new ProposalCreated(p, expiresAt));
        }
        // a proposal marks the other listings of its owners fresh: they wait for the next window
        if (market.hasFresh()) {
            freshSince = now;
        }
    }
}
