package rs.swapverse.graph.pricing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import rs.swapverse.graph.Cycle;

/**
 * One thread of {@link PricingSearch}: searches the starts handed out by a shared counter over the
 * compact graph of the search, and keeps its own best cycles, which the search merges at the end.
 */
final class PricingWorker implements Callable<Boolean> {
    private static final int CLOCK_CHECK_INTERVAL = 4096;

    /** A cycle found and its reduced cost. */
    record Scored(Cycle cycle, double reduced) {}

    /** Lower reduced cost first: the order in which cycles are dropped. */
    static final Comparator<Scored> WORST_FIRST =
            Comparator.comparingDouble(Scored::reduced)
                    .thenComparing(s -> s.cycle().canonicalKey(), Comparator.reverseOrder());

    private final int n;
    private final int k;
    private final int[] ids;
    private final int[] owner;
    private final int[] ownerIds;
    private final int[] component;
    private final int[][] to;
    private final double[][] reduced;
    private final long[][] weight;
    private final int[][] from;
    private final double[][] reducedIn;
    private final int limit;
    private final double minReduced;
    private final long deadline;
    private final int beam;
    private final AtomicInteger nextStart;
    private final PriorityQueue<Scored> best = new PriorityQueue<>(WORST_FIRST);
    private final int[] path;
    private final boolean[] ownerUsed;
    private final double[][] back;
    private final double[] closing;
    private int length;
    private int start;
    private long nodes;

    PricingWorker(PricingSearch search, AtomicInteger nextStart) {
        this.n = search.n;
        this.k = search.k;
        this.ids = search.ids;
        this.owner = search.owner;
        this.ownerIds = search.ownerIds;
        this.component = search.component;
        this.to = search.to;
        this.reduced = search.reduced;
        this.weight = search.weight;
        this.from = search.from;
        this.reducedIn = search.reducedIn;
        this.limit = search.limit;
        this.minReduced = search.minReduced;
        this.deadline = search.deadline;
        this.beam = search.beam;
        this.nextStart = nextStart;
        this.path = new int[k];
        this.ownerUsed = new boolean[n];
        this.back = beam > 0 ? null : new double[k + 1][n];
        this.closing = new double[n];
    }

    List<Scored> best() {
        return List.copyOf(best);
    }

    long nodes() {
        return nodes;
    }

    @Override
    public Boolean call() {
        Arrays.fill(closing, Double.NaN);
        for (int s = nextStart.getAndIncrement(); s < n; s = nextStart.getAndIncrement()) {
            start = s;
            if (beam > 0) {
                path[0] = s;
                length = 1;
                ownerUsed[owner[s]] = true;
                for (int j = 0; j < from[s].length; j++) {
                    closing[from[s][j]] = reducedIn[s][j];
                }
                boolean finished = greedy(s, 0.0, 0L);
                for (int u : from[s]) {
                    closing[u] = Double.NaN;
                }
                ownerUsed[owner[s]] = false;
                if (!finished) {
                    return false;
                }
                continue;
            }
            if (!computeBack()) {
                continue; // no walk back to s can be good enough
            }
            path[0] = s;
            length = 1;
            ownerUsed[owner[s]] = true;
            boolean finished = extend(s, 0.0, 0L);
            ownerUsed[owner[s]] = false;
            if (!finished) {
                return false;
            }
        }
        return true;
    }

    private boolean allowed(int u) {
        return u > start && component[u] == component[start];
    }

    /**
     * back[t][u] = largest reduced weight of a walk from u to start with 1..t edges whose inner
     * listings are allowed. Returns false if even the best closed walk from start is not above the
     * threshold.
     */
    private boolean computeBack() {
        Arrays.fill(back[0], Double.NEGATIVE_INFINITY);
        for (int t = 1; t <= k; t++) {
            double[] prev = back[t - 1];
            double[] cur = back[t];
            for (int u = start; u < n; u++) {
                if (u != start && !allowed(u)) {
                    cur[u] = Double.NEGATIVE_INFINITY;
                    continue;
                }
                double bestWalk = prev[u];
                int[] next = to[u];
                double[] r = reduced[u];
                for (int j = 0; j < next.length; j++) {
                    int x = next[j];
                    if (x == start) {
                        bestWalk = Math.max(bestWalk, r[j]);
                    } else if (x > start && prev[x] != Double.NEGATIVE_INFINITY && component[x] == component[start]) {
                        bestWalk = Math.max(bestWalk, r[j] + prev[x]);
                    }
                }
                cur[u] = bestWalk;
            }
        }
        return back[k][start] > threshold();
    }

    /** Returns false if the time limit was reached. */
    private boolean extend(int v, double reducedSoFar, long weightSoFar) {
        if (++nodes % CLOCK_CHECK_INTERVAL == 0 && System.nanoTime() - deadline > 0) {
            return false;
        }
        int[] next = to[v];
        for (int j = 0; j < next.length; j++) {
            int u = next[j];
            double r = reducedSoFar + reduced[v][j];
            long w = weightSoFar + weight[v][j];
            if (u == start) {
                if (length >= 2 && r > threshold()) {
                    keep(w, r);
                }
                continue;
            }
            if (length >= k || !allowed(u) || ownerUsed[owner[u]]) {
                continue;
            }
            int edgesLeft = k - length; // edges still possible after u, including the closing one
            if (r + back[edgesLeft][u] <= threshold()) {
                continue;
            }
            path[length++] = u;
            ownerUsed[owner[u]] = true;
            boolean ok = extend(u, r, w);
            ownerUsed[owner[u]] = false;
            length--;
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** Heuristic mode: closes the path if possible, then follows the {@code beam} best edges. */
    private boolean greedy(int v, double reducedSoFar, long weightSoFar) {
        if (++nodes % CLOCK_CHECK_INTERVAL == 0 && System.nanoTime() - deadline > 0) {
            return false;
        }
        if (length >= 2 && !Double.isNaN(closing[v]) && reducedSoFar + closing[v] > threshold()) {
            keep(weightSoFar + closingWeight(v), reducedSoFar + closing[v]);
        }
        if (length >= k) {
            return true;
        }
        int[] next = to[v];
        int taken = 0;
        for (int j = 0; j < next.length && taken < beam; j++) {
            int u = next[j];
            if (!allowed(u) || ownerUsed[owner[u]]) {
                continue;
            }
            taken++;
            path[length++] = u;
            ownerUsed[owner[u]] = true;
            boolean ok = greedy(u, reducedSoFar + reduced[v][j], weightSoFar + weight[v][j]);
            ownerUsed[owner[u]] = false;
            length--;
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private long closingWeight(int v) {
        int[] next = to[v];
        for (int j = 0; j < next.length; j++) {
            if (next[j] == start) {
                return weight[v][j];
            }
        }
        throw new IllegalStateException("no edge back to start");
    }

    private double threshold() {
        return best.size() < limit ? minReduced : Math.max(minReduced, best.peek().reduced());
    }

    private void keep(long w, double r) {
        List<Integer> vertices = new ArrayList<>(length);
        Set<Integer> owners = new HashSet<>();
        for (int i = 0; i < length; i++) {
            vertices.add(ids[path[i]]);
            owners.add(ownerIds[path[i]]);
        }
        best.add(new Scored(new Cycle(vertices, owners, w), r));
        if (best.size() > limit) {
            best.poll();
        }
    }
}
