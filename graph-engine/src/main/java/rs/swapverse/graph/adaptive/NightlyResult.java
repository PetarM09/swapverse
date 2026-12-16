package rs.swapverse.graph.adaptive;

import java.util.List;
import rs.swapverse.graph.Cycle;

/** Cycles chosen by the {@link NightlyOptimizer}, windows solved and how many of them improved. */
public record NightlyResult(List<Cycle> cycles, int windows, int improved) {
    public int participants() {
        return cycles.stream().mapToInt(Cycle::length).sum();
    }
}
