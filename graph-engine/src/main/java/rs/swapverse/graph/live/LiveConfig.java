package rs.swapverse.graph.live;

import java.time.Duration;

/**
 * How the live engine behaves: a search starts once {@code window} has passed since the first fresh
 * change (zero means at once), owners have {@code answerTime} to answer, and the packing of one
 * round may take up to {@code roundBudget}.
 */
public record LiveConfig(Duration window, Duration answerTime, Duration roundBudget) {
    public static final LiveConfig DEFAULT = new LiveConfig(Duration.ofSeconds(30), Duration.ofHours(24),
            Duration.ofSeconds(2));

    public LiveConfig {
        if (window.isNegative() || !answerTime.isPositive() || !roundBudget.isPositive()) {
            throw new IllegalArgumentException("window >= 0, answerTime > 0 and roundBudget > 0");
        }
    }
}
