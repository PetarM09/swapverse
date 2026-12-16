package rs.swapverse.graph.live;

/** What {@link LiveEngine} decided, for the backend to store and announce. */
public sealed interface Effect
        permits ProposalCreated, ExchangeAgreed, ProposalCancelled, ProposalExpired, DeadlineMoved, AnswerRejected {}
