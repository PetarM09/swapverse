package rs.swapverse.graph;

/** Outgoing edge to listing {@code to} with weight {@code weight}. */
public record Edge(int to, long weight) {}
