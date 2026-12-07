package rs.swapverse.graph;
import java.util.*;
public final class Packing {
    public record Result(List<Cycle> cycles,long score){ public Result{cycles=List.copyOf(cycles);} }
    private static List<Cycle> ordered(List<Cycle> cycles){return cycles.stream().sorted(Comparator.comparingLong(Cycle::weight).reversed().thenComparing(c->c.vertices().toString())).toList();}
    public static Result greedy(List<Cycle> cycles){
        Set<Integer> used=new HashSet<>(); List<Cycle> chosen=new ArrayList<>(); long value=0;
        for(var c:ordered(cycles)) if(Collections.disjoint(used,c.owners())){chosen.add(c); used.addAll(c.owners()); value=Math.addExact(value,c.weight());}
        return new Result(chosen,value);
    }
    /** Reference exact solver. Deliberate guard against unbounded search on large inputs. */
    public static Result exact(List<Cycle> cycles){
        if(cycles.size()>35) throw new IllegalArgumentException("Reference solver limited to 35 candidates");
        var sorted=ordered(cycles); long[] suffix=new long[sorted.size()+1];
        for(int i=sorted.size()-1;i>=0;i--) suffix[i]=Math.addExact(suffix[i+1],sorted.get(i).weight());
        var state=new Search(greedy(sorted)); state.visit(sorted,suffix,0,new HashSet<>(),new ArrayList<>(),0); return state.best;
    }
    private static class Search {
        Result best; Search(Result initial){best=initial;}
        void visit(List<Cycle> c,long[] suffix,int i,Set<Integer> used,List<Cycle> selected,long score){
            if(Math.addExact(score,suffix[i])<=best.score()) return;
            if(i==c.size()){best=new Result(selected,score);return;}
            Cycle x=c.get(i);
            if(Collections.disjoint(used,x.owners())){
                used.addAll(x.owners());selected.add(x);visit(c,suffix,i+1,used,selected,Math.addExact(score,x.weight()));
                selected.removeLast();used.removeAll(x.owners());
            }
            visit(c,suffix,i+1,used,selected,score);
        }
    }
}
