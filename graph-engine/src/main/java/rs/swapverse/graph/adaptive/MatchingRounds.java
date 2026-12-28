package rs.swapverse.graph.adaptive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.GreedySolver;
import rs.swapverse.graph.solver.PackingSolver;
import rs.swapverse.graph.solver.Solution;
import rs.swapverse.graph.weight.FreshChanges;
import rs.swapverse.graph.weight.FreshCycleSearch;
import rs.swapverse.graph.weight.FreshSearchResult;
import rs.swapverse.graph.weight.MarketState;

/**
 * Rounds of the live market. Every few minutes the new cycles among free listings are found, the
 * best ones are chosen and each becomes a proposal whose listings are locked until everyone answers.
 * If everyone accepts, the exchange happens. If someone declines, it expires or a listing is
 * withdrawn, the other listings are released and become fresh for the next round. The other
 * listings of the owners in a proposal also become fresh, so a cycle left out now is found again.
 * When a proposal expires, those who did not answer are paused until they come back. Whoever
 * declines is not offered the same listing again.
 *
 * After a restart the market is built from a snapshot and the open proposals are put back with
 * {@link #restore}, keeping their ids and the answers already given.
 */
public final class MatchingRounds {
    private static final PackingSolver GREEDY = new GreedySolver();

    private final MarketState market;
    private final PackingSolver solver;
    private final FreshCycleSearch search;
    private final Map<Long, Proposal> open = new LinkedHashMap<>();
    private final Map<Integer, Long> proposalOfListing = new HashMap<>();
    private final Map<Long, Set<Integer>> acceptedBy = new HashMap<>();
    private final AtomicLong counter = new AtomicLong(1);
    private final LongSupplier ids;

    /** Proposal ids count from 1. */
    public MatchingRounds(MarketState market, PackingSolver solver, int k, int cyclesPerListing, int cyclesPerEdge,
                          long nodeBudget) {
        this(market, solver, k, cyclesPerListing, cyclesPerEdge, nodeBudget, null);
    }

    /** Proposal ids come from {@code ids}, e.g. a database sequence, so the engine and the database agree. */
    public MatchingRounds(MarketState market, PackingSolver solver, int k, int cyclesPerListing, int cyclesPerEdge,
                          long nodeBudget, LongSupplier ids) {
        this.market = market;
        this.solver = solver;
        this.search = new FreshCycleSearch(market, k, cyclesPerListing, cyclesPerEdge, nodeBudget);
        this.ids = ids != null ? ids : counter::getAndIncrement;
    }

    public Round run(Budget budget) {
        FreshChanges fresh = market.drainFresh();
        FreshSearchResult found = search.find(fresh, this::isFree);
        // the greedy packing is instant and guards against a solver that finds nothing within the budget
        Solution greedy = GREEDY.solve(found.cycles());
        Solution solved = solver.solve(found.cycles(), budget);
        Solution solution = solved.value() >= greedy.value() ? solved : greedy;
        List<Proposal> proposals = propose(solution.cycles());
        int freshEdges = fresh.edges().values().stream().mapToInt(Set::size).sum();
        return new Round(proposals, fresh.listings().size(), freshEdges, found.cycles().size(),
                found.complete(), solution);
    }

    /**
     * Turns cycles chosen elsewhere (e.g. by the {@link NightlyOptimizer}) into proposals and locks
     * their listings.
     */
    public List<Proposal> propose(List<Cycle> cycles) {
        Set<Integer> owners = new HashSet<>();
        for (Cycle c : cycles) {
            for (int v : c.vertices()) {
                if (!market.contains(v) || !isFree(v)) {
                    throw new IllegalArgumentException("Listing " + v + " is not free on the market");
                }
            }
            if (!Collections.disjoint(owners, c.owners())) {
                throw new IllegalArgumentException("Cycles share an owner");
            }
            owners.addAll(c.owners());
        }
        List<Proposal> proposals = new ArrayList<>();
        Set<Long> newIds = new HashSet<>();
        for (Cycle c : cycles) {
            long id = ids.getAsLong();
            if (open.containsKey(id) || !newIds.add(id)) {
                throw new IllegalStateException("Proposal id " + id + " is already taken");
            }
            proposals.add(new Proposal(id, c));
        }
        proposals.forEach(p -> lock(p, Set.of()));
        for (int owner : owners) {
            for (int listing : market.listingsOf(owner)) {
                if (isFree(listing)) {
                    market.markFresh(listing);
                }
            }
        }
        return List.copyOf(proposals);
    }

