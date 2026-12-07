package rs.swapverse.graph.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import rs.swapverse.graph.Cycle;

class ConflictIndexTest {

    @Test
    @DisplayName("Conflicts are exactly the pairs that share an owner (seed 21)")
    void conflictsArePairsSharingOwner() {
        Random random = new Random(21);
        for (int trial = 0; trial < 200; trial++) {
            List<Cycle> cycles = Instances.randomCycles(random, 1 + random.nextInt(15), 4 + random.nextInt(10), 4, 9);
            ConflictIndex index = new ConflictIndex(cycles);
            for (int i = 0; i < cycles.size(); i++) {
                BitSet expected = new BitSet();
                for (int j = 0; j < cycles.size(); j++) {
                    if (i != j && cycles.get(i).conflicts(cycles.get(j))) {
                        expected.set(j);
                    }
                }
                assertEquals(expected, index.conflictsOf(i), "trial " + trial + " cycle " + i);
            }
        }
    }

    @Test
    @DisplayName("Owner index lists every cycle containing the owner")
    void ownerIndex() {
        Cycle a = new Cycle(List.of(1, 2), Set.of(1, 2), 1);
        Cycle b = new Cycle(List.of(3, 4, 5), Set.of(2, 3, 4), 1);
        ConflictIndex index = new ConflictIndex(List.of(a, b));

        assertEquals(List.of(0, 1), index.cyclesOfOwner(2));
        assertEquals(List.of(1), index.cyclesOfOwner(4));
        assertEquals(List.of(), index.cyclesOfOwner(99));
    }

    @Test
    @DisplayName("Components: cycles linked through a chain of shared owners are together")
    void components() {
        Cycle a = new Cycle(List.of(1, 2), Set.of(1, 2), 1);
        Cycle b = new Cycle(List.of(3, 4), Set.of(2, 3), 1);
        Cycle c = new Cycle(List.of(5, 6), Set.of(3, 4), 1);
        Cycle d = new Cycle(List.of(7, 8), Set.of(8, 9), 1);

        assertEquals(List.of(List.of(0, 1, 2), List.of(3)), new ConflictIndex(List.of(a, b, c, d)).components());
    }

    @Test
    @DisplayName("No two components share an owner and every cycle is in exactly one (seed 22)")
    void componentsPartition() {
        Random random = new Random(22);
        for (int trial = 0; trial < 200; trial++) {
            List<Cycle> cycles = Instances.randomCycles(random, 1 + random.nextInt(30), 10 + random.nextInt(30), 4, 9);
            var components = new ConflictIndex(cycles).components();
            Set<Integer> seenCycles = new HashSet<>();
            Set<Integer> seenOwners = new HashSet<>();
            for (var component : components) {
                Set<Integer> owners = new HashSet<>();
                for (int i : component) {
                    assertEquals(true, seenCycles.add(i));
                    owners.addAll(cycles.get(i).owners());
                }
                for (int o : owners) {
                    assertEquals(true, seenOwners.add(o), "owner in two components, trial " + trial);
                }
            }
            assertEquals(cycles.size(), seenCycles.size());
        }
    }
}
