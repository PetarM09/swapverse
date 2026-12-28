package rs.swapverse.messages;

import java.util.UUID;

/** Asks every service to answer, to check that they are all connected. */
public record ProbeRequested(UUID probeId) {}
