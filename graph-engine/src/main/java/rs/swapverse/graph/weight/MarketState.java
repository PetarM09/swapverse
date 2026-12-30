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
 * The live market. Listings come and go one at a time, and only the edges around them are updated
 * instead of rebuilding the graph. Every listing keeps its best {@code limit} offers.
 *
 * It also remembers what is fresh since the last round: new listings, listings released from a
 * proposal, and single new edges that appear when a receiver gets a new offer after a removal. Every
 * new cycle has to go through one of them, so a round searches only from there.
 *
 * A paused listing is off the market, with no edges, but is kept so that it can come back unchanged.
 * An offer that an owner turned down is not offered to that listing again, unless it leaves the
 * market and is added anew, e.g. because it was changed.
 */
public final class MarketState {
    /** Receivers are indexed by how far they are willing to go (in km). */
    static final double[] RADIUS_TIERS_KM = {50, 200};

    private final Map<Integer, Integer> parentOf;
    private final int limit;
    private final CompatibilityIndex index;
    private final Map<Integer, Wish> wishes = new HashMap<>();
    private final Map<Integer, List<Integer>> listingsOfOwner = new HashMap<>();
    // receiver -> its kept offers (best first) and their levels; offer -> receivers that keep it
    private final Map<Integer, int[]> inFrom = new HashMap<>();
    private final Map<Integer, byte[]> inLevel = new HashMap<>();
    private final Map<Integer, Set<Integer>> outTo = new HashMap<>();
    // receivers by wanted category and map cell, and those that accept an offer from anywhere
    private final Map<CellKey, Set<Integer>> receiversByCell = new HashMap<>();
    private final Map<AnywhereKey, Set<Integer>> receiversAnywhere = new HashMap<>();
    // listing, on the market or not -> receivers that have it among their favourites
    private final Map<Integer, Set<Integer>> favouriteOf = new HashMap<>();
    private final Set<Integer> fresh = new LinkedHashSet<>();
    // receiver -> offers that newly became one of its best
    private final Map<Integer, Set<Integer>> freshEdges = new LinkedHashMap<>();
    private final Map<Integer, Paused> paused = new HashMap<>();
    // offer -> receivers, paused ones too, that turned it down
    private final Map<Integer, Set<Integer>> declinedBy = new HashMap<>();

    private record Paused(Offer offer, Wish wish) {}

    private record CellKey(int category, boolean parent, int tier, long cell) {}

    private record AnywhereKey(int category, boolean parent, boolean courierOnly) {}

