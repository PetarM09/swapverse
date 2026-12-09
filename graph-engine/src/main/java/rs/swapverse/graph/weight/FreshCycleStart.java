package rs.swapverse.graph.weight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * The search from one fresh listing s; with {@code closingFrom}, only cycles whose last edge comes
 * into s from one of those listings (the fresh edges into s). Used by {@link FreshCycleSearch}, one
 * object per start, so starts can run in parallel.
 */
final class FreshCycleStart {
    /** A cycle found: its listings in edge order and the sum of its fit levels. */
    record Found(int[] vertices, int levels) {}

    /** Shorter cycles first, then lower sum of levels: the order in which cycles are dropped. */
    static final Comparator<Found> WORST_FIRST = Comparator
            .comparingInt((Found f) -> f.vertices().length)
            .thenComparingInt(Found::levels);

    private final MarketState market;
    private final int k;
    private final long nodeBudget;
    private final int keepAtMost;
    private final int s;
    private final Set<Integer> closingFrom;
    private final IntPredicate free;
    private final Map<Integer, Integer> distanceBack = new HashMap<>();
    /** Free listings with an edge into s, and the level of that edge. */
    private final Map<Integer, Integer> intoStart = new HashMap<>();
    private final PriorityQueue<Found> best = new PriorityQueue<>(WORST_FIRST);
    private final int[] path;
    private final Set<Integer> owners = new HashSet<>();
    private long nodes;
    private boolean complete;

    FreshCycleStart(MarketState market, int k, long nodeBudget, int keepAtMost, int s, Set<Integer> closingFrom,
            IntPredicate free) {
        this.market = market;
        this.k = k;
        this.path = new int[k];
        this.nodeBudget = nodeBudget;
        this.keepAtMost = keepAtMost;
        this.s = s;
        this.closingFrom = closingFrom;
        this.free = free;
    }

    void run() {
        for (int u : market.incoming(s)) {
            if (free.test(u) && (closingFrom == null || closingFrom.contains(u))) {
                intoStart.put(u, market.level(u, s));
            }
        }
        distancesBack();
        path[0] = s;
        owners.add(market.offer(s).ownerId());
        complete = extend(1, 0);
        distanceBack.clear(); // only the best cycles are kept until the merge
        intoStart.clear();
    }

    List<Found> best() {
        return List.copyOf(best);
    }

    long nodes() {
        return nodes;
    }

    boolean complete() {
        return complete;
    }

    /** d(v): fewest edges from v back to s, the last one into s being an allowed closing edge. */
    private void distancesBack() {
        distanceBack.put(s, 0);
        List<Integer> layer = new ArrayList<>();
        for (int u : intoStart.keySet()) {
            distanceBack.put(u, 1);
            layer.add(u);
        }
        for (int d = 2; d < k && !layer.isEmpty(); d++) {
            List<Integer> next = new ArrayList<>();
            for (int v : layer) {
                for (int u : market.incoming(v)) {
                    if (free.test(u) && !distanceBack.containsKey(u)) {
                        distanceBack.put(u, d);
                        next.add(u);
                    }
                }
            }
            layer = next;
        }
    }

    /** Returns false if the node budget ran out. */
    private boolean extend(int length, int levels) {
        if (++nodes > nodeBudget) {
            return false;
        }
        int v = path[length - 1];
        Integer closing = intoStart.get(v);
        if (length >= 2 && closing != null) {
            keep(length, levels + closing);
        }
        if (length == k) {
            return true;
        }
        Set<Integer> next = market.outgoing(v);
        if (length == k - 1) {
            // the next listing must close the cycle right after: only listings with an edge into s
            for (int b : intoStart.keySet()) {
                if (next.contains(b) && !step(length, levels, v, b)) {
                    return false;
                }
            }
            return true;
        }
        for (int b : next) {
            if (b == s) {
                continue;
            }
            Integer back = distanceBack.get(b);
            if (back != null && length + back <= k && !step(length, levels, v, b)) {
                return false;
            }
        }
        return true;
    }

    /** Extends the path from v to b if b is free and its owner is new. Returns false on budget. */
    private boolean step(int length, int levels, int v, int b) {
        if (!free.test(b)) {
            return true;
        }
        int owner = market.offer(b).ownerId();
        if (!owners.add(owner)) {
            return true;
        }
        path[length] = b;
        boolean ok = extend(length + 1, levels + market.level(v, b));
        owners.remove(owner);
        return ok;
    }

    private void keep(int length, int levels) {
        Found f = new Found(Arrays.copyOf(path, length), levels);
        if (best.size() < keepAtMost) {
            best.add(f);
        } else if (WORST_FIRST.compare(f, best.peek()) > 0) {
            best.poll();
            best.add(f);
        }
    }
}
