package rs.swapverse.graph.weight;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/** What changed since the last round: new listings, and new edges (receiver -> new offers). */
public record FreshChanges(Set<Integer> listings, Map<Integer, Set<Integer>> edges) {
    public FreshChanges {
        listings = Collections.unmodifiableSet(listings);
        edges = Collections.unmodifiableMap(edges);
    }

    public boolean isEmpty() {
        return listings.isEmpty() && edges.isEmpty();
    }
}
