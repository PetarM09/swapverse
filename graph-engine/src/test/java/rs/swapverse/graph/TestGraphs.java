package rs.swapverse.graph;

import java.util.Random;

/** Small hand-made and seeded random graphs shared by tests. Vertex id == owner id unless stated otherwise. */
final class TestGraphs {
    private TestGraphs() {}

    /** 1 -> 2 -> 3 -> 1 plus edge 3 -> 4 and isolated vertex 5. */
    static Graph triangleWithTail() {
        return new Graph()
                .vertex(1, 1).vertex(2, 2).vertex(3, 3).vertex(4, 4).vertex(5, 5)
                .edge(1, 2, 1).edge(2, 3, 1).edge(3, 1, 1).edge(3, 4, 1);
    }

    /** 0 -> 1 -> ... -> n-1, optionally closed with n-1 -> 0. */
    static Graph chain(int n, boolean closed) {
        Graph g = new Graph();
        for (int v = 0; v < n; v++) {
            g.vertex(v, v);
        }
        for (int v = 0; v + 1 < n; v++) {
            g.edge(v, v + 1, 1);
        }
        if (closed && n > 1) {
            g.edge(n - 1, 0, 1);
        }
        return g;
    }

    /**
     * Random graph with {@code n} listings spread over at most {@code owners} owners (so an owner can
     * have several listings). Each allowed edge (different owners) exists with probability {@code p};
     * weights are in [0, 9].
     */
    static Graph random(Random random, int n, double p, int owners) {
        Graph g = new Graph();
        for (int v = 0; v < n; v++) {
            g.vertex(v, random.nextInt(owners));
        }
        for (int u = 0; u < n; u++) {
            for (int v = 0; v < n; v++) {
                if (g.owner(u) != g.owner(v) && random.nextDouble() < p) {
                    g.edge(u, v, random.nextInt(10));
                }
            }
        }
        return g;
    }
}
