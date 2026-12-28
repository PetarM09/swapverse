package rs.swapverse.solver.ortools;

import com.google.ortools.linearsolver.MPConstraint;
import com.google.ortools.linearsolver.MPObjective;
import com.google.ortools.linearsolver.MPSolver;
import com.google.ortools.linearsolver.MPSolverParameters;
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

/** The LP relaxation for {@link ColumnGenerationSolver} (GLOP); cycles are added as new columns. */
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
     * LP diving: fix the cycles with x above 0.5 (or the largest fractional one), solve again, and repeat
     * until the solution is whole or time runs out. Fixed cycles never share an owner, otherwise the LP
     * becomes infeasible. Before each step new cycles may be priced in. Bounds are reset at the end.
     * If the LP cannot be solved, the cycles fixed so far are returned.
     */
    List<Cycle> dive(long deadline, Repricer repricer) {
        List<Integer> fixed = new ArrayList<>();
        Set<Integer> usedOwners = new HashSet<>();
        try {
            while (solve(deadline)) {
                List<Cycle> priced = repricer.price(duals(), usedOwners);
                if (!priced.isEmpty()) {
                    priced.forEach(this::add);
                    if (!solve(deadline)) {
                        break;
                    }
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

    /**
     * True if the LP is solved, false if time ran out or GLOP gave up. GLOP sometimes stops for numerical
     * reasons, so it gets a second try from scratch with the dual simplex.
     */
    boolean solve(long deadline) {
        if (solveOnce(deadline, new MPSolverParameters())) {
            return true;
        }
        lp.reset();
        MPSolverParameters dual = new MPSolverParameters();
        dual.setIntegerParam(MPSolverParameters.IntegerParam.LP_ALGORITHM,
                MPSolverParameters.LpAlgorithmValues.DUAL.swigValue());
        return solveOnce(deadline, dual);
    }

    private boolean solveOnce(long deadline, MPSolverParameters parameters) {
        long millis = (deadline - System.nanoTime()) / 1_000_000;
        if (millis <= 0) {
            return false;
        }
        lp.setTimeLimit(millis);
        return lp.solve(parameters) == MPSolver.ResultStatus.OPTIMAL;
    }

    /** Value of the last solved LP. */
    double value() {
        return objective.value();
    }

    /** Dual price of every owner. */
    Map<Integer, Double> duals() {
        Map<Integer, Double> duals = new HashMap<>();
        byOwner.forEach((owner, constraint) -> duals.put(owner, Math.max(0, constraint.dualValue())));
        return duals;
    }

    void close() {
        lp.delete();
    }
}
