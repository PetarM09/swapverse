package rs.swapverse.graph.live;

/** The answer came for a proposal that is no longer open, or from a listing that is not in it. */
public record AnswerRejected(long proposalId, int listingId) implements Effect {}
