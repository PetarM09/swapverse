package rs.swapverse.graph.weight;

/** Condition of an item, from best to worst. */
public enum Condition {
    NEW, LIKE_NEW, GOOD, USED, DAMAGED;

    public int stepsBelow(Condition other) {
        return ordinal() - other.ordinal();
    }
}
