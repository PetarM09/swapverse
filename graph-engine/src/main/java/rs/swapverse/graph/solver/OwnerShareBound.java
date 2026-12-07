package rs.swapverse.graph.solver;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import rs.swapverse.graph.Cycle;

/**
 * Upper bound on the optimal packing value that accounts for owner conflicts.
 *
 * <p>Split each cycle's weight equally among its owners: share(c) = W(c) / |c|. In any feasible
 * packing every owner is in at most one chosen cycle, so the packing value equals the sum, over
 * owners that trade, of the share of their cycle, which is at most that owner's largest share over
 * all candidates. Hence
 *
 * <pre>  OPT ≤ Σ_owners max_{c ∋ owner} W(c) / |c|.</pre>
 *
 * <p>It is never weaker than the sum of all weights (each cycle contributes at most |c| shares of
 * W(c)/|c|). It is computed exactly with integers: shares are scaled by L = lcm(lengths).
 */
public final class OwnerShareBound {
    private OwnerShareBound() {}

    /** Floor of the owner-share bound over {@code cycles}. */
    public static long of(List<Cycle> cycles) {
        long scale = scale(cycles);
        Map<Integer, Long> best = new HashMap<>();
        for (Cycle c : cycles) {
            long share = Math.multiplyExact(c.weight(), scale / c.length());
            for (int owner : c.owners()) {
                best.merge(owner, share, Math::max);
            }
        }
        long sum = 0;
        for (long s : best.values()) {
            sum = Math.addExact(sum, s);
        }
        return sum / scale;
    }

    /** Least common multiple of the cycle lengths (1 for no cycles). */
    static long scale(List<Cycle> cycles) {
        long l = 1;
        for (int len : cycles.stream().map(Cycle::length).distinct().toList()) {
            l = lcm(l, len);
        }
        return l;
    }

    private static long lcm(long a, long b) {
        return Math.multiplyExact(a / gcd(a, b), b);
    }

    private static long gcd(long a, long b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
