package rs.swapverse.graph.live;

import java.time.Instant;

/** After a restart the deadline was extended by the time the service was down. */
public record DeadlineMoved(long proposalId, Instant expiresAt) implements Effect {}
