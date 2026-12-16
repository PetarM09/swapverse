package rs.swapverse.graph;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Compatibility graph. A vertex is a listing with its owner, and edge {@code a -> b} means that the
 * owner of {@code b} accepts {@code a}. Edges between two listings of the same owner are not allowed.
 * Listings are kept sorted by id, so every algorithm gives the same result on every run.
 */
public final class Graph {
    private final NavigableMap<Integer, Integer> owners = new TreeMap<>();
    private final Map<Integer, NavigableMap<Integer, Long>> out = new HashMap<>();
    private final Map<Integer, NavigableMap<Integer, Long>> in = new HashMap<>();
    private int edgeCount;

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

    public Graph removeEdge(int from, int to) {
        if (!hasEdge(from, to)) {
            throw new IllegalArgumentException("No edge " + from + " -> " + to);
        }
        out.get(from).remove(to);
        in.get(to).remove(from);
        edgeCount--;
        return this;
    }

    /** Removes the listing with all its edges. */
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

    public int owner(int listingId) {
        return Objects.requireNonNull(owners.get(listingId), "Unknown vertex");
    }

    public List<Integer> vertices() {
        return List.copyOf(owners.keySet());
    }

    public int vertexCount() {
        return owners.size();
    }

    public int edgeCount() {
        return edgeCount;
    }

    public List<Edge> outgoing(int listingId) {
        return out.get(listingId).entrySet().stream().map(e -> new Edge(e.getKey(), e.getValue())).toList();
    }

    public List<Integer> predecessors(int listingId) {
        return List.copyOf(in.get(listingId).keySet());
    }

    public boolean hasEdge(int from, int to) {
        return out.containsKey(from) && out.get(from).containsKey(to);
    }

    public long weight(int from, int to) {
        Long w = out.getOrDefault(from, Collections.emptyNavigableMap()).get(to);
        if (w == null) {
            throw new IllegalArgumentException("No edge " + from + " -> " + to);
        }
        return w;
    }
}
