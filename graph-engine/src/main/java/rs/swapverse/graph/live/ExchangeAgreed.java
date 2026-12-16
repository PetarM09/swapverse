package rs.swapverse.graph.live;

/** Everyone accepted; the listings of the proposal have left the market. */
public record ExchangeAgreed(long proposalId) implements Effect {}