    /**
     * Puts back the proposals that were open when the service stopped, right after the market is built
     * from the same snapshot and before any round. Their listings are locked again and nothing becomes
     * fresh. Everything is checked first, so a bad snapshot changes nothing.
     */
    public void restore(List<OpenProposal> proposals) {
        if (!open.isEmpty()) {
            throw new IllegalStateException("Proposals can only be restored before any other");
        }
        Set<Long> seen = new HashSet<>();
        Set<Integer> locked = new HashSet<>();
        for (OpenProposal o : proposals) {
            Proposal p = o.proposal();
            List<Integer> listings = p.cycle().vertices();
            if (!seen.add(p.id())) {
                throw new IllegalArgumentException("Proposal " + p.id() + " is given twice");
            }
            for (int v : listings) {
                if (!market.contains(v)) {
                    throw new IllegalArgumentException("Listing " + v + " is not on the market");
                }
                if (!locked.add(v)) {
                    throw new IllegalArgumentException("Listing " + v + " is in two proposals");
                }
            }
            if (!listings.containsAll(o.accepted()) || o.accepted().size() == listings.size()) {
                throw new IllegalArgumentException("Proposal " + p.id() + " has answers that do not fit it");
            }
        }
        long last = 0;
        for (OpenProposal o : proposals) {
            lock(o.proposal(), o.accepted());
            last = Math.max(last, o.proposal().id());
        }
        // only matters when the ids are counted here
        counter.accumulateAndGet(last + 1, Math::max);
    }

    /** Returns true if this answer completed the exchange; its listings then leave the market. */
    public boolean accept(int listingId) {
        Proposal p = proposalOf(listingId);
        Set<Integer> accepted = acceptedBy.get(p.id());
        accepted.add(listingId);
        if (accepted.size() < p.cycle().vertices().size()) {
            return false;
        }
        close(p);
        p.cycle().vertices().forEach(market::remove);
        return true;
    }

    /**
     * The owner turned down what they would get for this listing: the proposal is dropped, its listings
     * are released, and that offer is not made to this listing again.
     */
    public void decline(int listingId) {
        Proposal p = proposalOf(listingId);
        release(p);
        market.decline(p.cycle().receivedFor(listingId), listingId);
    }

    /**
     * The deadline passed: the proposal is dropped, those who accepted are released and the listings
     * of those who did not answer are paused. Returns the paused listings.
     */
    public List<Integer> expire(long proposalId) {
        Proposal p = open.get(proposalId);
        if (p == null) {
            throw new IllegalArgumentException("Proposal " + proposalId + " is not open");
        }
        Set<Integer> accepted = acceptedBy.get(proposalId);
        close(p);
        List<Integer> silent = new ArrayList<>();
        for (int v : p.cycle().vertices()) {
            if (accepted.contains(v)) {
                market.markFresh(v);
            } else {
                market.pause(v);
                silent.add(v);
            }
        }
        return List.copyOf(silent);
    }

    /** Pauses a listing; if it is in a proposal, the proposal is dropped and the others are released. */
    public void pause(int listingId) {
        openProposalOf(listingId).ifPresent(this::release);
        market.pause(listingId);
    }

    public void resume(int listingId) {
        market.resume(listingId);
    }

    public void withdraw(int listingId) {
        openProposalOf(listingId).ifPresent(this::release);
        market.remove(listingId);
    }

    public boolean isFree(int listingId) {
        return !proposalOfListing.containsKey(listingId);
    }

    public Optional<Proposal> openProposalOf(int listingId) {
        Long id = proposalOfListing.get(listingId);
        return id == null ? Optional.empty() : Optional.of(open.get(id));
    }

    public Map<Long, Proposal> openProposals() {
        return Collections.unmodifiableMap(open);
    }

    private Proposal proposalOf(int listingId) {
        Long id = proposalOfListing.get(listingId);
        if (id == null) {
            throw new IllegalArgumentException("Listing " + listingId + " is not in an open proposal");
        }
        return open.get(id);
    }

    private void lock(Proposal p, Set<Integer> accepted) {
        open.put(p.id(), p);
        acceptedBy.put(p.id(), new HashSet<>(accepted));
        p.cycle().vertices().forEach(v -> proposalOfListing.put(v, p.id()));
    }

    private void release(Proposal p) {
        close(p);
        p.cycle().vertices().forEach(market::markFresh);
    }

    private void close(Proposal p) {
        open.remove(p.id());
        acceptedBy.remove(p.id());
        p.cycle().vertices().forEach(proposalOfListing::remove);
    }
}
