package rs.swapverse.graph;
import java.util.*;
/** Vertices = offers; owners may have multiple offers. Edge = giver -> recipient. */
public final class Graph {
    public record Edge(int to, long weight) {}
    private final NavigableMap<Integer,Integer> owners = new TreeMap<>();
    private final Map<Integer,NavigableMap<Integer,Long>> out = new HashMap<>();
    public Graph vertex(int id,int owner) {
        if(owners.putIfAbsent(id,owner)!=null) throw new IllegalArgumentException("Duplicate vertex");
        out.put(id,new TreeMap<>()); return this;
    }
    public Graph edge(int from,int to,long weight) {
        if(!owners.containsKey(from)||!owners.containsKey(to)||owner(from)==owner(to)||weight<0)
            throw new IllegalArgumentException("Invalid edge");
        if(out.get(from).putIfAbsent(to,weight)!=null) throw new IllegalArgumentException("Duplicate edge");
        return this;
    }
    public int owner(int v){ return Objects.requireNonNull(owners.get(v)); }
    public List<Integer> vertices(){ return List.copyOf(owners.keySet()); }
    public List<Edge> outgoing(int v){ return out.get(v).entrySet().stream().map(e->new Edge(e.getKey(),e.getValue())).toList(); }
}
