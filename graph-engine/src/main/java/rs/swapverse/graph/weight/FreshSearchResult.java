package rs.swapverse.graph.weight;

import java.util.List;
import rs.swapverse.graph.Cycle;

/** Cycles found by {@link FreshCycleSearch}; {@code complete} is false if some start ran out of budget. */
public record FreshSearchResult(List<Cycle> cycles, boolean complete, long nodes) {}
