package rs.swapverse.graph;
import java.util.*;
public record Cycle(List<Integer> vertices, Set<Integer> owners, long weight) {
    public Cycle { vertices=List.copyOf(vertices); owners=Set.copyOf(owners);
        if(vertices.size()<2 || new HashSet<>(vertices).size()!=vertices.size() || owners.size()!=vertices.size() || weight<0)
            throw new IllegalArgumentException("Not a simple owner-disjoint cycle"); }
    public boolean conflicts(Cycle c){ return !Collections.disjoint(owners,c.owners); }
}
