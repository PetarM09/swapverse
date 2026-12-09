package rs.swapverse.solver.ortools;

import com.google.ortools.linearsolver.MPConstraint;
import com.google.ortools.linearsolver.MPObjective;
import com.google.ortools.linearsolver.MPSolver;
import com.google.ortools.linearsolver.MPVariable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import rs.swapverse.graph.Cycle;

/**
 * LP relaxation of the cycle formulation for {@link ColumnGenerationSolver}, solved with GLOP;
 * columns are added in place and the LP is re-solved.
 */
final class LpMaster {
    private final MPSolver lp = MPSolver.createSolver("GLOP");
    private final MPObjective objective = lp.objective();
    private final Map<Integer, MPConstraint> byOwner = new TreeMap<>();
    private final List<MPVariable> vars = new ArrayList<>();
    private final List<Cycle> cycles = new ArrayList<>();

    LpMaster() {
        objective.setMaximization();
    }

    void add(Cycle c) {
        MPVariable x = lp.makeNumVar(0, 1, "x_" + c.canonicalKey());
        objective.setCoefficient(x, c.weight());
        for (int owner : c.owners()) {
            byOwner.computeIfAbsent(owner, o -> lp.makeConstraint(Double.NEGATIVE_INFINITY, 1, "u_" + o))
                    .setCoefficient(x, 1);
        }
        vars.add(x);
        cycles.add(c);
    }

    /**
     * LP diving: fix every cycle with x &gt; 0.5 to 1, or else the one with the largest fractional
     * x, re-solve, and repeat until the LP solution is integral or time runs out. Fixed cycles are
     * kept owner-disjoint, so the LP stays feasible. Before each step {@code repricer} may add cycles among the
     * owners not fixed yet, so the dive is not limited to the columns generated so far. Bounds
     * are restored afterwards.
     */
    List<Cycle> dive(long deadline, Repricer repricer) {
        List<Integer> fixed = new ArrayList<>();
        Set<Integer> usedOwners = new HashSet<>();
        try {
            while (System.nanoTime() < deadline) {
                solve();
                List<Cycle> priced = repricer.price(duals(), usedOwners);
                if (!priced.isEmpty()) {
                    priced.forEach(this::add);
                    solve();
                }
                double[] x = new double[vars.size()];
                for (int i = 0; i < x.length; i++) {
                    x[i] = vars.get(i).solutionValue(); // read all values before changing the model
                }
                List<Integer> above = new ArrayList<>();
                int fractional = -1;
                for (int i = 0; i < x.length; i++) {
                    if (vars.get(i).lb() >= 1 || !Collections.disjoint(usedOwners, cycles.get(i).owners())) {
                        continue;
                    }
                    if (x[i] > 0.5) {
                        above.add(i);
                    } else if (x[i] > 1e-6 && (fractional < 0 || x[i] > x[fractional])) {
                        fractional = i;
                    }
                }
                // Within LP tolerances two cycles slightly above 0.5 may still share an owner, so the
                // largest ones are fixed first and any cycle that conflicts with them is skipped.
                above.sort((a, b) -> Double.compare(x[b], x[a]));
                if (above.isEmpty()) {
                    if (fractional < 0) {
                        break; // integral
                    }
                    above.add(fractional);
                }
                for (int i : above) {
                    if (Collections.disjoint(usedOwners, cycles.get(i).owners())) {
                        vars.get(i).setLb(1);
                        fixed.add(i);
                        usedOwners.addAll(cycles.get(i).owners());
                    }
                }
            }
            List<Cycle> chosen = new ArrayList<>();
            Set<Integer> owners = new HashSet<>();
            for (int i : fixed) {
                if (Collections.disjoint(owners, cycles.get(i).owners())) {
                    owners.addAll(cycles.get(i).owners());
                    chosen.add(cycles.get(i));
                }
            }
            return chosen;
        } finally {
            fixed.forEach(i -> vars.get(i).setLb(0));
        }
    }

    double solve() {
        MPSolver.ResultStatus status = lp.solve();
        if (status != MPSolver.ResultStatus.OPTIMAL) {
            throw new IllegalStateException("LP status " + status);
        }
        return objective.value();
    }

    /** Dual price of every owner constraint, π(u) >= 0. */
    Map<Integer, Double> duals() {
        Map<Integer, Double> duals = new HashMap<>();
        byOwner.forEach((owner, constraint) -> duals.put(owner, Math.max(0, constraint.dualValue())));
        return duals;
    }

    void close() {
        lp.delete();
    }
}
