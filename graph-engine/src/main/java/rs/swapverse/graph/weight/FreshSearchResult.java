package rs.swapverse.graph.weight;

import java.util.List;
import rs.swapverse.graph.Cycle;

/**
 * Cycles found by {@link FreshCycleSearch}, whether no fresh listing hit its node budget, and the
 * number of search nodes used.
 */
public record FreshSearchResult(List<Cycle> cycles, boolean complete, long nodes) {}
