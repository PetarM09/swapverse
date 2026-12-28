package rs.swapverse.matching.engine;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import rs.swapverse.graph.solver.PackingSolver;
import rs.swapverse.solver.ortools.CpSatSolver;

@Configuration
class SolverConfig {
    /** Loads the native OR-Tools library, which can take seconds, before the service takes any message. */
    @Bean
    PackingSolver solver() {
        return new CpSatSolver();
    }
}
