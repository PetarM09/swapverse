package rs.swapverse.solver.ortools;

import com.google.ortools.sat.CpSolverSolutionCallback;

/** Stops CP-SAT once a solution worth at least {@code target} is found. */
final class StopAtTarget extends CpSolverSolutionCallback {
    private final long target;

    StopAtTarget(long target) {
        this.target = target;
    }

    @Override
    public void onSolutionCallback() {
        if (objectiveValue() >= target - 1e-6) {
            stopSearch();
        }
    }
}
