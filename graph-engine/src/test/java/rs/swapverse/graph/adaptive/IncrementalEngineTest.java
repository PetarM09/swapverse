package rs.swapverse.graph.adaptive;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.BranchAndBoundSolver;
import rs.swapverse.graph.solver.PackingSolver;
import rs.swapverse.graph.solver.Solution;

class IncrementalEngineTest {

    /** Records which candidate sets it was asked to solve. */
    private static final class RecordingSolver implements PackingSolver {
        final List<List<Cycle>> calls = new ArrayList<>();
        private final PackingSolver delegate = new BranchAndBoundSolver();

        @Override
        public String name() {
            return "recording";
        }

        @Override
        public Solution solve(List<Cycle> candidates, Budget budget) {
            calls.add(candidates);
            return delegate.solve(candidates, budget);
        }
    }

    /** Two separate markets: owners 1..3 and owners 4..6, each with a triangle and a pair. */
    private static Graph twoMarkets() {
        Graph g = new Graph();
        for (int v = 1; v <= 6; v++) {
            g.vertex(v, v);
        }
        return g.edge(1, 2, 1).edge(2, 3, 1).edge(3, 1, 1).edge(2, 1, 1)
                .edge(4, 5, 1).edge(5, 6, 1).edge(6, 4, 1).edge(5, 4, 1);
    }

    @Test
    @DisplayName("A change in one part of the market does not re-solve the other part")
    void untouchedComponentIsReused() {
        RecordingSolver solver = new RecordingSolver();
        IncrementalEngine engine = new IncrementalEngine(new CandidatePool(twoMarkets(), 3), solver, Budget.unlimited());
        solver.calls.clear();

        engine.apply(engine.pool().removeEdge(5, 4));

        assertEquals(1, solver.calls.size());
        assertEquals(List.of("4>5>6"), solver.calls.getFirst().stream().map(Cycle::canonicalKey).toList());
        assertEquals(new IncrementalEngine.Stats(2, 1, engine.lastStats().elapsed()), engine.lastStats());
    }

    @Test
    @DisplayName("A new score on an edge re-solves the component, even though its cycles keep their keys")
    void weightChangeResolvesComponent() {
        RecordingSolver solver = new RecordingSolver();
        IncrementalEngine engine = new IncrementalEngine(new CandidatePool(twoMarkets(), 3), solver, Budget.unlimited());
        solver.calls.clear();

        engine.apply(engine.pool().changeWeight(2, 1, 50));

        assertEquals(1, solver.calls.size());
        assertEquals(List.of("1>2", "1>2>3"), solver.calls.getFirst().stream().map(Cycle::canonicalKey).toList());
    }
}
