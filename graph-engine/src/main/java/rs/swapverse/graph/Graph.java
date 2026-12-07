package rs.swapverse.graph;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Compatibility graph of one market snapshot.
 *
 * <ul>
 *   <li>A <b>vertex</b> is a listing, identified by its {@code listingId}. Each listing has exactly one
 *       owner ({@code ownerId}); one owner may have several listings.
 *   <li>An <b>edge</b> {@code a -> b} with weight {@code w} means: the owner of listing {@code b}
 *       accepts listing {@code a}, with compatibility score {@code w >= 0}. In a cycle, {@code a} is
 *       given to the owner of {@code b}.
 *   <li>Edges between two listings of the same owner are rejected: nobody trades with themselves.
 *   <li>Weights are integers (fixed precision). The adapter scales the database score in [0, 1],
 *       e.g. by 1 000 000.
 * </ul>
 *
 * <p>The graph is built from a snapshot with {@link #vertex} and {@link #edge}. In incremental mode
 * it is then changed with {@link #removeEdge} and {@link #removeVertex}. Iteration order is
 * deterministic (ascending listing id), so every algorithm is reproducible.
 */
public final class Graph {
    /** Outgoing edge to listing {@code to} with weight {@code weight}. */
    public record Edge(int to, long weight) {}

    private final NavigableMap<Integer, Integer> owners = new TreeMap<>();
    private final Map<Integer, NavigableMap<Integer, Long>> out = new HashMap<>();
    private final Map<Integer, NavigableMap<Integer, Long>> in = new HashMap<>();
    private int edgeCount;

    /** Adds listing {@code listingId} owned by {@code ownerId}. */
    public Graph vertex(int listingId, int ownerId) {
        if (owners.putIfAbsent(listingId, ownerId) != null) {
            throw new IllegalArgumentException("Duplicate vertex " + listingId);
        }
        out.put(listingId, new TreeMap<>());
        in.put(listingId, new TreeMap<>());
        return this;
    }

    /** Adds edge {@code from -> to}: the owner of {@code to} accepts listing {@code from}. */
    public Graph edge(int from, int to, long weight) {
        if (!owners.containsKey(from) || !owners.containsKey(to) || owner(from) == owner(to) || weight < 0) {
            throw new IllegalArgumentException("Invalid edge " + from + " -> " + to);
        }
        if (out.get(from).putIfAbsent(to, weight) != null) {
            throw new IllegalArgumentException("Duplicate edge " + from + " -> " + to);
        }
        in.get(to).put(from, weight);
        edgeCount++;
        return this;
    }

    /** Removes edge {@code from -> to}; the owner of {@code to} no longer accepts {@code from}. */
    public Graph removeEdge(int from, int to) {
        if (!hasEdge(from, to)) {
            throw new IllegalArgumentException("No edge " + from + " -> " + to);
        }
        out.get(from).remove(to);
        in.get(to).remove(from);
        edgeCount--;
        return this;
    }

    /** Removes listing {@code listingId} together with all its incoming and outgoing edges. */
    public Graph removeVertex(int listingId) {
        owner(listingId);
        for (int to : List.copyOf(out.get(listingId).keySet())) {
            removeEdge(listingId, to);
        }
        for (int from : List.copyOf(in.get(listingId).keySet())) {
            removeEdge(from, listingId);
        }
        owners.remove(listingId);
        out.remove(listingId);
        in.remove(listingId);
        return this;
    }

    public boolean hasVertex(int listingId) {
        return owners.containsKey(listingId);
    }

    /** Owner of listing {@code listingId}. */
    public int owner(int listingId) {
        return Objects.requireNonNull(owners.get(listingId), "Unknown vertex");
    }

    /** All listing ids in ascending order. */
    public List<Integer> vertices() {
        return List.copyOf(owners.keySet());
    }

    public int vertexCount() {
        return owners.size();
    }

    public int edgeCount() {
        return edgeCount;
    }

    /** Outgoing edges of {@code listingId}, ascending by target id. */
    public List<Edge> outgoing(int listingId) {
        return out.get(listingId).entrySet().stream().map(e -> new Edge(e.getKey(), e.getValue())).toList();
    }

    /** Sources of the edges into {@code listingId}, ascending. */
    public List<Integer> predecessors(int listingId) {
        return List.copyOf(in.get(listingId).keySet());
    }

    public boolean hasEdge(int from, int to) {
        return out.containsKey(from) && out.get(from).containsKey(to);
    }

    /**
     * Weight of edge {@code from -> to}.
     *
     * @throws IllegalArgumentException if there is no such edge
     */
    public long weight(int from, int to) {
        Long w = out.getOrDefault(from, Collections.emptyNavigableMap()).get(to);
        if (w == null) {
            throw new IllegalArgumentException("No edge " + from + " -> " + to);
        }
        return w;
    }
}
