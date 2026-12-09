package rs.swapverse.solver.ortools;

import java.util.List;
import java.util.Map;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/** Gives new cycles among the owners not used yet, during {@link LpMaster#dive}. */
@FunctionalInterface
interface Repricer {
    List<Cycle> price(Map<Integer, Double> duals, Set<Integer> usedOwners);
}
