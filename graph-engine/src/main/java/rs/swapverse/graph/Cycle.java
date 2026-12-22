package rs.swapverse.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * One exchange: listing {@code vertices[i]} goes to the owner of {@code vertices[i+1]}, and the last
 * one to the owner of the first. Owners are all different.
 */
public record Cycle(List<Integer> vertices, Set<Integer> owners, long weight) {
    public static final String KEY_SEPARATOR = ">";

    public Cycle {
        vertices = List.copyOf(vertices);
        owners = Set.copyOf(owners);
        if (vertices.size() < 2
                || new HashSet<>(vertices).size() != vertices.size()
                || owners.size() != vertices.size()
                || weight < 0) {
            throw new IllegalArgumentException("Not a simple owner-disjoint cycle");
        }
    }

    /** Builds the cycle from listings in edge order; owners and weight are read from the graph. */
    public static Cycle of(Graph graph, List<Integer> vertices) {
        List<Integer> canonical = canonicalRotation(vertices);
        Set<Integer> owners = new HashSet<>();
        long weight = 0;
        for (int i = 0; i < canonical.size(); i++) {
            int from = canonical.get(i);
            int to = canonical.get((i + 1) % canonical.size());
            weight = Math.addExact(weight, graph.weight(from, to));
            owners.add(graph.owner(from));
        }
        return new Cycle(canonical, owners, weight);
    }

    /** True if the two cycles share an owner, so both cannot happen. */
    public boolean conflicts(Cycle other) {
        return !Collections.disjoint(owners, other.owners);
    }

    /** The listing that the owner of {@code listing} gets in this exchange. */
    public int receivedFor(int listing) {
        int at = vertices.indexOf(listing);
        if (at < 0) {
            throw new IllegalArgumentException("Listing " + listing + " is not in the cycle");
        }
        return vertices.get((at + vertices.size() - 1) % vertices.size());
    }

    public int length() {
        return vertices.size();
    }

    /**
     * Same key for every rotation of the cycle, e.g. {@code "3>17>9"}. Direction matters:
     * {@code "3>9>17"} is a different exchange.
     */
    public String canonicalKey() {
        return canonicalKey(vertices);
    }

    public static String canonicalKey(List<Integer> vertices) {
        return canonicalRotation(vertices).stream().map(String::valueOf).collect(Collectors.joining(KEY_SEPARATOR));
    }

    public static List<Integer> canonicalRotation(List<Integer> vertices) {
        if (vertices.isEmpty()) {
            throw new IllegalArgumentException("Empty cycle");
        }
        int start = vertices.indexOf(Collections.min(vertices));
        List<Integer> rotated = new ArrayList<>(vertices.subList(start, vertices.size()));
        rotated.addAll(vertices.subList(0, start));
        return List.copyOf(rotated);
    }
}
