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
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Edge;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.Tarjan;

/**
 * Pricing problem of column generation: find cycles that would improve the current LP solution.
 *
 * <p>The LP over the known cycles gives a dual price π(u) ≥ 0 for every owner u. A cycle c improves
 * the LP iff its reduced cost W(c) − Σ_{u ∈ c} π(u) is positive. Every owner in a cycle gives exactly
 * one listing, so the reduced cost splits over edges: edge a → b gets r(a, b) = w(a, b) − π(owner(a)),
 * and the reduced cost of a cycle is the sum of r over its edges.
 *
 * <p>Search: for every start listing s (the smallest listing of the cycle, as in
 * {@code BoundedCycleFinder}) a depth-first search extends simple paths over listings greater than s
 * in the same strongly connected component, with distinct owners and at most K listings. A path
 * ending in u with reduced weight r and t edges still allowed is cut when
 * {@code r + back_s[t][u] ≤ threshold}, where {@code back_s[t][u]} is the largest reduced weight of
 * any walk from u back to s with at most t edges over the allowed listings. It is computed for each
 * start by dynamic programming in O(K·|E|). It ignores owners and simplicity, so it never cuts an
 * improving cycle, but unlike a bound that only looks forward it requires the path to close.
 *
 * <p>The threshold starts at {@code minReduced} and rises to the worst kept cycle once
 * {@code limit} cycles are kept. Starts are searched in parallel; each worker keeps its own best
 * cycles, which are merged at the end.
 */
public final class PricingSearch {
    /** Cycles found, best first, and whether the search finished within its time limit. */
    public record Result(List<Cycle> cycles, boolean complete, long nodes) {}

    private static final double EPS = 1e-6;
    private static final int CLOCK_CHECK_INTERVAL = 4096;
    private static final int THREADS = Math.max(1, Runtime.getRuntime().availableProcessors());

    private record Scored(Cycle cycle, double reduced) {}

    private static final Comparator<Scored> WORST_FIRST =
            Comparator.comparingDouble(Scored::reduced).thenComparing(s -> s.cycle().canonicalKey(), Comparator.reverseOrder());

    // Compact graph: listings are renumbered 0..n-1 in ascending id order, so "greater id" = "greater index".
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

