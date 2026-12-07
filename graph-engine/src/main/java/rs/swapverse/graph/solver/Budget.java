package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.Objects;

/**
 * Computation budget given to a solver. When the time limit is reached, a solver returns the best
 * valid solution found so far with {@code optimalityProven = false}.
 */
public record Budget(Duration timeLimit) {
    public Budget {
        Objects.requireNonNull(timeLimit);
        if (timeLimit.isNegative() || timeLimit.isZero()) {
            throw new IllegalArgumentException("Time limit must be positive");
        }
    }

    /** No practical limit (about 100 years). For tests and small instances only. */
    public static Budget unlimited() {
        return new Budget(Duration.ofDays(36_500));
    }

    public static Budget of(Duration timeLimit) {
        return new Budget(timeLimit);
    }

    /** Absolute deadline in {@link System#nanoTime()} units, saturating instead of overflowing. */
    long deadlineFrom(long startNanos) {
        long limit = timeLimit.compareTo(Duration.ofDays(36_500)) >= 0 ? Long.MAX_VALUE / 2 : timeLimit.toNanos();
        return startNanos + limit;
    }
}
