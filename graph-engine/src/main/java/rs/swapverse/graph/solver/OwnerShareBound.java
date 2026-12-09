package rs.swapverse.graph.solver;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import rs.swapverse.graph.Cycle;

/**
 * Upper bound that takes conflicts into account: the weight of each cycle is split equally among
 * its owners, and each owner can count only its best share, because it can be in one cycle at most.
 * Shares are scaled by the lcm of the lengths, so everything stays in integers.
 */
public final class OwnerShareBound {
    private OwnerShareBound() {}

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
