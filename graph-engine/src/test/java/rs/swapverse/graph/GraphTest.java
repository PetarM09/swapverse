package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GraphTest {

    @Test
    @DisplayName("Removing a listing also removes every edge into and out of it")
    void removeVertexRemovesIncidentEdges() {
        Graph g = TestGraphs.triangleWithTail();

        g.removeVertex(3);

        assertFalse(g.hasVertex(3));
        assertFalse(g.hasEdge(2, 3));
        assertEquals(List.of(), g.predecessors(4));
        assertEquals(1, g.edgeCount());
    }

    @Test
    @DisplayName("An edge between two listings of the same owner is rejected")
    void rejectsSelfTrade() {
        Graph g = new Graph().vertex(1, 7).vertex(2, 7);

        assertThrows(IllegalArgumentException.class, () -> g.edge(1, 2, 1));
    }
}
