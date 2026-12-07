package rs.swapverse.graph;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Enumerates all allowed exchange cycles: simple directed cycles of length 2..K whose listings have
 * pairwise distinct owners.
 *
 * <p>Algorithm (bounded depth-first search):
 *
 * <ol>
 *   <li><b>SCC pruning.</b> A cycle never leaves a strongly connected component, so the graph is split
 *       with {@link Tarjan} and singleton components are skipped.
 *   <li><b>Canonical start.</b> Every cycle is reported once, from its smallest listing id {@code s}:
 *       the search started at {@code s} only visits listings with id greater than {@code s}. A cycle
 *       therefore cannot be found again from another rotation, which removes duplicates without
 *       hashing (see {@link Cycle#canonicalKey()}).
 *   <li><b>Bounded depth.</b> A path is extended only while it has fewer than K listings.
 *   <li><b>Distinct owners.</b> A listing is added only if its owner is not yet on the path; this also
 *       guarantees that listings are distinct.
 *   <li><b>Closing.</b> Whenever the last listing has an edge back to {@code s} and the path has at
 *       least two listings, the path is a cycle.
 * </ol>
 *
 * <p>For degree bound d the search costs O(|V| · d^(K-1)); for fixed K it is polynomial, but the
 * number of cycles itself grows quickly with density and K (measured in SW-11.4). Recursion depth is
 * at most K, so the recursive form is safe.
 */
public final class BoundedCycleFinder {
    private BoundedCycleFinder() {}

    /** All allowed cycles of length at most {@code k}, in canonical rotation, ordered by start listing. */
    public static List<Cycle> find(Graph g, int k) {
        requireValidK(k);
        List<Cycle> result = new ArrayList<>();
        for (Set<Integer> component : Tarjan.components(g)) {
            if (component.size() < 2) {
                continue;
            }
            for (int start : new TreeSet<>(component)) {
                Search search = new Search(g, k, component, start, start, result);
                search.extend(start, 0);
            }
        }
        return List.copyOf(result);
    }

    /**
     * All allowed cycles of length at most {@code k} that use edge {@code from -> to}. Used by
     * incremental updates: after adding that edge, these are exactly the new candidate cycles. Each
     * is found as a path {@code to -> ... -> from} of at most {@code k} listings.
     */
    public static List<Cycle> findThroughEdge(Graph g, int k, int from, int to) {
        requireValidK(k);
        if (!g.hasEdge(from, to)) {
            throw new IllegalArgumentException("No edge " + from + " -> " + to);
        }
        List<Cycle> result = new ArrayList<>();
        Search search = new Search(g, k, null, to, from, result);
        search.extend(to, 0);
        return List.copyOf(result);
    }

    private static void requireValidK(int k) {
        if (k < 2) {
            throw new IllegalArgumentException("k >= 2");
        }
    }

    /**
     * DFS state for paths that start at {@code start} and must close through {@code target -> start}.
     * In {@link #find} {@code target == start} and listings must exceed {@code start} (canonical
     * start); in {@link #findThroughEdge} the path must end at {@code target}.
     */
    private static final class Search {
        private final Graph g;
        private final int k;
        private final Set<Integer> component; // null = whole graph
        private final int start;
        private final int target;
        private final boolean canonicalStart;
        private final List<Cycle> result;
        private final List<Integer> path = new ArrayList<>();
        private final Set<Integer> usedOwners = new HashSet<>();

        Search(Graph g, int k, Set<Integer> component, int start, int target, List<Cycle> result) {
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
            for (Graph.Edge e : g.outgoing(v)) {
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
}
