package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/**
 * Takes cycles from the heaviest down, skipping any that shares an owner with one already taken.
 * Fast, but without a guarantee: one cycle can block up to K better ones.
 */
public final class GreedySolver implements PackingSolver {
    static final Comparator<Cycle> ORDER =
            Comparator.comparingLong(Cycle::weight).reversed().thenComparing(Cycle::canonicalKey);

    @Override
    public String name() {
        return "greedy";
    }

    @Override
    public Solution solve(List<Cycle> candidates, Budget budget) {
        long start = System.nanoTime();
        List<Cycle> chosen = pack(candidates);
        long value = chosen.stream().mapToLong(Cycle::weight).sum();
        long bound = Math.max(value, OwnerShareBound.of(candidates));
        return new Solution(name(), chosen, value, bound, value == bound, Duration.ofNanos(System.nanoTime() - start), 0);
    }

    static List<Cycle> pack(List<Cycle> candidates) {
        Set<Integer> used = new HashSet<>();
        List<Cycle> chosen = new ArrayList<>();
        for (Cycle c : candidates.stream().sorted(ORDER).toList()) {
            if (Collections.disjoint(used, c.owners())) {
                chosen.add(c);
                used.addAll(c.owners());
            }
        }
        return chosen;
    }
}
