package rs.swapverse.graph;

/** Small hand-made graphs shared by tests. Vertex id == owner id unless stated otherwise. */
final class TestGraphs {
    private TestGraphs() {}

    /** 1 -> 2 -> 3 -> 1 plus edge 3 -> 4 and isolated vertex 5. */
    static Graph triangleWithTail() {
        return new Graph()
                .vertex(1, 1).vertex(2, 2).vertex(3, 3).vertex(4, 4).vertex(5, 5)
                .edge(1, 2, 1).edge(2, 3, 1).edge(3, 1, 1).edge(3, 4, 1);
    }
}
