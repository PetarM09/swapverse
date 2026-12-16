package rs.swapverse.graph.live;

/** The proposal was dropped because of {@code listingId}; the other listings are free again. */
public record ProposalCancelled(long proposalId, int listingId, CancelReason reason) implements Effect {}
