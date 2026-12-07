package rs.swapverse.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CycleTest {

    @Test
    @DisplayName("All rotations of a cycle have the same canonical key")
    void rotationsShareKey() {
        assertEquals("3>17>9", Cycle.canonicalKey(List.of(3, 17, 9)));
        assertEquals("3>17>9", Cycle.canonicalKey(List.of(17, 9, 3)));
        assertEquals("3>17>9", Cycle.canonicalKey(List.of(9, 3, 17)));
    }

    @Test
    @DisplayName("Reversed direction is a different exchange")
    void directionMatters() {
        assertNotEquals(Cycle.canonicalKey(List.of(3, 17, 9)), Cycle.canonicalKey(List.of(3, 9, 17)));
    }

    @Test
    @DisplayName("Cycle.of reads owners and weight from the graph and canonicalizes")
    void ofBuildsFromGraph() {
        Graph g = TestGraphs.triangleWithTail();

        Cycle c = Cycle.of(g, List.of(3, 1, 2));

        assertEquals(List.of(1, 2, 3), c.vertices());
        assertEquals(3, c.weight());
        assertEquals("1>2>3", c.canonicalKey());
    }

    @Test
    @DisplayName("Cycle.of rejects a missing edge")
    void ofRejectsMissingEdge() {
        assertThrows(IllegalArgumentException.class, () -> Cycle.of(TestGraphs.triangleWithTail(), List.of(1, 3, 2)));
    }
}
