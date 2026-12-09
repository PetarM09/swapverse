package rs.swapverse.graph.pricing;

import java.util.List;
import rs.swapverse.graph.Cycle;

/** Cycles found by {@link PricingSearch}, best first, and whether the search finished within its time limit. */
public record PricingResult(List<Cycle> cycles, boolean complete, long nodes) {}
