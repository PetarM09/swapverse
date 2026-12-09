package rs.swapverse.graph.pricing;

import java.util.List;
import rs.swapverse.graph.Cycle;

/** Cycles found by {@link PricingSearch}, best first; {@code complete} is false if time ran out. */
public record PricingResult(List<Cycle> cycles, boolean complete, long nodes) {}