    public MarketState(Map<Integer, Integer> parentOf, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit >= 1");
        }
        this.parentOf = Map.copyOf(parentOf);
        this.limit = limit;
        this.index = new CompatibilityIndex(List.of(), parentOf);
    }

    /** Builds the market from a snapshot in parallel, as on startup. Nothing is fresh afterwards. */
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
            wish.declined().forEach(a -> update(state.declinedBy, a, o.listingId(), true));
            state.outTo.put(o.listingId(), new HashSet<>());
        }
        List<List<Incoming>> incoming = offers.parallelStream()
                .map(b -> state.index.incoming(b, wishByListing.get(b.listingId()), limit))
                .toList();
        for (int i = 0; i < offers.size(); i++) {
            state.setIncoming(offers.get(i).listingId(), incoming.get(i));
        }
        return state;
    }

    public void add(Offer x, Wish wish) {
        if (wishes.containsKey(x.listingId()) || paused.containsKey(x.listingId())) {
            throw new IllegalArgumentException("Listing " + x.listingId() + " is already on the market or paused");
        }
        index.add(x);
        wishes.put(x.listingId(), wish);
        listingsOfOwner.computeIfAbsent(x.ownerId(), o -> new ArrayList<>()).add(x.listingId());
        indexReceiver(x, wish, true);
        wish.declined().forEach(a -> update(declinedBy, a, x.listingId(), true));
        outTo.put(x.listingId(), new HashSet<>());
        setIncoming(x.listingId(), index.incoming(x, wish, limit));
        fresh.add(x.listingId());
        for (int b : candidateReceivers(x)) {
            if (b != x.listingId()) {
                offerTo(x, b);
            }
        }
    }

    /** Removes a listing, paused or not; receivers that had it as an offer get a replacement. */
    public void remove(int listingId) {
        Paused p = paused.remove(listingId);
        Wish wish = p != null ? p.wish() : wishes.get(listingId);
        if (p == null) {
            detach(listingId);
        }
        wish.declined().forEach(a -> update(declinedBy, a, listingId, false));
        Set<Integer> receivers = declinedBy.remove(listingId);
        if (receivers != null) {
            for (int b : receivers) {
                wishes.computeIfPresent(b, (id, w) -> w.withoutDeclined(listingId));
                paused.computeIfPresent(b, (id, q) -> new Paused(q.offer(), q.wish().withoutDeclined(listingId)));
            }
        }
    }

    /** The owner of {@code receiver} turned {@code offer} down; the next best offer takes its place. */
    public void decline(int offer, int receiver) {
        if (!wishes.containsKey(offer) || !wishes.containsKey(receiver)) {
            throw new IllegalArgumentException("Listing " + offer + " or " + receiver + " is not on the market");
        }
        boolean offered = level(offer, receiver) > 0;
        wishes.computeIfPresent(receiver, (id, w) -> w.withDeclined(offer));
        update(declinedBy, offer, receiver, true);
        if (offered) {
            refill(receiver);
        }
    }

    /** Takes a listing off the market like {@link #remove}, but keeps it for {@link #resume}. */
    public void pause(int listingId) {
        Wish wish = wishes.get(listingId);
        if (wish == null) {
            throw new IllegalArgumentException("Listing " + listingId + " is not on the market");
        }
        paused.put(listingId, new Paused(detach(listingId), wish));
    }

    /** Brings a paused listing back unchanged, as fresh, so the next search looks at it again. */
    public void resume(int listingId) {
        Paused p = paused.remove(listingId);
        if (p == null) {
            throw new IllegalArgumentException("Listing " + listingId + " is not paused");
        }
        add(p.offer(), p.wish());
    }

    public boolean isPaused(int listingId) {
        return paused.containsKey(listingId);
    }

    public void markFresh(int listingId) {
        if (wishes.containsKey(listingId)) {
            fresh.add(listingId);
        }
    }

    /** True if something changed since the last {@link #drainFresh}, so a search may find new cycles. */
    public boolean hasFresh() {
        return !fresh.isEmpty() || !freshEdges.isEmpty();
    }

    /** Returns what is fresh since the last call and clears it. */
    public FreshChanges drainFresh() {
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
        return new FreshChanges(listings, edges);
    }

    public boolean contains(int listingId) {
        return wishes.containsKey(listingId);
    }

    public int listingCount() {
        return wishes.size();
    }

    public Set<Integer> listings() {
        return Collections.unmodifiableSet(wishes.keySet());
    }

    public Offer offer(int listingId) {
        return index.offer(listingId);
    }

    public List<Integer> listingsOf(int ownerId) {
        return Collections.unmodifiableList(listingsOfOwner.getOrDefault(ownerId, List.of()));
    }

    /** Offers the owner of {@code receiver} accepts, best first. */
    public int[] incoming(int receiver) {
        return inFrom.get(receiver).clone();
    }

    /** The best {@code max} offers for {@code receiver}, best first. It need not be on the market, e.g. a draft. */
    public List<Incoming> offersFor(Offer receiver, Wish wish, int max) {
        return index.incoming(receiver, wish, max);
    }

    /**
     * Listings whose owners would accept {@code offer}, also those that keep better ones. The offer need
     * not be on the market.
     */
    public Set<Integer> receiversOf(Offer offer) {
        Set<Integer> receivers = candidateReceivers(offer);
        receivers.removeIf(b -> CompatibilityRules.level(offer, index.offer(b), wishes.get(b), parentOf).isEmpty());
        return receivers;
    }

    /** Fit level of {@code from} for {@code receiver}, or 0 if there is no edge. */
    public int level(int from, int receiver) {
        int[] f = inFrom.get(receiver);
        for (int i = 0; i < f.length; i++) {
            if (f[i] == from) {
                return inLevel.get(receiver)[i];
            }
        }
        return 0;
    }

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

    private Offer detach(int listingId) {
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
        outTo.remove(listingId).forEach(this::refill);
        return x;
    }

    /** Looks up the best offers of {@code b} again; those it did not have before are fresh edges. */
    private void refill(int b) {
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

    private void setIncoming(int b, List<Incoming> best) {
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

    private Set<Integer> candidateReceivers(Offer x) {
        Set<Integer> out = new HashSet<>(favouriteOf.getOrDefault(x.listingId(), Set.of()));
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
        wish.favourites().forEach(a -> update(favouriteOf, a, b.listingId(), add));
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
