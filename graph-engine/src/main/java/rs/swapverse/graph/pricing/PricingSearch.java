package rs.swapverse.graph.pricing;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import rs.swapverse.graph.Cycle;
import rs.swapverse.graph.Edge;
import rs.swapverse.graph.Graph;
import rs.swapverse.graph.Tarjan;
import rs.swapverse.graph.pricing.PricingWorker.Scored;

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

    private static final double EPS = 1e-6;
    private static final int THREADS = Math.max(1, Runtime.getRuntime().availableProcessors());

    // Compact graph: listings are renumbered 0..n-1 in ascending id order, so "greater id" = "greater index".
    final int n;
    final int k;
    final int[] ids;
    final int[] owner;
    final int[] ownerIds;
    final int[] component;
    final int[][] to;
    final double[][] reduced;
    final long[][] weight;
    final int[][] from;
    final double[][] reducedIn;
    final int limit;
    final double minReduced;
    final long deadline;
    final int beam;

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
    public static PricingResult find(Graph g, int k, Map<Integer, Double> duals, int limit, Duration timeLimit) {
        return find(g, k, duals, limit, EPS, timeLimit);
    }

    /**
     * Like {@link #find(Graph, int, Map, int, Duration)}, but returns cycles whose reduced cost is
     * greater than {@code minReduced}, which may be negative. Used to collect every cycle that can
     * still appear in a solution better than a known one.
     */
    public static PricingResult find(Graph g, int k, Map<Integer, Double> duals, int limit, double minReduced, Duration timeLimit) {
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
    public static PricingResult findGreedy(Graph g, int k, Map<Integer, Double> duals, int limit, int beam, Duration timeLimit) {
        if (k < 2 || limit < 1 || beam < 1) {
            throw new IllegalArgumentException("k >= 2, limit >= 1 and beam >= 1");
        }
        PricingResult r = new PricingSearch(g, k, duals, limit, EPS, timeLimit, beam).run();
        return new PricingResult(r.cycles(), false, r.nodes());
    }

    private PricingResult run() {
        AtomicInteger nextStart = new AtomicInteger();
        List<PricingWorker> workers = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            workers.add(new PricingWorker(this, nextStart));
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
        PriorityQueue<Scored> merged = new PriorityQueue<>(PricingWorker.WORST_FIRST);
        long nodes = 0;
        for (PricingWorker w : workers) {
            nodes += w.nodes();
            for (Scored s : w.best()) {
                merged.add(s);
                if (merged.size() > limit) {
                    merged.poll();
                }
            }
        }
        List<Cycle> cycles = merged.stream().sorted(PricingWorker.WORST_FIRST.reversed()).map(Scored::cycle).toList();
        return new PricingResult(cycles, complete, nodes);
    }
}
