package rs.swapverse.graph.weight;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * What changed on the {@link MarketState} since the last round: whole listings, and single edges
 * (receiver → new offers).
 */
public record FreshChanges(Set<Integer> listings, Map<Integer, Set<Integer>> edges) {
    public FreshChanges {
        listings = Collections.unmodifiableSet(listings);
        edges = Collections.unmodifiableMap(edges);
    }

    public boolean isEmpty() {
        return listings.isEmpty() && edges.isEmpty();
    }
}
