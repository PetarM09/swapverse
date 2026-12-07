package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BoundedCycleFinderTest {

    @Test
    @DisplayName("Cycles longer than K are not reported")
    void respectsLengthLimit() {
        assertTrue(BoundedCycleFinder.find(TestGraphs.triangleWithTail(), 2).isEmpty());
    }

    @Test
    @DisplayName("Cycle is reported once, rotated to start at its smallest vertex")
    void reportsCanonicalRotationOnce() {
        var cycles = BoundedCycleFinder.find(TestGraphs.triangleWithTail(), 3);

        assertEquals(1, cycles.size());
        assertEquals(List.of(1, 2, 3), cycles.getFirst().vertices());
    }

    @Test
    @DisplayName("Cycle weight is the sum of its edge weights")
    void scoresCycleAsSumOfEdgeWeights() {
        var cycles = BoundedCycleFinder.find(TestGraphs.triangleWithTail(), 3);

        assertEquals(3, cycles.getFirst().weight());
    }

    @Test
    @DisplayName("A cycle that visits two listings of the same owner is rejected")
    void rejectsRepeatedOwner() {
        Graph g = new Graph()
                .vertex(1, 1).vertex(2, 2).vertex(3, 1).vertex(4, 3)
                .edge(1, 2, 1).edge(2, 3, 1).edge(3, 4, 1).edge(4, 1, 1);

        assertTrue(BoundedCycleFinder.find(g, 4).isEmpty());
    }

    @Test
    @DisplayName("K below 2 is rejected")
    void rejectsInvalidK() {
        assertThrows(IllegalArgumentException.class, () -> BoundedCycleFinder.find(new Graph(), 1));
    }
}
