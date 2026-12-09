package rs.swapverse.graph.solver;

/** Upper bound used by {@link BranchAndBoundSolver} to prune the search. */
public enum Bound {
    /** Sum of the weights of all remaining cycles (the prototype bound; ignores conflicts). */
    REMAINING_WEIGHT,
    /** {@link OwnerShareBound} over the remaining cycles still compatible with the chosen ones. */
    OWNER_SHARE
}
