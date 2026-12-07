package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/**
 * Result of a packing solver, identical for every solver so comparisons are fair.
 *
 * @param solver name of the solver that produced it
 * @param cycles chosen cycles, pairwise owner-disjoint
 * @param value objective value: sum of the chosen cycles' weights
 * @param upperBound proven upper bound on the optimum ({@code value <= optimum <= upperBound})
 * @param optimalityProven true only if the solver proved {@code value} optimal
 * @param elapsed wall-clock time spent in the solver
 * @param nodesExplored search nodes visited (0 for solvers without a search tree)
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

    /** Relative gap (upperBound - value) / upperBound; 0 when proven optimal or both are 0. */
    public double gap() {
        return upperBound == 0 ? 0.0 : (double) (upperBound - value) / upperBound;
    }

    /** Number of users that trade in this solution. */
    public int participants() {
        return cycles.stream().mapToInt(Cycle::length).sum();
    }

    /**
     * Checks that every chosen cycle is a candidate, no owner is used twice and {@code value} is the
     * sum of weights.
     *
     * @throws IllegalStateException if the solution is invalid
     */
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
