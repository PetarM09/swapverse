package rs.swapverse.graph.adaptive;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/** Cycles of a {@link CandidatePool} that appeared and disappeared in one change. */
public record CandidateDelta(List<Cycle> added, List<Cycle> removed) {
    public CandidateDelta {
        added = List.copyOf(added);
        removed = List.copyOf(removed);
    }

    public static CandidateDelta none() {
        return new CandidateDelta(List.of(), List.of());
    }

    public boolean isEmpty() {
        return added.isEmpty() && removed.isEmpty();
    }

    /** Canonical keys of all cycles touched by this change. */
    public Set<String> touchedKeys() {
        Set<String> keys = new HashSet<>();
        added.forEach(c -> keys.add(c.canonicalKey()));
        removed.forEach(c -> keys.add(c.canonicalKey()));
        return keys;
    }
}
