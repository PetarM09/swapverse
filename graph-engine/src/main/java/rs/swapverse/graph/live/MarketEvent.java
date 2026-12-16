package rs.swapverse.graph.live;

/**
 * Something that happened on the market, handed to {@link LiveEngine} one at a time. A repeated
 * event changes nothing, so an event delivered twice (e.g. from an outbox) is harmless.
 */
public sealed interface MarketEvent
        permits ListingAdded, ListingWithdrawn, ListingPaused, ListingResumed, ProposalAccepted, ProposalDeclined, Tick {}
