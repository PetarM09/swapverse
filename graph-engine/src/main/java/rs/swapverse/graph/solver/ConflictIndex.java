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
 * For a list of cycles: which cycles each owner is in, and which cycles conflict (share an owner).
 * Groups of cycles that never conflict with each other can be solved separately, which is what
 * the solvers use it for.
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

    public List<Integer> cyclesOfOwner(int owner) {
        return byOwner.getOrDefault(owner, List.of());
    }

    public Set<Integer> owners() {
        return byOwner.keySet();
    }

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

    /** Groups of cycle positions that are connected by conflicts (union-find over owners). */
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

    public List<Cycle> select(List<Integer> positions) {
        return positions.stream().map(cycles::get).toList();
    }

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

    public Map<Integer, Integer> ownerDegrees() {
        Map<Integer, Integer> result = new HashMap<>();
        byOwner.forEach((o, l) -> result.put(o, l.size()));
        return result;
    }
}
