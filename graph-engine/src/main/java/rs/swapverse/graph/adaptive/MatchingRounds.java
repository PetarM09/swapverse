package rs.swapverse.graph.adaptive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
 * When a proposal expires, those who did not answer are paused until they come back.
 */
public final class MatchingRounds {
    private static final PackingSolver GREEDY = new GreedySolver();

    private final MarketState market;
    private final PackingSolver solver;
    private final FreshCycleSearch search;
    private final Map<Integer, Proposal> open = new LinkedHashMap<>();
    private final Map<Integer, Integer> proposalOfListing = new HashMap<>();
    private final Map<Integer, Set<Integer>> acceptedBy = new HashMap<>();
    private int nextId = 1;

    public MatchingRounds(MarketState market, PackingSolver solver, int k, int cyclesPerListing, int cyclesPerEdge,
                          long nodeBudget) {
        this.market = market;
        this.solver = solver;
        this.search = new FreshCycleSearch(market, k, cyclesPerListing, cyclesPerEdge, nodeBudget);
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
        for (Cycle c : cycles) {
            Proposal p = new Proposal(nextId++, c);
            open.put(p.id(), p);
            acceptedBy.put(p.id(), new HashSet<>());
            c.vertices().forEach(v -> proposalOfListing.put(v, p.id()));
            proposals.add(p);
        }
        for (int owner : owners) {
            for (int listing : market.listingsOf(owner)) {
                if (isFree(listing)) {
                    market.markFresh(listing);
                }
            }
        }
        return List.copyOf(proposals);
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

    /** Declined or expired: the proposal is dropped and its listings are released. */
    public void decline(int listingId) {
        Proposal p = proposalOf(listingId);
        close(p);
        p.cycle().vertices().forEach(market::markFresh);
    }

    /**
     * The deadline passed: the proposal is dropped, those who accepted are released and the listings
     * of those who did not answer are paused. Returns the paused listings.
     */
    public List<Integer> expire(int proposalId) {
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

    /** Pauses a listing; if it is in a proposal, the proposal is dropped as if declined. */
    public void pause(int listingId) {
        if (proposalOfListing.containsKey(listingId)) {
            decline(listingId);
        }
        market.pause(listingId);
    }

    public void resume(int listingId) {
        market.resume(listingId);
    }

    public void withdraw(int listingId) {
        if (proposalOfListing.containsKey(listingId)) {
            decline(listingId);
        }
        market.remove(listingId);
    }

    public boolean isFree(int listingId) {
        return !proposalOfListing.containsKey(listingId);
    }

    public Map<Integer, Proposal> openProposals() {
        return Collections.unmodifiableMap(open);
    }

    private Proposal proposalOf(int listingId) {
        Integer id = proposalOfListing.get(listingId);
        if (id == null) {
            throw new IllegalArgumentException("Listing " + listingId + " is not in an open proposal");
        }
        return open.get(id);
    }

    private void close(Proposal p) {
        open.remove(p.id());
        acceptedBy.remove(p.id());
        p.cycle().vertices().forEach(proposalOfListing::remove);
    }
}
