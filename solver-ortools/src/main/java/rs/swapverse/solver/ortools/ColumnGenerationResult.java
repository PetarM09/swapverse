package rs.swapverse.solver.ortools;

import rs.swapverse.graph.solver.Solution;

/** Outcome of one run of the {@link ColumnGenerationSolver}. */
public record ColumnGenerationResult(Solution solution, double lpValue, boolean lpProven, int iterations, int columns,
        boolean enumerationComplete) {}
