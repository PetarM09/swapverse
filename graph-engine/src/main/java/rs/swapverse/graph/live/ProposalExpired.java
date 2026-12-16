package rs.swapverse.graph.live;

import java.util.List;

/** The deadline passed: listings whose owners did not answer are paused, the rest are free again. */
public record ProposalExpired(long proposalId, List<Integer> pausedListings) implements Effect {
    public ProposalExpired {
        pausedListings = List.copyOf(pausedListings);
    }
}
