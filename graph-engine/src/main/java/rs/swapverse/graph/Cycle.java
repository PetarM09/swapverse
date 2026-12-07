package rs.swapverse.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A candidate exchange: a simple directed cycle of listings whose owners are pairwise distinct.
 *
 * <p>{@code vertices} lists the listings in edge order: listing {@code vertices[i]} goes to the
 * owner of {@code vertices[i+1]}, and the last goes to the owner of the first. {@code weight} is the
 * sum of the cycle's edge weights (the objective chosen in SW-07.3).
 */
public record Cycle(List<Integer> vertices, Set<Integer> owners, long weight) {
    /** Separator used in {@link #canonicalKey()}. */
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

    /**
     * Builds the cycle that visits {@code vertices} in order in {@code graph}, rotated to canonical
     * form; owners and weight are read from the graph.
     *
     * @throws IllegalArgumentException if an edge is missing or the cycle repeats an owner
     */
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

    /** True iff the two cycles share an owner, i.e. cannot both be executed. */
    public boolean conflicts(Cycle other) {
        return !Collections.disjoint(owners, other.owners);
    }

    /** Number of participants (= listings = owners). */
    public int length() {
        return vertices.size();
    }

    /**
     * Stable identifier of the cycle, identical for every rotation of it: listing ids in edge order,
     * starting at the smallest id, joined by {@code ">"}; for example {@code "3>17>9"}. Direction is
     * significant: {@code "3>9>17"} is a different exchange. The same string is stored in
     * {@code candidate_cycle.canonical_key}.
     */
    public String canonicalKey() {
        return canonicalKey(vertices);
    }

    /** {@link #canonicalKey()} of the cycle visiting {@code vertices} in order, in any rotation. */
    public static String canonicalKey(List<Integer> vertices) {
        return canonicalRotation(vertices).stream().map(String::valueOf).collect(Collectors.joining(KEY_SEPARATOR));
    }

    /** Rotates {@code vertices} so that the smallest listing id comes first. */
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
