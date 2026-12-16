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
 * Keeps the best packing of a {@link CandidatePool} while the market changes. Cycles that never share
 * an owner with each other form separate parts, so after a change only the parts it touched are
 * solved again; the others keep their stored solution.
 */
public final class IncrementalEngine {
    private final CandidatePool pool;
    private final PackingSolver solver;
    private final Budget budget;
    private Map<Set<String>, Solution> byComponent = new HashMap<>();
    private Solution solution;
    private EngineStats stats;

    /** Solves the starting market. {@code budget} applies to each part separately. */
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

    public EngineStats lastStats() {
        return stats;
    }

    public Solution apply(CandidateDelta delta) {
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
        stats = new EngineStats(components.size(), resolved, elapsed);
    }
}
