package rs.swapverse.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Finds all exchange cycles of length 2..K in which every owner appears once.
 * Each strongly connected component is searched separately, and every cycle is found only from
 * its smallest listing, so no cycle is reported twice.
 */
public final class BoundedCycleFinder {
    private BoundedCycleFinder() {}

    /** All cycles of length at most {@code k}, starting at their smallest listing. */
    public static List<Cycle> find(Graph g, int k) {
        requireValidK(k);
        List<Cycle> result = new ArrayList<>();
        for (Set<Integer> component : Tarjan.components(g)) {
            if (component.size() < 2) {
                continue;
            }
            for (int start : new TreeSet<>(component)) {
                CycleSearch search = new CycleSearch(g, k, component, start, start, result);
                search.extend(start, 0);
            }
        }
        return List.copyOf(result);
    }

    /**
     * Cycles of length at most {@code k} that use edge {@code from -> to}, i.e. the new cycles after adding it.
     */
    public static List<Cycle> findThroughEdge(Graph g, int k, int from, int to) {
        requireValidK(k);
        if (!g.hasEdge(from, to)) {
            throw new IllegalArgumentException("No edge " + from + " -> " + to);
        }
        List<Cycle> result = new ArrayList<>();
        CycleSearch search = new CycleSearch(g, k, null, to, from, result);
        search.extend(to, 0);
        return List.copyOf(result);
    }

    private static void requireValidK(int k) {
        if (k < 2) {
            throw new IllegalArgumentException("k >= 2");
        }
    }
}
