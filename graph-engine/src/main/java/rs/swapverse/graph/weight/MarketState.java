package rs.swapverse.graph.weight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The live market: listings come and go one at a time, and the compatibility edges are updated
 * locally instead of being rebuilt.
 *
 * <p>Every listing keeps the best {@code limit} offers its owner accepts (its incoming edges), exactly
 * as {@link MarketGraph#build} would choose them from the current listings:
 *
 * <ul>
 *   <li><b>New listing x.</b> Its own incoming edges come from the {@link CompatibilityIndex}. For its
 *       outgoing edges, the listings whose owners might accept x are found in a second index (by wanted
 *       category and map cell, or by courier); x enters a receiver's best offers if there is room or it
 *       ranks above the worst one, which then drops out. Nothing outside the old best offers can enter,
 *       so the result equals a rebuild.
 *   <li><b>Removed listing x.</b> Every receiver that kept x gets its best offers recomputed from the
 *       index, which may bring in an offer that was just outside them before.
 * </ul>
 *
 * <p>The state also tracks what is <b>fresh</b> since the last round: new listings (with all their
 * edges), listings marked fresh again (for example released from a proposal), and single new edges
 * that came in when a receiver was refilled. A cycle that was not possible before must use a new
 * edge, and every new edge either touches a fresh listing or is a fresh edge, so searching from them
 * only finds every new cycle. Refills are frequent (every removal refills up to {@code limit}
 * receivers), which is why they are tracked as edges: a search through one edge is far cheaper than
 * one through a whole listing.
 */
public final class MarketState {
    /**
     * In-person receivers are indexed in tiers by their radius: a new offer scans the cells within
     * each tier's bound only for the receivers of that tier. Radii above the last bound are treated as
     * reachable from anywhere.
     */
    static final double[] RADIUS_TIERS_KM = {50, 200};

    private final Map<Integer, Integer> parentOf;
    private final int limit;
    private final CompatibilityIndex index;
    private final Map<Integer, Wish> wishes = new HashMap<>();
    private final Map<Integer, List<Integer>> listingsOfOwner = new HashMap<>();
    /** Receiver → its kept offers, best first: listing ids and levels. */
    private final Map<Integer, int[]> inFrom = new HashMap<>();
    private final Map<Integer, byte[]> inLevel = new HashMap<>();
    /** Offer → receivers that keep it. */
    private final Map<Integer, Set<Integer>> outTo = new HashMap<>();
    /** Receivers by wanted category key and cell, and those reachable from anywhere. */
    private final Map<CellKey, Set<Integer>> receiversByCell = new HashMap<>();
    private final Map<AnywhereKey, Set<Integer>> receiversAnywhere = new HashMap<>();

    /** A wanted category (or, with {@code parent}, the parent of one) in one map cell. */
    private record CellKey(int category, boolean parent, int tier, long cell) {}

    /** A wanted category reachable from anywhere: in person with a wide radius, or by courier only. */
    private record AnywhereKey(int category, boolean parent, boolean courierOnly) {}
    private final Set<Integer> fresh = new LinkedHashSet<>();
    /** Receiver → offers that newly entered its best offers by a refill. */
    private final Map<Integer, Set<Integer>> freshEdges = new LinkedHashMap<>();

    /** What changed since the last round: whole listings, and single edges (receiver → new offers). */
    public record Fresh(Set<Integer> listings, Map<Integer, Set<Integer>> edges) {
        public Fresh {
            listings = Collections.unmodifiableSet(listings);
            edges = Collections.unmodifiableMap(edges);
        }

        public boolean isEmpty() {
            return listings.isEmpty() && edges.isEmpty();
        }
    }

    public MarketState(Map<Integer, Integer> parentOf, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit >= 1");
        }
        this.parentOf = Map.copyOf(parentOf);
        this.limit = limit;
        this.index = new CompatibilityIndex(List.of(), parentOf);
    }

    /**
     * The market of a snapshot, built in bulk (in parallel), as when the service starts. Equal to
     * adding the listings one by one, but much faster. No listing is fresh afterwards.
     */
    public static MarketState build(List<Offer> offers, Map<Integer, Wish> wishByListing, Map<Integer, Integer> parentOf,
                                    int limit) {
        MarketState state = new MarketState(parentOf, limit);
        for (Offer o : offers) {
            Wish wish = wishByListing.get(o.listingId());
            if (wish == null) {
                throw new IllegalArgumentException("No wish for listing " + o.listingId());
            }
            state.index.add(o);
            state.wishes.put(o.listingId(), wish);
            state.listingsOfOwner.computeIfAbsent(o.ownerId(), x -> new ArrayList<>()).add(o.listingId());
            state.indexReceiver(o, wish, true);
            state.outTo.put(o.listingId(), new HashSet<>());
        }
        List<List<CompatibilityIndex.Incoming>> incoming = offers.parallelStream()
                .map(b -> state.index.incoming(b, wishByListing.get(b.listingId()), limit))
                .toList();
        for (int i = 0; i < offers.size(); i++) {
            state.setIncoming(offers.get(i).listingId(), incoming.get(i));
        }
        return state;
    }

    /** Adds a listing with the wish of its owner and updates the edges around it. */
    public void add(Offer x, Wish wish) {
        index.add(x);
        wishes.put(x.listingId(), wish);
        listingsOfOwner.computeIfAbsent(x.ownerId(), o -> new ArrayList<>()).add(x.listingId());
        indexReceiver(x, wish, true);
        outTo.put(x.listingId(), new HashSet<>());
        setIncoming(x.listingId(), index.incoming(x, wish, limit));
        fresh.add(x.listingId());
        for (int b : candidateReceivers(x)) {
            if (b != x.listingId()) {
                offerTo(x, b);
            }
        }
    }

    /** Removes a listing (traded, withdrawn or expired); receivers that kept it are refilled. */
    public void remove(int listingId) {
        Offer x = index.remove(listingId);
        if (x == null) {
            throw new IllegalArgumentException("Unknown listing " + listingId);
        }
        Wish wish = wishes.remove(listingId);
        List<Integer> siblings = listingsOfOwner.get(x.ownerId());
        siblings.remove(Integer.valueOf(listingId));
        if (siblings.isEmpty()) {
            listingsOfOwner.remove(x.ownerId());
        }
        indexReceiver(x, wish, false);
        for (int a : inFrom.remove(listingId)) {
            outTo.get(a).remove(listingId);
        }
        inLevel.remove(listingId);
        fresh.remove(listingId);
        freshEdges.remove(listingId);
        for (int b : outTo.remove(listingId)) {
            Set<Integer> before = new HashSet<>();
            for (int a : inFrom.get(b)) {
                before.add(a);
            }
            setIncoming(b, index.incoming(index.offer(b), wishes.get(b), limit));
            for (int a : inFrom.get(b)) {
                if (!before.contains(a)) {
                    freshEdges.computeIfAbsent(b, r -> new LinkedHashSet<>()).add(a);
                }
            }
        }
    }

    /** Marks a listing fresh, for example when a proposal it was in falls through. */
    public void markFresh(int listingId) {
        if (wishes.containsKey(listingId)) {
            fresh.add(listingId);
        }
    }

    /** Returns what is fresh since the last call and forgets it. */
    public Fresh drainFresh() {
        Set<Integer> listings = new LinkedHashSet<>(fresh);
        Map<Integer, Set<Integer>> edges = new LinkedHashMap<>();
        freshEdges.forEach((b, froms) -> {
            if (listings.contains(b) || !wishes.containsKey(b)) {
                return; // covered by the whole listing, or gone
            }
            Set<Integer> live = new LinkedHashSet<>();
            for (int a : froms) {
                if (!listings.contains(a) && level(a, b) > 0) {
                    live.add(a);
                }
            }
            if (!live.isEmpty()) {
                edges.put(b, live);
            }
        });
        fresh.clear();
        freshEdges.clear();
        return new Fresh(listings, edges);
    }

    public boolean contains(int listingId) {
        return wishes.containsKey(listingId);
    }

    public int listingCount() {
        return wishes.size();
    }

    /** Ids of all listings on the market. */
    public Set<Integer> listings() {
        return Collections.unmodifiableSet(wishes.keySet());
    }

    public Offer offer(int listingId) {
        return index.offer(listingId);
    }

    public List<Integer> listingsOf(int ownerId) {
        return Collections.unmodifiableList(listingsOfOwner.getOrDefault(ownerId, List.of()));
    }

    /** Listings whose offers the owner of {@code receiver} accepts, best first. */
    public int[] incoming(int receiver) {
        return inFrom.get(receiver).clone();
    }

    /** Fit level of offer {@code from} for {@code receiver}, or 0 if there is no such edge. */
    public int level(int from, int receiver) {
        int[] f = inFrom.get(receiver);
        for (int i = 0; i < f.length; i++) {
            if (f[i] == from) {
                return inLevel.get(receiver)[i];
            }
        }
        return 0;
    }

    /** Listings whose owners accept {@code offer}. */
    public Set<Integer> outgoing(int offer) {
        return Collections.unmodifiableSet(outTo.get(offer));
    }

    public long edgeCount() {
        long e = 0;
        for (int[] f : inFrom.values()) {
            e += f.length;
        }
        return e;
    }

    /** x enters the best offers of b if there is room or it ranks above the worst one. */
    private void offerTo(Offer x, int b) {
        Offer receiver = index.offer(b);
        Wish wish = wishes.get(b);
        int level = CompatibilityRules.level(x, receiver, wish, parentOf).orElse(0);
        if (level == 0) {
            return;
        }
        int[] from = inFrom.get(b);
        byte[] levels = inLevel.get(b);
        if (from.length == limit
                && CompatibilityIndex.ranksAbove(index.offer(from[limit - 1]), levels[limit - 1], x, level, receiver, wish)) {
            return; // most receivers: x does not beat the worst kept offer
        }
        int pos = 0;
        while (pos < from.length
                && CompatibilityIndex.ranksAbove(index.offer(from[pos]), levels[pos], x, level, receiver, wish)) {
            pos++;
        }
        if (pos >= limit) {
            return;
        }
        int size = Math.min(from.length + 1, limit);
        int[] newFrom = new int[size];
        byte[] newLevels = new byte[size];
        System.arraycopy(from, 0, newFrom, 0, pos);
        System.arraycopy(levels, 0, newLevels, 0, pos);
        newFrom[pos] = x.listingId();
        newLevels[pos] = (byte) level;
        System.arraycopy(from, pos, newFrom, pos + 1, size - pos - 1);
        System.arraycopy(levels, pos, newLevels, pos + 1, size - pos - 1);
        if (from.length == limit) {
            outTo.get(from[limit - 1]).remove(b); // the worst one drops out
        }
        inFrom.put(b, newFrom);
        inLevel.put(b, newLevels);
        outTo.get(x.listingId()).add(b); // a cycle over the new edge x -> b contains x, which is fresh
    }

    private void setIncoming(int b, List<CompatibilityIndex.Incoming> best) {
        int[] old = inFrom.get(b);
        if (old != null) {
            for (int a : old) {
                Set<Integer> receivers = outTo.get(a);
                if (receivers != null) { // null for the listing being removed
                    receivers.remove(b);
                }
            }
        }
        int[] from = new int[best.size()];
        byte[] levels = new byte[best.size()];
        for (int i = 0; i < from.length; i++) {
            from[i] = best.get(i).from();
            levels[i] = (byte) best.get(i).level();
            outTo.get(from[i]).add(b);
        }
        inFrom.put(b, from);
        inLevel.put(b, levels);
    }

    /** Receivers whose wish may accept x: wanted or related category, and reachable. */
    private Set<Integer> candidateReceivers(Offer x) {
        Set<Integer> out = new HashSet<>();
        Integer parent = parentOf.get(x.categoryId());
        for (int k = 0; k < 2; k++) {
            boolean viaParent = k == 1;
            if (viaParent && parent == null) {
                continue;
            }
            int category = viaParent ? parent : x.categoryId();
            for (int tier = 0; tier < RADIUS_TIERS_KM.length; tier++) {
                double radius = RADIUS_TIERS_KM[tier];
                double dLat = radius / CompatibilityIndex.KM_PER_DEGREE;
                double widest = Math.min(89.0, Math.max(Math.abs(x.latitude() - dLat), Math.abs(x.latitude() + dLat)));
                double dLon = radius / (CompatibilityIndex.KM_PER_DEGREE * Math.cos(Math.toRadians(widest)));
                int latHi = CompatibilityIndex.latCell(x.latitude() + dLat);
                int lonLo = CompatibilityIndex.lonCell(x.longitude() - dLon);
                int lonHi = CompatibilityIndex.lonCell(x.longitude() + dLon);
                for (int la = CompatibilityIndex.latCell(x.latitude() - dLat); la <= latHi; la++) {
                    for (int lo = lonLo; lo <= lonHi; lo++) {
                        Set<Integer> found = receiversByCell.get(new CellKey(category, viaParent, tier, CompatibilityIndex.cell(la, lo)));
                        if (found != null) {
                            out.addAll(found);
                        }
                    }
                }
            }
            out.addAll(receiversAnywhere.getOrDefault(new AnywhereKey(category, viaParent, false), Set.of()));
            if (x.courier()) {
                out.addAll(receiversAnywhere.getOrDefault(new AnywhereKey(category, viaParent, true), Set.of()));
            }
        }
        return out;
    }

    private void indexReceiver(Offer b, Wish wish, boolean add) {
        Set<Integer> exact = new HashSet<>(wish.categories());
        Set<Integer> parents = new HashSet<>();
        for (int c : wish.acceptRelated() ? wish.categories() : Set.<Integer>of()) {
            Integer parent = parentOf.get(c);
            if (parent != null) {
                parents.add(parent);
            }
        }
        int tier = 0;
        while (tier < RADIUS_TIERS_KM.length && !(wish.maxDistanceKm() <= RADIUS_TIERS_KM[tier])) {
            tier++;
        }
        boolean wide = tier == RADIUS_TIERS_KM.length;
        long cell = CompatibilityIndex.cell(CompatibilityIndex.latCell(b.latitude()), CompatibilityIndex.lonCell(b.longitude()));
        for (int k = 0; k < 2; k++) {
            boolean viaParent = k == 1;
            for (int category : viaParent ? parents : exact) {
                if (wide) {
                    update(receiversAnywhere, new AnywhereKey(category, viaParent, false), b.listingId(), add);
                } else {
                    update(receiversByCell, new CellKey(category, viaParent, tier, cell), b.listingId(), add);
                    if (b.courier()) {
                        update(receiversAnywhere, new AnywhereKey(category, viaParent, true), b.listingId(), add);
                    }
                }
            }
        }
    }

    private static <K> void update(Map<K, Set<Integer>> map, K key, int id, boolean add) {
        if (add) {
            map.computeIfAbsent(key, k -> new HashSet<>()).add(id);
        } else {
            Set<Integer> set = map.get(key);
            if (set != null && set.remove(id) && set.isEmpty()) {
                map.remove(key);
            }
        }
    }
}
