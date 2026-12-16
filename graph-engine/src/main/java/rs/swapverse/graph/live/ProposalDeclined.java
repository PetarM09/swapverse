package rs.swapverse.graph.live;

public record ProposalDeclined(long proposalId, int listingId) implements MarketEvent {}
