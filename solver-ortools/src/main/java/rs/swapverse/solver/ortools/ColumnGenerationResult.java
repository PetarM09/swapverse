package rs.swapverse.solver.ortools;

import rs.swapverse.graph.solver.Solution;

/** Result of the {@link ColumnGenerationSolver}, with the LP value and how many columns it used. */
public record ColumnGenerationResult(Solution solution, double lpValue, boolean lpProven, int iterations, int columns,
        boolean enumerationComplete) {}
