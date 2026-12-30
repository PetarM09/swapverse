package rs.swapverse.messages;

import java.util.List;
import java.util.Set;

/**
 * Listings around one listing.
 *
 * @param offers    what its owner would accept, best first
 * @param receivers whose owners would accept it
 */
public record Neighbours(List<Long> offers, Set<Long> receivers) {}
