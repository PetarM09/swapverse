package rs.swapverse.graph.solver;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import rs.swapverse.graph.Cycle;

/**
 * Index over a list of candidate cycles: owner → cycles containing that owner, and the conflict
 * graph whose vertices are cycles and whose edges join cycles sharing an owner.
 *
 * <p>Cycles are referred to by their position in the candidate list. The connected components of
 * the conflict graph are independent subproblems: the optimum of the whole problem is the sum of the
 * optima of the components, because the objective is additive and constraints never cross
 * components. Solvers use this to split exponential work into small pieces.
 */
public final class ConflictIndex {
    private final List<Cycle> cycles;
    private final Map<Integer, List<Integer>> byOwner = new TreeMap<>();

    public ConflictIndex(List<Cycle> cycles) {
        this.cycles = List.copyOf(cycles);
        for (int i = 0; i < this.cycles.size(); i++) {
            for (int owner : this.cycles.get(i).owners()) {
                byOwner.computeIfAbsent(owner, o -> new ArrayList<>()).add(i);
            }
        }
    }

    public List<Cycle> cycles() {
        return cycles;
    }

    /** Positions of cycles that contain {@code owner} (empty if none). */
    public List<Integer> cyclesOfOwner(int owner) {
        return byOwner.getOrDefault(owner, List.of());
    }

    public Set<Integer> owners() {
        return byOwner.keySet();
    }

    /** Positions of cycles that share at least one owner with cycle {@code i} ({@code i} excluded). */
    public BitSet conflictsOf(int i) {
        BitSet result = new BitSet(cycles.size());
        for (int owner : cycles.get(i).owners()) {
            for (int j : byOwner.get(owner)) {
                result.set(j);
            }
        }
        result.clear(i);
        return result;
    }

    /**
     * Connected components of the conflict graph, each as a list of cycle positions in ascending
     * order; components are ordered by their smallest position. Union–find over owners: O(Σ|c|·α).
     */
    public List<List<Integer>> components() {
        int[] parent = new int[cycles.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = i;
        }
        for (List<Integer> sharing : byOwner.values()) {
            for (int j = 1; j < sharing.size(); j++) {
                union(parent, sharing.get(0), sharing.get(j));
            }
        }
        Map<Integer, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < cycles.size(); i++) {
            groups.computeIfAbsent(find(parent, i), r -> new ArrayList<>()).add(i);
        }
        return List.copyOf(groups.values());
    }

    /** Sub-list of candidates for the given positions, in that order. */
    public List<Cycle> select(List<Integer> positions) {
        return positions.stream().map(cycles::get).toList();
    }

    /** Groups candidates by component. Convenience for solvers. */
    public static List<List<Cycle>> split(List<Cycle> candidates) {
        ConflictIndex index = new ConflictIndex(candidates);
        return index.components().stream().map(index::select).toList();
    }

    private static int find(int[] parent, int i) {
        while (parent[i] != i) {
            parent[i] = parent[parent[i]];
            i = parent[i];
        }
        return i;
    }

    private static void union(int[] parent, int a, int b) {
        int ra = find(parent, a);
        int rb = find(parent, b);
        if (ra != rb) {
            parent[Math.max(ra, rb)] = Math.min(ra, rb);
        }
    }

    /** Owner → number of candidate cycles containing it; useful in experiments. */
    public Map<Integer, Integer> ownerDegrees() {
        Map<Integer, Integer> result = new HashMap<>();
        byOwner.forEach((o, l) -> result.put(o, l.size()));
        return result;
    }
}
