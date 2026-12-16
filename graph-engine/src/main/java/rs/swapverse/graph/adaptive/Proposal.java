package rs.swapverse.graph.adaptive;

import rs.swapverse.graph.Cycle;

/** An exchange offered to the owners of its listings. */
public record Proposal(long id, Cycle cycle) {}
