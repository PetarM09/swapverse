package rs.swapverse.graph;

import java.util.List;
import rs.swapverse.graph.solver.BranchAndBoundSolver;
import rs.swapverse.graph.solver.GreedySolver;
import rs.swapverse.graph.solver.PackingSolver;

/** Small end-to-end run: graph → cycles (K = 4) → Greedy and Branch and Bound. */
public final class Demo {
    private Demo() {}

    public static void main(String[] args) {
        Graph g = new Graph();
        for (int v = 1; v <= 8; v++) {
            g.vertex(v, v);
        }
        g.edge(1, 2, 1).edge(2, 3, 1).edge(3, 4, 1).edge(4, 1, 1)
                .edge(1, 5, 1).edge(5, 6, 1).edge(6, 1, 1).edge(3, 7, 1).edge(7, 8, 1).edge(8, 2, 1);
        List<Cycle> cycles = BoundedCycleFinder.find(g, 4);
        System.out.println("Candidates: " + cycles.stream().map(Cycle::canonicalKey).toList());
        for (PackingSolver solver : List.of(new GreedySolver(), new BranchAndBoundSolver())) {
            var s = solver.solve(cycles);
            System.out.printf("%s: value=%d bound=%d proven=%s cycles=%s%n", s.solver(), s.value(), s.upperBound(),
                    s.optimalityProven(), s.cycles().stream().map(Cycle::canonicalKey).toList());
        }
    }
}
