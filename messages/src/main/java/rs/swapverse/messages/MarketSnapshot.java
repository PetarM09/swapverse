package rs.swapverse.messages;

import java.util.List;
import java.util.Map;

/**
 * The whole market, for the matching service when it starts.
 *
 * @param revision every change with this revision or a lower one is already in the snapshot
 * @param parents  category to the one above it
 */
public record MarketSnapshot(long revision, Map<Long, Long> parents, List<ListingChanged> listings) {}
