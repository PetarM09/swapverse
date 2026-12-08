package rs.swapverse.graph.pricing;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeSet;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.Tarjan;

/**
 * Pricing problem of column generation: find cycles that would improve the current LP solution.
 *
 * <p>The LP over the known cycles gives a dual price π(u) ≥ 0 for every owner u. A cycle c improves
 * the LP iff its reduced cost W(c) − Σ_{u ∈ c} π(u) is positive. Every owner in a cycle gives exactly
 * one listing, so the reduced cost splits over edges: edge a → b gets w(a, b) − π(owner(a)), and the
 * reduced cost of a cycle is the sum over its edges.
 *
 * <p>The search is the bounded DFS of {@code BoundedCycleFinder} (canonical start, distinct owners,
 * at most K listings, inside one strongly connected component) with one addition: a path is cut as
 * soon as even the best possible continuation cannot make it positive, i.e. when
 * {@code reduced(path) + reach[edgesLeft][v] ≤ threshold}. Here {@code reach[s][v]} is the largest
 * reduced weight of any walk of 1..s edges leaving v, computed once per call by dynamic programming
 * in O(K·|E|); it ignores owners and simplicity, so it never cuts an improving cycle. The threshold starts at 0 and rises to
 * the worst kept cycle once {@code limit} cycles are kept, so only the most improving cycles are
 * searched for. Without this cut the search would enumerate all cycles, which is infeasible for
 * K up to 10.
 */
public final class PricingSearch {
    /** Cycles found, best first, and whether the search finished within its time limit. */
    public record Result(List<Cycle> cycles, boolean complete, long nodes) {}

    private static final double EPS = 1e-6;
    private static final int CLOCK_CHECK_INTERVAL = 4096;

    private final Graph g;
    private final int k;
    private final Map<Integer, Double> duals;
    private final int limit;
    private final double minReduced;
    private final long deadline;
    private final PriorityQueue<Scored> best = new PriorityQueue<>(Comparator.comparingDouble(Scored::reduced));
    private final List<Integer> path = new ArrayList<>();
    private final Set<Integer> usedOwners = new HashSet<>();
    private double[][] reach; // reach[s][index of v]
    private final Map<Integer, Integer> indexOf = new HashMap<>();
    private long nodes;

    private record Scored(Cycle cycle, double reduced) {}

    private PricingSearch(Graph g, int k, Map<Integer, Double> duals, int limit, double minReduced, Duration timeLimit) {
        this.g = g;
        this.k = k;
        this.duals = duals;
        this.limit = limit;
        this.minReduced = minReduced;
        this.deadline = System.nanoTime() + timeLimit.toNanos();
    }

    /**
     * Returns up to {@code limit} cycles with the largest positive reduced cost under {@code duals}
     * (owner → π; missing owners have π = 0). If {@code timeLimit} runs out, {@code complete} is
     * false and a missing cycle does not prove that none exists.
     */
    public static Result find(Graph g, int k, Map<Integer, Double> duals, int limit, Duration timeLimit) {
        return find(g, k, duals, limit, EPS, timeLimit);
    }

    /**
     * Like {@link #find(Graph, int, Map, int, Duration)}, but returns cycles whose reduced cost is
     * greater than {@code minReduced}, which may be negative. Used to collect every cycle that can
     * still appear in a solution better than a known one.
     */
    public static Result find(Graph g, int k, Map<Integer, Double> duals, int limit, double minReduced, Duration timeLimit) {
        if (k < 2 || limit < 1) {
            throw new IllegalArgumentException("k >= 2 and limit >= 1");
        }
        PricingSearch search = new PricingSearch(g, k, duals, limit, minReduced, timeLimit);
        boolean complete = search.run();
        List<Cycle> cycles = search.best.stream()
                .sorted(Comparator.comparingDouble(Scored::reduced).reversed())
                .map(Scored::cycle)
                .toList();
        return new Result(cycles, complete, search.nodes);
    }

    private double reduced(int from, long weight) {
        return weight - duals.getOrDefault(g.owner(from), 0.0);
    }

    private boolean run() {
        computeReach();
        boolean anyCandidate = false;
        for (double r : reach[k]) {
            anyCandidate |= r > minReduced;
        }
        if (!anyCandidate) {
            return true; // no walk of at most K edges is above the threshold, so no cycle can be
        }
        for (Set<Integer> component : Tarjan.components(g)) {
            if (component.size() < 2) {
                continue;
            }
            for (int start : new TreeSet<>(component)) {
                path.add(start);
                usedOwners.add(g.owner(start));
                boolean finished = extend(component, start, start, 0.0, 0L);
                path.clear();
                usedOwners.clear();
                if (!finished) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Returns false if the node limit was reached. */
    private boolean extend(Set<Integer> component, int start, int v, double reducedSoFar, long weightSoFar) {
        if (++nodes % CLOCK_CHECK_INTERVAL == 0 && System.nanoTime() - deadline > 0) {
            return false;
        }
        for (Graph.Edge e : g.outgoing(v)) {
            int u = e.to();
            double r = reducedSoFar + reduced(v, e.weight());
            long w = weightSoFar + e.weight();
            if (u == start) {
                if (path.size() >= 2 && r > threshold()) {
                    keep(new Cycle(path, usedOwners, w), r);
                }
                continue;
            }
            if (u <= start || path.size() >= k || !component.contains(u) || usedOwners.contains(g.owner(u))) {
                continue;
            }
            int edgesLeft = k - path.size(); // edges still possible after u, including the closing one
            if (r + reach[edgesLeft][indexOf.get(u)] <= threshold()) {
                continue;
            }
            path.add(u);
            usedOwners.add(g.owner(u));
            boolean ok = extend(component, start, u, r, w);
            path.removeLast();
            usedOwners.remove(g.owner(u));
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** reach[s][v] = max reduced weight of a walk with 1..s edges starting at v. */
    private void computeReach() {
        List<Integer> vs = g.vertices();
        for (int i = 0; i < vs.size(); i++) {
            indexOf.put(vs.get(i), i);
        }
        reach = new double[k + 1][vs.size()];
        Arrays.fill(reach[0], Double.NEGATIVE_INFINITY);
        for (int s = 1; s <= k; s++) {
            for (int i = 0; i < vs.size(); i++) {
                int v = vs.get(i);
                double bestWalk = Double.NEGATIVE_INFINITY;
                for (Graph.Edge e : g.outgoing(v)) {
                    double tail = Math.max(0.0, reach[s - 1][indexOf.get(e.to())]);
                    bestWalk = Math.max(bestWalk, reduced(v, e.weight()) + tail);
                }
                reach[s][i] = bestWalk;
            }
        }
    }

    private double threshold() {
        return best.size() < limit ? minReduced : Math.max(minReduced, best.peek().reduced());
    }

    private void keep(Cycle c, double reduced) {
        best.add(new Scored(c, reduced));
        if (best.size() > limit) {
            best.poll();
        }
    }
}
