package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.Objects;

/** Time limit for a solver. When it runs out, the solver returns the best solution it has. */
public record Budget(Duration timeLimit) {
    public Budget {
        Objects.requireNonNull(timeLimit);
        if (timeLimit.isNegative() || timeLimit.isZero()) {
            throw new IllegalArgumentException("Time limit must be positive");
        }
    }

    public static Budget unlimited() {
        return new Budget(Duration.ofDays(36_500));
    }

    public static Budget of(Duration timeLimit) {
        return new Budget(timeLimit);
    }

    /** Deadline in {@link System#nanoTime()} units, without overflow for long limits. */
    long deadlineFrom(long startNanos) {
        long limit = timeLimit.compareTo(Duration.ofDays(36_500)) >= 0 ? Long.MAX_VALUE / 2 : timeLimit.toNanos();
        return startNanos + limit;
    }
}
