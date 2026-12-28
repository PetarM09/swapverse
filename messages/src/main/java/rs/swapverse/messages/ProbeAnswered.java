package rs.swapverse.messages;

import java.util.UUID;

/** The answer of one service to {@link ProbeRequested}. */
public record ProbeAnswered(UUID probeId, String service) {}
