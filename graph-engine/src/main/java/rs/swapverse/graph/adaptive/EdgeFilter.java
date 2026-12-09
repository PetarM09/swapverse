package rs.swapverse.graph.adaptive;

@FunctionalInterface
interface EdgeFilter {
    boolean allows(int from, int to);
}
