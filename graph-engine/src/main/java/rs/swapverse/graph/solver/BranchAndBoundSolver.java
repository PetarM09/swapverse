package rs.swapverse.graph.solver;

import java.time.Duration;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import rs.swapverse.graph.Cycle;

/**
 * Exact solver A3 without external dependencies: depth-first Branch and Bound over the candidate
 * cycles, per connected component of the conflict graph.
 *
 * <p>Search: candidates are sorted by decreasing weight; at depth i the solver first tries to take
 * cycle i (if none of its owners is used yet), then to skip it. The incumbent starts as the greedy
 * solution. A node is pruned when {@code value + bound(remaining) ≤ best}; since weights are
 * integers, only strictly better solutions are searched for.
 *
 * <p>Bounds ({@link Bound}):
 *
 * <ul>
 *   <li>{@code REMAINING_WEIGHT}: sum of the weights of all remaining cycles (the prototype bound;
 *       ignores conflicts).
 *   <li>{@code OWNER_SHARE}: {@link OwnerShareBound} over the remaining cycles that are still
 *       compatible with the chosen ones. Never weaker, usually much stronger.
 * </ul>
 *
 * <p>The worst case remains exponential (the problem is NP-hard for K ≥ 3). If the budget runs out,
 * the best solution found is returned with {@code optimalityProven = false} and an upper bound from
 * the root bounds of unfinished components.
 */
public final class BranchAndBoundSolver implements PackingSolver {
    public enum Bound { REMAINING_WEIGHT, OWNER_SHARE }

    private static final int CLOCK_CHECK_INTERVAL = 1024;

    private final Bound bound;
    private final boolean decompose;

    /** Strong bound with component decomposition: the recommended configuration. */
    public BranchAndBoundSolver() {
        this(Bound.OWNER_SHARE, true);
    }

    /** Configurable variant for experiments (SW-12.3, SW-12.5). */
    public BranchAndBoundSolver(Bound bound, boolean decompose) {
        this.bound = bound;
        this.decompose = decompose;
    }

    @Override
    public String name() {
        return "bnb-" + bound.name().toLowerCase() + (decompose ? "-decomposed" : "");
    }

    @Override
    public Solution solve(List<Cycle> candidates, Budget budget) {
        long start = System.nanoTime();
        long deadline = budget.deadlineFrom(start);
        List<List<Cycle>> parts = decompose ? ConflictIndex.split(candidates) : List.of(candidates);
        List<Cycle> chosen = new ArrayList<>();
        long value = 0;
        long upper = 0;
        long nodes = 0;
        boolean proven = true;
        for (List<Cycle> part : parts) {
            Search search = new Search(part, deadline);
            search.run();
            chosen.addAll(search.bestCycles());
            value = Math.addExact(value, search.best);
            upper = Math.addExact(upper, search.timedOut ? Math.max(search.best, search.rootBound) : search.best);
            nodes += search.nodes;
            proven &= !search.timedOut;
        }
        return new Solution(name(), chosen, value, upper, proven, Duration.ofNanos(System.nanoTime() - start), nodes);
    }

    /** Search over one component. Owners are renumbered 0..n-1 so the state is a BitSet. */
    private final class Search {
        private final Cycle[] cycles;
        private final int[][] owners;
        private final long[] weights;
        private final long[] scaledShares; // weight * scale / length
        private final long scale;
        private final long[] suffixWeight;
        private final long deadline;
        private final BitSet used = new BitSet();
        private final boolean[] taken;
        private final long[] bestShare; // scratch for bound(): per owner, max share + 1, 0 = unset
        private final int[] touched;
        private boolean[] bestTaken;
        long best;
        long rootBound;
        long nodes;
        boolean timedOut;

        Search(List<Cycle> part, long deadline) {
            this.cycles = part.stream().sorted(GreedySolver.ORDER).toArray(Cycle[]::new);
            this.deadline = deadline;
            int m = cycles.length;
            Map<Integer, Integer> ownerIds = new HashMap<>();
            owners = new int[m][];
            weights = new long[m];
            scaledShares = new long[m];
            scale = OwnerShareBound.scale(part);
            for (int i = 0; i < m; i++) {
                owners[i] = cycles[i].owners().stream().mapToInt(o -> ownerIds.computeIfAbsent(o, x -> ownerIds.size())).toArray();
                weights[i] = cycles[i].weight();
                scaledShares[i] = Math.multiplyExact(weights[i], scale / cycles[i].length());
            }
            suffixWeight = new long[m + 1];
            for (int i = m - 1; i >= 0; i--) {
                suffixWeight[i] = Math.addExact(suffixWeight[i + 1], weights[i]);
            }
            taken = new boolean[m];
            bestShare = new long[ownerIds.size()];
            touched = new int[ownerIds.size()];
            initGreedyIncumbent();
            rootBound = bound(0);
        }

        private void initGreedyIncumbent() {
            BitSet greedyUsed = new BitSet();
            bestTaken = new boolean[cycles.length];
            for (int i = 0; i < cycles.length; i++) {
                if (compatible(i, greedyUsed)) {
                    bestTaken[i] = true;
                    best += weights[i];
                    for (int o : owners[i]) {
                        greedyUsed.set(o);
                    }
                }
            }
        }

        void run() {
            visit(0, 0);
        }

        private void visit(int i, long value) {
            if (timedOut) {
                return;
            }
            if (++nodes % CLOCK_CHECK_INTERVAL == 0 && System.nanoTime() - deadline > 0) {
                timedOut = true;
                return;
            }
            if (value + bound(i) <= best) {
                return;
            }
            if (i == cycles.length) {
                best = value; // strictly better, otherwise pruned above
                bestTaken = taken.clone();
                return;
            }
            if (compatible(i, used)) {
                take(i, true);
                visit(i + 1, value + weights[i]);
                take(i, false);
            }
            visit(i + 1, value);
        }

        /** Upper bound on the value obtainable from cycles i.. given the owners already used. */
        private long bound(int i) {
            if (bound == Bound.REMAINING_WEIGHT) {
                return suffixWeight[i];
            }
            int touchedCount = 0;
            for (int j = i; j < cycles.length; j++) {
                if (compatible(j, used)) {
                    for (int o : owners[j]) {
                        if (bestShare[o] == 0) {
                            touched[touchedCount++] = o;
                        }
                        bestShare[o] = Math.max(bestShare[o], scaledShares[j] + 1); // +1: 0 means "unset"
                    }
                }
            }
            long sum = 0;
            for (int t = 0; t < touchedCount; t++) {
                sum += bestShare[touched[t]] - 1;
                bestShare[touched[t]] = 0;
            }
            return sum / scale;
        }

        private boolean compatible(int i, BitSet usedOwners) {
            for (int o : owners[i]) {
                if (usedOwners.get(o)) {
                    return false;
                }
            }
            return true;
        }

        private void take(int i, boolean on) {
            taken[i] = on;
            for (int o : owners[i]) {
                used.set(o, on);
            }
        }

        List<Cycle> bestCycles() {
            List<Cycle> result = new ArrayList<>();
            for (int i = 0; i < cycles.length; i++) {
                if (bestTaken[i]) {
                    result.add(cycles[i]);
                }
            }
            return result;
        }
    }
}
