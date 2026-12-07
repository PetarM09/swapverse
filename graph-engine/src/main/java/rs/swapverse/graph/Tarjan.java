package rs.swapverse.graph;
import java.util.*;
public final class Tarjan {
    private final Graph g; private final Map<Integer,Integer> index=new HashMap<>(), low=new HashMap<>();
    private final Deque<Integer> stack=new ArrayDeque<>(); private final Set<Integer> onStack=new HashSet<>();
    private final List<Set<Integer>> components=new ArrayList<>(); private int next;
    private Tarjan(Graph g){this.g=g;}
    public static List<Set<Integer>> components(Graph g){
        var t=new Tarjan(g); for(int v:g.vertices()) if(!t.index.containsKey(v)) t.visit(v);
        return List.copyOf(t.components);
    }
    private void visit(int v){
        index.put(v,next); low.put(v,next++); stack.push(v); onStack.add(v);
        for(var e:g.outgoing(v)) { int u=e.to();
            if(!index.containsKey(u)){ visit(u); low.put(v,Math.min(low.get(v),low.get(u))); }
            else if(onStack.contains(u)) low.put(v,Math.min(low.get(v),index.get(u)));
        }
        if(low.get(v).equals(index.get(v))){
            Set<Integer> c=new TreeSet<>(); int u;
            do{u=stack.pop(); onStack.remove(u); c.add(u);}while(u!=v);
            components.add(Set.copyOf(c));
        }
    }
}
