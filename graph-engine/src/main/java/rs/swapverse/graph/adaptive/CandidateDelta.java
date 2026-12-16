package rs.swapverse.graph.adaptive;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/** Cycles that appeared and disappeared in one change of a {@link CandidatePool}. */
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

    public Set<String> touchedKeys() {
        Set<String> keys = new HashSet<>();
        added.forEach(c -> keys.add(c.canonicalKey()));
        removed.forEach(c -> keys.add(c.canonicalKey()));
        return keys;
    }
}
