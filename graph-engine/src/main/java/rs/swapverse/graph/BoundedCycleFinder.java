package rs.swapverse.graph;
import java.util.*;
/** Enumerates each directed cycle once, starting at its smallest offer ID. */
public final class BoundedCycleFinder {
    public static List<Cycle> find(Graph g,int k){
        if(k<2) throw new IllegalArgumentException("k >= 2");
        List<Cycle> result=new ArrayList<>();
        for(var component:Tarjan.components(g)) if(component.size()>1)
            for(int start:new TreeSet<>(component)){
                List<Integer> path=new ArrayList<>(List.of(start)); Set<Integer> used=new HashSet<>(Set.of(g.owner(start)));
                dfs(g,k,component,start,start,path,used,0,result);
            }
        return List.copyOf(result);
    }
    private static void dfs(Graph g,int k,Set<Integer> scc,int start,int v,List<Integer> path,Set<Integer> used,long sum,List<Cycle> result){
        for(var e:g.outgoing(v)){
            int u=e.to(); if(!scc.contains(u)) continue;
            if(u==start && path.size()>=2){result.add(new Cycle(path,used,Math.addExact(sum,e.weight()))); continue;}
            if(u<=start || path.size()>=k || used.contains(g.owner(u))) continue;
            path.add(u); used.add(g.owner(u)); dfs(g,k,scc,start,u,path,used,Math.addExact(sum,e.weight()),result);
            path.removeLast(); used.remove(g.owner(u));
        }
    }
}
