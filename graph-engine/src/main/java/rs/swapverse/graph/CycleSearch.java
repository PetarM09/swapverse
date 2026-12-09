package rs.swapverse.graph;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * DFS state for paths that start at {@code start} and must close through {@code target -> start}.
 * In {@link BoundedCycleFinder#find} {@code target == start} and listings must exceed {@code start} (canonical
 * start); in {@link BoundedCycleFinder#findThroughEdge} the path must end at {@code target}.
 */
final class CycleSearch {
    private final Graph g;
    private final int k;
    private final Set<Integer> component; // null = whole graph
    private final int start;
    private final int target;
    private final boolean canonicalStart;
    private final List<Cycle> result;
    private final List<Integer> path = new ArrayList<>();
    private final Set<Integer> usedOwners = new HashSet<>();

    CycleSearch(Graph g, int k, Set<Integer> component, int start, int target, List<Cycle> result) {
        this.g = g;
        this.k = k;
        this.component = component;
        this.start = start;
        this.target = target;
        this.canonicalStart = start == target;
        this.result = result;
        path.add(start);
        usedOwners.add(g.owner(start));
    }

    /** Extends the path that ends at {@code v} and whose edges weigh {@code weight}. */
    void extend(int v, long weight) {
        if (!canonicalStart && v == target) {
            long closing = Math.addExact(weight, g.weight(target, start));
            if (path.size() >= 2) {
                result.add(cycle(closing));
            }
            return;
        }
        for (Edge e : g.outgoing(v)) {
            int u = e.to();
            long next = Math.addExact(weight, e.weight());
            if (canonicalStart && u == start) {
                if (path.size() >= 2) {
                    result.add(cycle(next));
                }
            } else if (canExtendTo(u)) {
                path.add(u);
                usedOwners.add(g.owner(u));
                extend(u, next);
                path.removeLast();
                usedOwners.remove(g.owner(u));
            }
        }
    }

    private boolean canExtendTo(int u) {
        return path.size() < k
                && (component == null || component.contains(u))
                && (!canonicalStart || u > start)
                && !usedOwners.contains(g.owner(u));
    }

    private Cycle cycle(long weight) {
        List<Integer> vertices = canonicalStart ? path : Cycle.canonicalRotation(path);
        return new Cycle(vertices, usedOwners, weight);
    }
}
