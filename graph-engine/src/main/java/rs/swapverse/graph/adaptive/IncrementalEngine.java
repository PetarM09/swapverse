package rs.swapverse.graph.adaptive;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.solver.Budget;
import rs.swapverse.graph.solver.ConflictIndex;
import rs.swapverse.graph.solver.PackingSolver;
import rs.swapverse.graph.solver.Solution;

/**
 * Keeps an optimal packing of the {@link CandidatePool} while the market changes, solving again only
 * the parts of the problem that a change touched.
 *
 * <p>The candidates split into connected components of the conflict graph (cycles that share an
 * owner). The objective is a sum of cycle weights and constraints never cross components, so the
 * optimum of the whole problem is the sum of the components' optima. The engine remembers the
 * solution of every component by the set of its cycle keys. After a change, a component whose set
 * of cycles is unchanged and untouched keeps its stored solution; every other component is solved
 * again. If all components are solved to proven optimality, the merged result is a proven global
 * optimum, the same value as solving everything from scratch.
 */
public final class IncrementalEngine {
    /** What the last update cost. */
    public record Stats(int components, int resolved, Duration elapsed) {}

    private final CandidatePool pool;
    private final PackingSolver solver;
    private final Budget budget;
    private Map<Set<String>, Solution> byComponent = new HashMap<>();
    private Solution solution;
    private Stats stats;

    /** Solves the initial market. {@code budget} applies to each component separately. */
    public IncrementalEngine(CandidatePool pool, PackingSolver solver, Budget budget) {
        this.pool = pool;
        this.solver = solver;
        this.budget = budget;
        resolve();
    }

    public CandidatePool pool() {
        return pool;
    }

    public Solution solution() {
        return solution;
    }

    public Stats lastStats() {
        return stats;
    }

    /** Updates the solution after the pool changed by {@code delta}. */
    public Solution apply(CandidatePool.Delta delta) {
        if (!delta.isEmpty()) {
            Set<String> touched = delta.touchedKeys();
            byComponent.keySet().removeIf(component -> component.stream().anyMatch(touched::contains));
        }
        resolve();
        return solution;
    }

    private void resolve() {
        long start = System.nanoTime();
        List<Cycle> candidates = pool.cycles();
        Map<Set<String>, Solution> next = new HashMap<>();
        List<Cycle> chosen = new ArrayList<>();
        long value = 0;
        long upper = 0;
        long nodes = 0;
        boolean proven = true;
        int resolved = 0;
        List<List<Cycle>> components = ConflictIndex.split(candidates);
        for (List<Cycle> component : components) {
            Set<String> keys = component.stream().map(Cycle::canonicalKey).collect(Collectors.toUnmodifiableSet());
            Solution s = byComponent.get(keys);
            if (s == null) {
                s = solver.solve(component, budget);
                nodes += s.nodesExplored();
                resolved++;
            }
            next.put(keys, s);
            chosen.addAll(s.cycles());
            value = Math.addExact(value, s.value());
            upper = Math.addExact(upper, s.upperBound());
            proven &= s.optimalityProven();
        }
        byComponent = next;
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);
        solution = new Solution("incremental-" + solver.name(), chosen, value, upper, proven, elapsed, nodes)
                .requireValid(candidates);
        stats = new Stats(components.size(), resolved, elapsed);
    }
}
