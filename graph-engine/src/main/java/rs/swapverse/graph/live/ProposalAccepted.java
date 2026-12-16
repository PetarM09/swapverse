package rs.swapverse.graph.live;

public record ProposalAccepted(long proposalId, int listingId) implements MarketEvent {}
