package rs.swapverse.messages;

/** Why an offer has its {@link MatchLevel}. */
public enum MatchReason {
    FAVOURITE,
    /** The condition and the value are as wanted. */
    FITS,
    CONDITION_LOWER,
    VALUE_FAR,
    RELATED
}
