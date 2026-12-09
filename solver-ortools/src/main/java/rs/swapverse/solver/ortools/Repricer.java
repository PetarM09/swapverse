package rs.swapverse.solver.ortools;

import java.util.List;
import java.util.Map;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/**
 * New cycles among owners not yet used, under the given duals (empty if there are none). Used by
 * {@link LpMaster#dive} to add columns during LP diving.
 */
@FunctionalInterface
interface Repricer {
    List<Cycle> price(Map<Integer, Double> duals, Set<Integer> usedOwners);
}
