package rs.swapverse.graph.live;

import java.time.Instant;
import rs.swapverse.graph.adaptive.Proposal;

/** A new proposal; its listings are locked until everyone answers or {@code expiresAt} passes. */
public record ProposalCreated(Proposal proposal, Instant expiresAt) implements Effect {}
