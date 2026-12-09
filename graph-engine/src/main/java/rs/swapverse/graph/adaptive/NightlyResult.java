package rs.swapverse.graph.adaptive;

import java.util.List;
import rs.swapverse.graph.Cycle;

/**
 * Result of the {@link NightlyOptimizer}: the chosen cycles, how many windows were solved and how
 * many of them improved the solution.
 */
public record NightlyResult(List<Cycle> cycles, int windows, int improved) {
    public int participants() {
        return cycles.stream().mapToInt(Cycle::length).sum();
    }
}
