package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TarjanTest {

    @Test
    @DisplayName("SCC partition: 3-cycle, a tail vertex and an isolated vertex")
    void partitionsGraphIntoStronglyConnectedComponents() {
        Graph g = TestGraphs.triangleWithTail();

        var components = new HashSet<>(Tarjan.components(g));

        assertEquals(Set.of(Set.of(1, 2, 3), Set.of(4), Set.of(5)), components);
    }

    @Test
    @DisplayName("Empty graph has no components")
    void emptyGraph() {
        assertEquals(0, Tarjan.components(new Graph()).size());
    }
}
