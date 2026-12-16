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
 * All candidate cycles of a changing market, kept up to date without searching everything again.
 * Every cycle is indexed by the edges it uses, so removing an edge removes exactly its cycles, and a
 * new edge adds the cycles that close through it.
 */
public final class CandidatePool {
    private final Graph graph;
    private final int k;
    private final Map<String, Cycle> cycles = new TreeMap<>();
    private final Map<Long, Set<String>> byEdge = new HashMap<>();

    public CandidatePool(Graph graph, int k) {
        this.graph = graph;
        this.k = k;
        BoundedCycleFinder.find(graph, k).forEach(this::index);
    }

    public int k() {
        return k;
    }

    public List<Cycle> cycles() {
        return List.copyOf(cycles.values());
    }

    public int size() {
        return cycles.size();
    }

    public CandidateDelta addListing(int listingId, int ownerId) {
        graph.vertex(listingId, ownerId);
        return CandidateDelta.none();
    }

    public CandidateDelta removeListing(int listingId) {
        List<Cycle> removed = new ArrayList<>();
        for (Edge e : graph.outgoing(listingId)) {
            removed.addAll(unindex(edgeKey(listingId, e.to())));
        }
        graph.removeVertex(listingId);
        return new CandidateDelta(List.of(), removed);
    }

    public CandidateDelta addEdge(int from, int to, long weight) {
        graph.edge(from, to, weight);
        List<Cycle> added = new ArrayList<>();
        for (Cycle c : BoundedCycleFinder.findThroughEdge(graph, k, from, to)) {
            if (!cycles.containsKey(c.canonicalKey())) {
                index(c);
                added.add(c);
            }
        }
        return new CandidateDelta(added, List.of());
    }

    public CandidateDelta removeEdge(int from, int to) {
        List<Cycle> removed = unindex(edgeKey(from, to));
        graph.removeEdge(from, to);
        return new CandidateDelta(List.of(), removed);
    }

    /** New score of an edge: its cycles are replaced by ones with the new weight. */
    public CandidateDelta changeWeight(int from, int to, long weight) {
        CandidateDelta removed = removeEdge(from, to);
        CandidateDelta added = addEdge(from, to, weight);
        return new CandidateDelta(added.added(), removed.removed());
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
