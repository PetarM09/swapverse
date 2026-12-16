package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/**
 * Result of a solver. {@code upperBound} is a proven bound on the optimum, so
 * {@code value <= optimum <= upperBound}.
 */
public record Solution(
        String solver,
        List<Cycle> cycles,
        long value,
        long upperBound,
        boolean optimalityProven,
        Duration elapsed,
        long nodesExplored) {

    public Solution {
        cycles = List.copyOf(cycles);
        if (upperBound < value) {
            throw new IllegalArgumentException("Upper bound below value");
        }
        if (optimalityProven && upperBound != value) {
            throw new IllegalArgumentException("Optimality claimed with a gap");
        }
    }

    public double gap() {
        return upperBound == 0 ? 0.0 : (double) (upperBound - value) / upperBound;
    }

    /** Number of people who trade. */
    public int participants() {
        return cycles.stream().mapToInt(Cycle::length).sum();
    }

    /** Checks that the cycles are candidates, no owner is used twice and the value is right. */
    public Solution requireValid(List<Cycle> candidates) {
        Set<Cycle> allowed = new HashSet<>(candidates);
        Set<Integer> owners = new HashSet<>();
        long sum = 0;
        for (Cycle c : cycles) {
            if (!allowed.contains(c)) {
                throw new IllegalStateException("Not a candidate: " + c);
            }
            if (!Collections.disjoint(owners, c.owners())) {
                throw new IllegalStateException("Owner used twice: " + c);
            }
            owners.addAll(c.owners());
            sum = Math.addExact(sum, c.weight());
        }
        if (sum != value) {
            throw new IllegalStateException("Value " + value + " != sum of weights " + sum);
        }
        return this;
    }
}
