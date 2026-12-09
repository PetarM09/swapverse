package rs.swapverse.graph.adaptive;

import java.time.Duration;

/** What the last update of the {@link IncrementalEngine} cost. */
public record EngineStats(int components, int resolved, Duration elapsed) {}
