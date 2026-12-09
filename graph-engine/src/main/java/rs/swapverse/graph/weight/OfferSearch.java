package rs.swapverse.graph.weight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * One query of {@link CompatibilityIndex#incoming}: a best-first merge of the value-sorted sources
 * around the receiver's value, keeping the best {@code limit} offers.
 */
final class OfferSearch {
    record Candidate(Offer offer, int level, long delta, double distance, boolean favourite) {}

    /** Next offer of a source in one direction; {@code step} is +1 (more valuable) or −1. */
    private record Front(Offer[] list, int index, int step, boolean exact, long delta) {}

    static final Comparator<Candidate> BETTER_FIRST = Comparator
            .comparing(Candidate::favourite).reversed()
            .thenComparing(Comparator.comparingInt(Candidate::level).reversed())
            .thenComparingLong(Candidate::delta)
            .thenComparingDouble(Candidate::distance)
            .thenComparingInt(c -> c.offer().listingId());

    private final Offer receiver;
    private final Wish wish;
    private final int limit;
    private final Map<Integer, Integer> parentOf;
    private final long value;
    private final PriorityQueue<Candidate> kept = new PriorityQueue<>(BETTER_FIRST.reversed());
    private final PriorityQueue<Front> fronts = new PriorityQueue<>(Comparator.comparingLong(Front::delta));
    private final Set<Integer> seen = new HashSet<>();
    private boolean anyExact;

    OfferSearch(Offer receiver, Wish wish, int limit, Map<Integer, Integer> parentOf) {
        this.receiver = receiver;
        this.wish = wish;
        this.limit = limit;
        this.parentOf = parentOf;
        this.value = receiver.valueMinor();
    }

    /** Same order as {@link CompatibilityIndex#ranksAbove}. */
    static boolean ranksAbove(Offer a, int levelA, Offer b, int levelB, Offer receiver, Wish wish) {
        return BETTER_FIRST.compare(candidate(a, levelA, receiver, wish), candidate(b, levelB, receiver, wish)) < 0;
    }

    private static Candidate candidate(Offer a, int level, Offer receiver, Wish wish) {
        return new Candidate(a, level, Math.abs(a.valueMinor() - receiver.valueMinor()),
                CompatibilityRules.distanceKm(a, receiver), wish.favourites().contains(a.listingId()));
    }

    Offer receiver() {
        return receiver;
    }

    Wish wish() {
        return wish;
    }

    void addSource(Offer[] list, boolean exact) {
        anyExact |= exact;
        int at = CompatibilityIndex.firstAtLeast(list, value);
        push(list, at - 1, -1, exact);
        push(list, at, +1, exact);
    }

    private void push(Offer[] list, int index, int step, boolean exact) {
        if (index < 0 || index >= list.length) {
            return;
        }
        long v = list[index].valueMinor();
        if (step > 0 && v - value > wish.maxCashMinor()) {
            return; // sorted by value: every further offer needs even more cash
        }
        fronts.add(new Front(list, index, step, exact, Math.abs(v - value)));
    }

    List<Incoming> run() {
        while (!fronts.isEmpty()) {
            Front f = fronts.poll();
            if (kept.size() >= limit && cannotEnter(f.delta())) {
                break;
            }
            consider(f.list()[f.index()], false);
            push(f.list(), f.index() + f.step(), f.step(), f.exact());
        }
        List<Candidate> best = new ArrayList<>(kept);
        best.sort(BETTER_FIRST);
        return best.stream().map(c -> new Incoming(c.offer().listingId(), c.level())).toList();
    }

    void consider(Offer a, boolean favourite) {
        if (!seen.add(a.listingId())) {
            return;
        }
        CompatibilityRules.level(a, receiver, wish, parentOf).ifPresent(level -> {
            kept.add(new Candidate(a, level, Math.abs(a.valueMinor() - value),
                    CompatibilityRules.distanceKm(a, receiver), favourite));
            if (kept.size() > limit) {
                kept.poll();
            }
        });
    }

    /** True if no offer with a value difference of at least {@code delta} can beat the worst kept one. */
    private boolean cannotEnter(long delta) {
        boolean inWindow = delta * (100 - CompatibilityRules.EQUAL_VALUE_PERCENT)
                <= value * CompatibilityRules.EQUAL_VALUE_PERCENT;
        int bestLevel = anyExact ? 3 - (inWindow ? 0 : 1) : 1;
        Candidate worst = kept.peek();
        return worst.favourite() || worst.level() > bestLevel || (worst.level() == bestLevel && worst.delta() < delta);
    }
}
