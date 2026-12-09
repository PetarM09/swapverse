package rs.swapverse.graph.weight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds the best offers the owner of a listing would accept, without comparing every pair of listings.
 *
 * <p>Offers are indexed by category and by a cell of a map grid (about {@value #CELL_KM} km), each
 * cell sorted by value; offers exchanged by courier are also indexed by category alone. For a
 * receiving listing b only the wanted categories (and related ones, if its owner accepts them) are visited, in person only the cells
 * within reach of b, and by courier (when b uses one) the whole country.
 *
 * <p>Candidates are ranked by: favourite first, then level, then the value difference to b, then
 * distance, then listing id. They are visited in order of increasing value difference, and the
 * search stops as soon as no remaining candidate can enter the best {@code limit}: a candidate outside
 * the {@value CompatibilityRules#EQUAL_VALUE_PERCENT}% value window can reach level 2 at most (a
 * related category never more than level 1), and its value difference is larger than that of every kept one.
 *
 * <p>The grid works in degrees and does not wrap around the antimeridian; that is enough for one
 * country.
 */
public final class CompatibilityIndex {
    /** Offers kept per listing on the platform: a person does not need more choices than this. */
    public static final int DEFAULT_LIMIT = 50;

    static final double CELL_KM = 50;
    static final double KM_PER_DEGREE = 111.2;
    private static final double CELL_DEGREES = CELL_KM / KM_PER_DEGREE;
    private static final Comparator<Offer> BY_VALUE = Comparator.comparingLong(Offer::valueMinor);

    private final Map<Integer, Integer> parentOf;
    private final Map<Integer, Set<Integer>> childrenOf = new HashMap<>();
    private final Map<Integer, Offer> byId = new HashMap<>();
    private final Map<Integer, Map<Long, Offer[]>> inPerson = new HashMap<>();
    private final Map<Integer, Offer[]> byCourier = new HashMap<>();

    public CompatibilityIndex(Collection<Offer> offers, Map<Integer, Integer> parentOf) {
        this.parentOf = Map.copyOf(parentOf);
        parentOf.forEach((child, parent) -> childrenOf.computeIfAbsent(parent, p -> new HashSet<>()).add(child));
        Map<Integer, Map<Long, List<Offer>>> cells = new HashMap<>();
        Map<Integer, List<Offer>> courier = new HashMap<>();
        for (Offer o : offers) {
            if (byId.putIfAbsent(o.listingId(), o) != null) {
                throw new IllegalArgumentException("Duplicate listing " + o.listingId());
            }
            cells.computeIfAbsent(o.categoryId(), c -> new HashMap<>())
                    .computeIfAbsent(cell(latCell(o.latitude()), lonCell(o.longitude())), k -> new ArrayList<>()).add(o);
            if (o.courier()) {
                courier.computeIfAbsent(o.categoryId(), c -> new ArrayList<>()).add(o);
            }
        }
        cells.forEach((category, byCell) -> {
            Map<Long, Offer[]> sorted = new HashMap<>();
            byCell.forEach((key, list) -> sorted.put(key, sortedByValue(list)));
            inPerson.put(category, sorted);
        });
        courier.forEach((category, list) -> byCourier.put(category, sortedByValue(list)));
    }

    /** Adds an offer to the index. Cost: one copy of its cell and courier lists. */
    public void add(Offer o) {
        if (byId.putIfAbsent(o.listingId(), o) != null) {
            throw new IllegalArgumentException("Duplicate listing " + o.listingId());
        }
        Map<Long, Offer[]> cells = inPerson.computeIfAbsent(o.categoryId(), c -> new HashMap<>());
        cells.merge(cell(latCell(o.latitude()), lonCell(o.longitude())), new Offer[] {o}, CompatibilityIndex::insert);
        if (o.courier()) {
            byCourier.merge(o.categoryId(), new Offer[] {o}, CompatibilityIndex::insert);
        }
    }

    /** Removes the offer of listing {@code listingId}; returns it, or null if it was not indexed. */
    public Offer remove(int listingId) {
        Offer o = byId.remove(listingId);
        if (o == null) {
            return null;
        }
        Map<Long, Offer[]> cells = inPerson.get(o.categoryId());
        cells.computeIfPresent(cell(latCell(o.latitude()), lonCell(o.longitude())), (k, list) -> without(list, o));
        if (o.courier()) {
            byCourier.computeIfPresent(o.categoryId(), (k, list) -> without(list, o));
        }
        return o;
    }

    public Offer offer(int listingId) {
        return byId.get(listingId);
    }

    /**
     * True if {@code a} ranks above {@code b} as an offer to {@code receiver} (same order as
     * {@link #incoming}: favourite, level, value difference, distance, listing id).
     */
    public static boolean ranksAbove(Offer a, int levelA, Offer b, int levelB, Offer receiver, Wish wish) {
        return OfferSearch.ranksAbove(a, levelA, b, levelB, receiver, wish);
    }

    /**
     * The best at most {@code limit} offers that pass the filter of {@code wish}, the wish of the owner
     * of {@code receiver}, best first.
     */
    public List<Incoming> incoming(Offer receiver, Wish wish, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit >= 1");
        }
        OfferSearch search = new OfferSearch(receiver, wish, limit, parentOf);
        for (int favourite : wish.favourites()) {
            Offer a = byId.get(favourite);
            if (a != null) {
                search.consider(a, true);
            }
        }
        Set<Integer> exact = wish.categories();
        Set<Integer> related = new HashSet<>();
        for (int c : wish.acceptRelated() ? exact : Set.<Integer>of()) {
            Integer parent = parentOf.get(c);
            if (parent != null) {
                related.addAll(childrenOf.getOrDefault(parent, Set.of()));
            }
        }
        related.removeAll(exact);
        for (int c : exact) {
            addSources(search, c, true);
        }
        for (int c : related) {
            addSources(search, c, false);
        }
        return search.run();
    }

    private void addSources(OfferSearch search, int category, boolean exact) {
        Map<Long, Offer[]> cells = inPerson.getOrDefault(category, Map.of());
        Offer b = search.receiver();
        double radius = search.wish().maxDistanceKm();
        double dLat = radius / KM_PER_DEGREE;
        int latLo = latCell(b.latitude() - dLat);
        int latHi = latCell(b.latitude() + dLat);
        double widest = Math.min(89.0, Math.max(Math.abs(b.latitude() - dLat), Math.abs(b.latitude() + dLat)));
        double dLon = radius / (KM_PER_DEGREE * Math.cos(Math.toRadians(widest)));
        boolean everywhere = !Double.isFinite(dLon) || dLon >= 180;
        int lonLo = everywhere ? Integer.MIN_VALUE : lonCell(b.longitude() - dLon);
        int lonHi = everywhere ? Integer.MAX_VALUE : lonCell(b.longitude() + dLon);
        long rangeSize = everywhere ? Long.MAX_VALUE : (long) (latHi - latLo + 1) * (lonHi - lonLo + 1);
        if (rangeSize <= cells.size()) {
            for (int la = latLo; la <= latHi; la++) {
                for (int lo = lonLo; lo <= lonHi; lo++) {
                    Offer[] list = cells.get(cell(la, lo));
                    if (list != null) {
                        search.addSource(list, exact);
                    }
                }
            }
        } else {
            cells.forEach((key, list) -> {
                int la = (int) (key >> 32);
                int lo = (int) (long) key;
                if (la >= latLo && la <= latHi && lo >= lonLo && lo <= lonHi) {
                    search.addSource(list, exact);
                }
            });
        }
        if (b.courier()) {
            Offer[] list = byCourier.get(category);
            if (list != null) {
                search.addSource(list, exact);
            }
        }
    }

    private static Offer[] sortedByValue(List<Offer> list) {
        Offer[] array = list.toArray(Offer[]::new);
        Arrays.sort(array, BY_VALUE.thenComparingInt(Offer::listingId));
        return array;
    }

    private static Offer[] insert(Offer[] list, Offer[] one) {
        Offer o = one[0];
        int at = Arrays.binarySearch(list, o, BY_VALUE.thenComparingInt(Offer::listingId));
        int pos = -at - 1;
        Offer[] out = new Offer[list.length + 1];
        System.arraycopy(list, 0, out, 0, pos);
        out[pos] = o;
        System.arraycopy(list, pos, out, pos + 1, list.length - pos);
        return out;
    }

    private static Offer[] without(Offer[] list, Offer o) {
        int at = Arrays.binarySearch(list, o, BY_VALUE.thenComparingInt(Offer::listingId));
        if (at < 0) {
            return list;
        }
        if (list.length == 1) {
            return null; // removes the entry
        }
        Offer[] out = new Offer[list.length - 1];
        System.arraycopy(list, 0, out, 0, at);
        System.arraycopy(list, at + 1, out, at, list.length - at - 1);
        return out;
    }

    static int firstAtLeast(Offer[] list, long v) {
        int lo = 0;
        int hi = list.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (list[mid].valueMinor() < v) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    static int latCell(double latitude) {
        return (int) Math.floor(latitude / CELL_DEGREES);
    }

    static int lonCell(double longitude) {
        return (int) Math.floor(longitude / CELL_DEGREES);
    }

    static long cell(int latCell, int lonCell) {
        return ((long) latCell << 32) | (lonCell & 0xffffffffL);
    }
}
