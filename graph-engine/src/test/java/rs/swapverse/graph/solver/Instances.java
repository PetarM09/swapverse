package rs.swapverse.graph.solver;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import rs.swapverse.graph.Cycle;

/** Seeded random candidate sets for solver tests. */
public final class Instances {
    private Instances() {}

    /** {@code m} random cycles of length 2..maxLen over {@code owners} owners, weights in [0, maxWeight]. */
    public static List<Cycle> randomCycles(Random random, int m, int owners, int maxLen, int maxWeight) {
        List<Cycle> result = new ArrayList<>();
        int nextVertex = 0;
        while (result.size() < m) {
            int len = 2 + random.nextInt(maxLen - 1);
            List<Integer> pool = new ArrayList<>();
            for (int o = 0; o < owners; o++) {
                pool.add(o);
            }
            Collections.shuffle(pool, random);
            List<Integer> chosenOwners = pool.subList(0, Math.min(len, owners));
            if (chosenOwners.size() < 2) {
                continue;
            }
            List<Integer> vertices = new ArrayList<>();
            for (int i = 0; i < chosenOwners.size(); i++) {
                vertices.add(nextVertex++);
            }
            result.add(new Cycle(vertices, Set.copyOf(chosenOwners), random.nextInt(maxWeight + 1)));
        }
        return result;
    }

    /** Independent oracle: best value over every subset of candidates (m ≤ 20). */
    public static long exhaustiveBest(List<Cycle> candidates) {
        long best = 0;
        for (int mask = 0; mask < (1 << candidates.size()); mask++) {
            Set<Integer> used = new HashSet<>();
            long weight = 0;
            boolean valid = true;
            for (int i = 0; i < candidates.size() && valid; i++) {
                if ((mask & (1 << i)) != 0) {
                    Cycle x = candidates.get(i);
                    for (int owner : x.owners()) {
                        valid &= used.add(owner);
                    }
                    weight += x.weight();
                }
            }
            if (valid) {
                best = Math.max(best, weight);
            }
        }
        return best;
    }
}
