package dev.algorithms.demo;

import dev.algorithms.collections.BinaryHeap;
import dev.algorithms.collections.ChainedHashMap;
import dev.algorithms.graph.Graph;
import dev.algorithms.sort.Sorts;
import dev.algorithms.tree.BinarySearchTree;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Runs a small synthetic example using only the public library API. */
public final class LibraryExample {
    private LibraryExample() {
    }

    public static void main(String[] args) {
        Comparator<Integer> order = Comparator.naturalOrder();
        Integer[] requests = {7, -2, 7, 3};
        Sorts.mergeSort(requests, order);
        System.out.println("Sorted requests: " + Arrays.toString(requests));

        BinarySearchTree<Integer> requestIds = new BinarySearchTree<>(order);
        for (int request : requests) {
            requestIds.add(request);
        }
        requestIds.remove(3);
        System.out.println("Unique IDs after removal: " + requestIds.inOrder());

        ChainedHashMap<Integer, String> state = new ChainedHashMap<>();
        state.put(7, "queued");
        String previous = state.put(7, "ready");
        System.out.println("Request 7: " + previous + " -> " + state.get(7));

        BinaryHeap<Integer> priorities = new BinaryHeap<>(order);
        priorities.push(9);
        priorities.push(2);
        priorities.push(4);
        System.out.println("Next priority: " + priorities.pop());

        Graph<String> routes = new Graph<>(true);
        for (String location : List.of("Depot", "North", "South", "Harbor", "Island")) {
            routes.addVertex(location);
        }
        routes.addEdge("Depot", "North");
        routes.addEdge("Depot", "South");
        routes.addEdge("North", "Harbor");
        routes.addEdge("South", "North");
        routes.addEdge("Harbor", "Depot");

        Map<String, Integer> bfs = routes.breadthFirstDistances("Depot");
        Map<String, Integer> dijkstra = routes.unitWeightDijkstraDistances("Depot");
        if (!bfs.equals(dijkstra) || !Integer.valueOf(2).equals(bfs.get("Harbor")) || bfs.containsKey("Island")) {
            throw new IllegalStateException("The synthetic hop-distance comparison did not match its fixture.");
        }
        System.out.println("BFS order: " + routes.breadthFirst("Depot"));
        System.out.println("DFS order: " + routes.depthFirst("Depot"));
        System.out.println("Depot to Harbor: BFS=" + bfs.get("Harbor") + ", Dijkstra=" + dijkstra.get("Harbor"));
    }
}
