package rs.swapverse.graph.adaptive;

import java.util.List;
import rs.swapverse.graph.solver.Solution;

/** What one round of {@link MatchingRounds} did. */
public record Round(List<Proposal> proposals, int freshListings, int freshEdges, int candidates,
        boolean searchComplete, Solution solution) {}
