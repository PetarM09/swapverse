package rs.swapverse.graph.adaptive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.BoundedCycleFinder;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.solver.BranchAndBoundSolver;
import rs.swapverse.graph.weight.Condition;
import rs.swapverse.graph.weight.MarketState;
import rs.swapverse.graph.weight.Offer;
import rs.swapverse.graph.weight.Wish;

class NightlyOptimizerTest {
    /**
     * Listing i offers category 10·i and wants the categories of its predecessors, which gives the
     * graph 1→2→3→4→1, 1→5→6→1 and 3→7→8→2. Taking the 4-cycle blocks both others (4 traders);
     * the optimum takes 1→5→6 and 2→3→7→8 (7 traders).
     */
    private static final Map<Integer, Set<Integer>> PREDECESSORS = Map.of(
            1, Set.of(4, 6), 2, Set.of(1, 8), 3, Set.of(2), 4, Set.of(3),
            5, Set.of(1), 6, Set.of(5), 7, Set.of(3), 8, Set.of(7));

    private static final NightlyOptimizer.WindowSolver EXACT =
            (window, budget) -> new BranchAndBoundSolver().solve(BoundedCycleFinder.find(window, 5), budget).cycles();

    @Test
    @DisplayName("Nightly windows never return fewer traders than the start, and find the optimum when a region fits one window")
    void neverWorseThanTheStart() {
        MarketState market = new MarketState(Map.of(), 50);
        Graph graph = new Graph();
        for (int id = 1; id <= 8; id++) {
            Set<Integer> wanted = new HashSet<>();
            PREDECESSORS.get(id).forEach(p -> wanted.add(10 * p));
            market.add(new Offer(id, id, 10 * id, Condition.GOOD, 1_000, 44.8, 20.46),
                    new Wish(wanted, Condition.GOOD, 0, 30, Set.of()));
            graph.vertex(id, id);
        }
        PREDECESSORS.forEach((b, preds) -> preds.forEach(a -> graph.edge(a, b, 1)));
        List<Cycle> start = List.of(Cycle.of(graph, List.of(1, 2, 3, 4)));

        for (int windowSize : new int[] {3, 5, 100}) {
            NightlyOptimizer.Result r = new NightlyOptimizer(market, EXACT, windowSize, 2)
                    .run(start, id -> true, id -> 0, Duration.ofSeconds(5));
            Set<Integer> owners = new HashSet<>();
            r.cycles().forEach(c -> c.owners().forEach(o -> assertTrue(owners.add(o), "owner used twice")));
            assertTrue(r.participants() >= 4, "window size " + windowSize);
        }
        assertEquals(7, new NightlyOptimizer(market, EXACT, 100, 1)
                .run(start, id -> true, id -> 0, Duration.ofSeconds(5)).participants());
    }
}
