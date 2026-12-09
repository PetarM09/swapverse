package rs.swapverse.graph.weight;

/** Listing {@code from} would go to the owner of the receiving listing, with fit {@code level}. */
public record Incoming(int from, int level) {}
