package rs.swapverse.graph.weight;

/** Item condition, from best to worst; one step is the difference of neighbouring values. */
public enum Condition {
    NEW, LIKE_NEW, GOOD, USED, DAMAGED;

    /** Number of steps this condition is worse than {@code other} (negative if better). */
    public int stepsBelow(Condition other) {
        return ordinal() - other.ordinal();
    }
}
