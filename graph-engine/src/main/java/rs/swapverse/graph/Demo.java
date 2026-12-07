package rs.swapverse.graph;
public class Demo {
    public static void main(String[] args){
        Graph g=new Graph(); for(int v=1;v<=8;v++)g.vertex(v,v);
        g.edge(1,2,1).edge(2,3,1).edge(3,4,1).edge(4,1,1)
         .edge(1,5,1).edge(5,6,1).edge(6,1,1).edge(3,7,1).edge(7,8,1).edge(8,2,1);
        var cycles=BoundedCycleFinder.find(g,4);
        System.out.println("Candidates: "+cycles);
        System.out.println("Greedy: "+Packing.greedy(cycles));
        System.out.println("Exact: "+Packing.exact(cycles));
    }
}
