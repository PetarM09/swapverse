package rs.swapverse.graph.adaptive;

import java.util.Set;

/** A proposal that was open when the service stopped, with the listings whose owners already accepted. */
public record OpenProposal(Proposal proposal, Set<Integer> accepted) {
    public OpenProposal {
        accepted = Set.copyOf(accepted);
    }
}
