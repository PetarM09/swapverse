package rs.swapverse.graph.adaptive;

/** Which edges a window of the {@link NightlyOptimizer} may use. */
@FunctionalInterface
interface EdgeFilter {
    boolean allows(int from, int to);
}
