package rs.swapverse.graph.solver;

/** Upper bound used by {@link BranchAndBoundSolver} to cut the search. */
public enum Bound {
    /** Sum of the weights of the remaining cycles. Simple, but ignores conflicts. */
    REMAINING_WEIGHT,
    /** {@link OwnerShareBound} over the remaining cycles that still fit. Much stronger. */
    OWNER_SHARE
}