    private PricingSearch(Graph g, int k, Map<Integer, Double> duals, int limit, double minReduced, Duration timeLimit,
                          int beam) {
        this.k = k;
        this.beam = beam;
        this.limit = limit;
        this.minReduced = minReduced;
        this.deadline = System.nanoTime() + timeLimit.toNanos();
        List<Integer> vs = g.vertices();
        n = vs.size();
        ids = vs.stream().mapToInt(Integer::intValue).toArray();
        Map<Integer, Integer> indexOf = new HashMap<>();
        Map<Integer, Integer> ownerIndex = new HashMap<>();
        owner = new int[n];
        ownerIds = new int[n];
        for (int i = 0; i < n; i++) {
            indexOf.put(ids[i], i);
            ownerIds[i] = g.owner(ids[i]);
            owner[i] = ownerIndex.computeIfAbsent(g.owner(ids[i]), o -> ownerIndex.size());
        }
        component = new int[n];
        int c = 0;
        for (Set<Integer> scc : Tarjan.components(g)) {
            for (int v : scc) {
                component[indexOf.get(v)] = c;
            }
            c++;
        }
        to = new int[n][];
        reduced = new double[n][];
        weight = new long[n][];
        for (int i = 0; i < n; i++) {
            List<Edge> out = g.outgoing(ids[i]);
            double price = duals.getOrDefault(g.owner(ids[i]), 0.0);
            to[i] = new int[out.size()];
            reduced[i] = new double[out.size()];
            weight[i] = new long[out.size()];
            for (int j = 0; j < out.size(); j++) {
                to[i][j] = indexOf.get(out.get(j).to());
                weight[i][j] = out.get(j).weight();
                reduced[i][j] = weight[i][j] - price;
            }
        }
        if (beam > 0) {
            sortByReduced();
        }
        int[] indegree = new int[n];
        for (int[] next : to) {
            for (int x : next) {
                indegree[x]++;
            }
        }
        from = new int[n][];
        reducedIn = new double[n][];
        for (int i = 0; i < n; i++) {
            from[i] = new int[indegree[i]];
            reducedIn[i] = new double[indegree[i]];
            indegree[i] = 0;
        }
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < to[i].length; j++) {
                int x = to[i][j];
                from[x][indegree[x]] = i;
                reducedIn[x][indegree[x]++] = reduced[i][j];
            }
        }
    }

    /** Orders every adjacency list by reduced weight, best first (heuristic mode only). */
    private void sortByReduced() {
        for (int i = 0; i < n; i++) {
            Integer[] order = new Integer[to[i].length];
            for (int j = 0; j < order.length; j++) {
                order[j] = j;
            }
            double[] r = reduced[i];
            Arrays.sort(order, (a, b) -> Double.compare(r[b], r[a]));
            int[] t = new int[order.length];
            double[] rr = new double[order.length];
            long[] w = new long[order.length];
            for (int j = 0; j < order.length; j++) {
                t[j] = to[i][order[j]];
                rr[j] = reduced[i][order[j]];
                w[j] = weight[i][order[j]];
            }
            to[i] = t;
            reduced[i] = rr;
            weight[i] = w;
        }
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
        return new PricingSearch(g, k, duals, limit, minReduced, timeLimit, 0).run();
    }

    /**
     * Fast heuristic pricing: from every listing the path is extended only along the {@code beam}
     * best edges by reduced weight, so the search visits at most about n · beam^(K−1) paths. It
     * finds improving cycles quickly while there are many, but finding none proves nothing, so
     * {@code complete} is always false.
     */
    public static Result findGreedy(Graph g, int k, Map<Integer, Double> duals, int limit, int beam, Duration timeLimit) {
        if (k < 2 || limit < 1 || beam < 1) {
            throw new IllegalArgumentException("k >= 2, limit >= 1 and beam >= 1");
        }
        Result r = new PricingSearch(g, k, duals, limit, EPS, timeLimit, beam).run();
        return new Result(r.cycles(), false, r.nodes());
    }

    private Result run() {
        AtomicInteger nextStart = new AtomicInteger();
        List<Worker> workers = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            workers.add(new Worker(nextStart));
        }
        boolean complete = true;
        if (THREADS == 1 || n < 64) {
            complete = workers.getFirst().call();
        } else {
            ExecutorService pool = Executors.newFixedThreadPool(THREADS);
            try {
                List<Future<Boolean>> results = pool.invokeAll(workers);
                for (Future<Boolean> f : results) {
                    complete &= f.get();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                complete = false;
            } catch (ExecutionException e) {
                throw new IllegalStateException(e.getCause());
            } finally {
                pool.shutdownNow();
            }
        }
        PriorityQueue<Scored> merged = new PriorityQueue<>(WORST_FIRST);
        long nodes = 0;
        for (Worker w : workers) {
            nodes += w.nodes;
            for (Scored s : w.best) {
                merged.add(s);
                if (merged.size() > limit) {
                    merged.poll();
                }
            }
        }
        List<Cycle> cycles = merged.stream().sorted(WORST_FIRST.reversed()).map(Scored::cycle).toList();
        return new Result(cycles, complete, nodes);
    }

    /** Searches the starts handed out by a shared counter. */
    private final class Worker implements Callable<Boolean> {
        private final AtomicInteger nextStart;
        private final PriorityQueue<Scored> best = new PriorityQueue<>(WORST_FIRST);
        private final int[] path = new int[k];
        private final boolean[] ownerUsed = new boolean[n];
        private final double[][] back = beam > 0 ? null : new double[k + 1][n];
        private final double[] closing = new double[n];
        private int length;
        private int start;
        private long nodes;

        Worker(AtomicInteger nextStart) {
            this.nextStart = nextStart;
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
}
