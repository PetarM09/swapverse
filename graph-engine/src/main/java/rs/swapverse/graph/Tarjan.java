package rs.swapverse.graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tarjan's strongly connected components algorithm (Tarjan 1972), written without recursion.
 *
 * <p>The recursive formulation uses one JVM stack frame per vertex on the current DFS path, so a
 * long chain of listings (tens of thousands) throws {@link StackOverflowError}. This version keeps
 * the DFS path in an explicit stack of frames; each frame remembers which outgoing edge to visit
 * next. Running time is O(|V| + |E|) map operations; memory is O(|V|).
 *
 * <p>Components are returned in reverse topological order of the condensation (the order Tarjan
 * naturally emits them), each as an immutable set of listing ids.
 */
public final class Tarjan {
    /** One DFS stack frame: the vertex and an iterator over the edges not yet explored. */
    private record Frame(int vertex, Iterator<Graph.Edge> edges) {}

    private final Graph graph;
    private final Map<Integer, Integer> index = new HashMap<>();
    private final Map<Integer, Integer> low = new HashMap<>();
    private final Deque<Integer> componentStack = new ArrayDeque<>();
    private final Set<Integer> onComponentStack = new HashSet<>();
    private final List<Set<Integer>> components = new ArrayList<>();
    private int nextIndex;

    private Tarjan(Graph graph) {
        this.graph = graph;
    }

    /** Returns the strongly connected components of {@code graph}, singletons included. */
    public static List<Set<Integer>> components(Graph graph) {
        Tarjan tarjan = new Tarjan(graph);
        for (int v : graph.vertices()) {
            if (!tarjan.index.containsKey(v)) {
                tarjan.explore(v);
            }
        }
        return List.copyOf(tarjan.components);
    }

    private void explore(int root) {
        Deque<Frame> path = new ArrayDeque<>();
        discover(root, path);
        while (!path.isEmpty()) {
            Frame frame = path.peek();
            int v = frame.vertex();
            if (frame.edges().hasNext()) {
                int u = frame.edges().next().to();
                if (!index.containsKey(u)) {
                    discover(u, path); // "recursive call"
                } else if (onComponentStack.contains(u)) {
                    low.merge(v, index.get(u), Math::min);
                }
                continue;
            }
            // All edges of v explored: "return" from v to its parent.
            path.pop();
            if (low.get(v).equals(index.get(v))) {
                emitComponent(v);
            }
            if (!path.isEmpty()) {
                low.merge(path.peek().vertex(), low.get(v), Math::min);
            }
        }
    }

    private void discover(int v, Deque<Frame> path) {
        index.put(v, nextIndex);
        low.put(v, nextIndex);
        nextIndex++;
        componentStack.push(v);
        onComponentStack.add(v);
        path.push(new Frame(v, graph.outgoing(v).iterator()));
    }

    private void emitComponent(int root) {
        Set<Integer> component = new TreeSet<>();
        int u;
        do {
            u = componentStack.pop();
            onComponentStack.remove(u);
            component.add(u);
        } while (u != root);
        components.add(Set.copyOf(component));
    }
}
