package rs.swapverse.graph.adaptive;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import rs.swapverse.graph.BoundedCycleFinder;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Edge;
import rs.swapverse.graph.Graph;

/**
 * Candidate cycles of a changing market, kept up to date without enumerating everything again.
 *
 * <p>Every cycle is indexed by the edges it uses. Removing an edge or a listing therefore removes
 * exactly the cycles that depended on it. Adding edge {@code a -> b} creates exactly the cycles that
 * close through it, found by {@link BoundedCycleFinder#findThroughEdge}. Each change returns a
 * {@link Delta}, which {@link IncrementalEngine} uses to decide what has to be solved again.
 */
public final class CandidatePool {
    /** Cycles that appeared and disappeared in one change. */
    public record Delta(List<Cycle> added, List<Cycle> removed) {
        public Delta {
            added = List.copyOf(added);
            removed = List.copyOf(removed);
        }

        public static Delta none() {
            return new Delta(List.of(), List.of());
        }

        public boolean isEmpty() {
            return added.isEmpty() && removed.isEmpty();
        }

        /** Canonical keys of all cycles touched by this change. */
        public Set<String> touchedKeys() {
            Set<String> keys = new HashSet<>();
            added.forEach(c -> keys.add(c.canonicalKey()));
            removed.forEach(c -> keys.add(c.canonicalKey()));
            return keys;
        }
    }

    private final Graph graph;
    private final int k;
    private final Map<String, Cycle> cycles = new TreeMap<>();
    private final Map<Long, Set<String>> byEdge = new HashMap<>();

    /** Enumerates all cycles of length at most {@code k} in {@code graph}; later changes go through this pool. */
    public CandidatePool(Graph graph, int k) {
        this.graph = graph;
        this.k = k;
        BoundedCycleFinder.find(graph, k).forEach(this::index);
    }

    public int k() {
        return k;
    }

    /** Current candidate cycles, ordered by canonical key. */
    public List<Cycle> cycles() {
        return List.copyOf(cycles.values());
    }

    public int size() {
        return cycles.size();
    }

    /** New listing; it has no edges yet, so no cycle changes. */
    public Delta addListing(int listingId, int ownerId) {
        graph.vertex(listingId, ownerId);
        return Delta.none();
    }

    /** Withdrawn listing: every cycle through it disappears. */
    public Delta removeListing(int listingId) {
        List<Cycle> removed = new ArrayList<>();
        for (Edge e : graph.outgoing(listingId)) {
            removed.addAll(unindex(edgeKey(listingId, e.to())));
        }
        graph.removeVertex(listingId);
        return new Delta(List.of(), removed);
    }

    /** The owner of {@code to} now accepts {@code from}. */
    public Delta addEdge(int from, int to, long weight) {
        graph.edge(from, to, weight);
        List<Cycle> added = new ArrayList<>();
        for (Cycle c : BoundedCycleFinder.findThroughEdge(graph, k, from, to)) {
            if (!cycles.containsKey(c.canonicalKey())) {
                index(c);
                added.add(c);
            }
        }
        return new Delta(added, List.of());
    }

    /** The owner of {@code to} no longer accepts {@code from}. */
    public Delta removeEdge(int from, int to) {
        List<Cycle> removed = unindex(edgeKey(from, to));
        graph.removeEdge(from, to);
        return new Delta(List.of(), removed);
    }

    /** New compatibility score: the cycles through the edge are replaced by ones with the new weight. */
    public Delta changeWeight(int from, int to, long weight) {
        Delta removed = removeEdge(from, to);
        Delta added = addEdge(from, to, weight);
        return new Delta(added.added(), removed.removed());
    }

    private void index(Cycle c) {
        cycles.put(c.canonicalKey(), c);
        List<Integer> v = c.vertices();
        for (int i = 0; i < v.size(); i++) {
            byEdge.computeIfAbsent(edgeKey(v.get(i), v.get((i + 1) % v.size())), e -> new HashSet<>()).add(c.canonicalKey());
        }
    }

    private List<Cycle> unindex(long edge) {
        Collection<String> keys = byEdge.getOrDefault(edge, Set.of());
        List<Cycle> removed = new ArrayList<>();
        for (String key : List.copyOf(keys)) {
            Cycle c = cycles.remove(key);
            List<Integer> v = c.vertices();
            for (int i = 0; i < v.size(); i++) {
                long e = edgeKey(v.get(i), v.get((i + 1) % v.size()));
                Set<String> s = byEdge.get(e);
                s.remove(key);
                if (s.isEmpty()) {
                    byEdge.remove(e);
                }
            }
            removed.add(c);
        }
        return removed;
    }

    private static long edgeKey(int from, int to) {
        return ((long) from << 32) | (to & 0xffffffffL);
    }
}
