package rs.swapverse.core.auth.domain;

/** The number of this attempt and, once there were too many, how long the address waits. */
public record CountedAttempt(int number, long secondsToWait) {
    public static final int LIMIT = 5;

    public boolean allowed() {
        return number <= LIMIT;
    }

    public int left() {
        return Math.max(0, LIMIT - number);
    }
}
