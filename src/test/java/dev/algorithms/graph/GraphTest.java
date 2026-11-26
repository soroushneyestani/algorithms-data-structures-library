package dev.algorithms.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

final class GraphTest {
    private static final long SEED = 0x47524150484CL;
    private static final int UNREACHABLE = 1_000_000;

    @Test
    void directedTraversalHonorsNeighborOrderAndSkipsCycles() {
        Graph<Integer> graph = graph(true, 7);
        assertTrue(graph.addEdge(0, 1));
        assertTrue(graph.addEdge(0, 2));
        assertTrue(graph.addEdge(1, 3));
        assertTrue(graph.addEdge(3, 2));
        assertTrue(graph.addEdge(3, 0));
        assertTrue(graph.addEdge(2, 2));
        assertTrue(graph.addEdge(4, 5));
        assertFalse(graph.addEdge(0, 1));
        assertFalse(graph.addEdge(2, 2));
        assertEquals(7, graph.size());
        assertEquals(List.of(0, 1, 2, 3), graph.breadthFirst(0));
        assertEquals(List.of(0, 1, 3, 2), graph.depthFirst(0));
        assertEquals(List.of(2), graph.depthFirst(2));
        assertEquals(List.of(4, 5), graph.breadthFirst(4));
        assertEquals(Map.of(6, 0), graph.unitWeightDijkstraDistances(6));
        assertEquals(Map.of(0, 0, 1, 1, 2, 1, 3, 2), graph.breadthFirstDistances(0));
        assertEquals(List.of(0, 1, 2, 3), new ArrayList<>(graph.unitWeightDijkstraDistances(0).keySet()));
    }

    @Test
    void undirectedEdgesAreReciprocalAndDuplicateProposalsRetainOrder() {
        Graph<Integer> graph = graph(false, 5);
        assertTrue(graph.addEdge(0, 1));
        assertTrue(graph.addEdge(2, 1));
        assertTrue(graph.addEdge(1, 3));
        assertTrue(graph.addEdge(2, 2));
        assertFalse(graph.addEdge(1, 0));
        assertFalse(graph.addEdge(2, 2));
        assertFalse(graph.addVertex(0));
        assertEquals(List.of(1, 0, 2, 3), graph.breadthFirst(1));
        assertEquals(List.of(2, 1, 0, 3), graph.depthFirst(2));
        assertEquals(Map.of(2, 0, 1, 1, 0, 2, 3, 2), graph.unitWeightDijkstraDistances(2));
        assertEquals(List.of(4), graph.breadthFirst(4));
    }

    @Test
    void missingEndpointsAndStartsAreRejectedWithoutChangingEdges() {
        Graph<Integer> graph = graph(false, 0);
        assertEquals(0, graph.size());
        assertThrows(IllegalArgumentException.class, () -> graph.breadthFirst(0));
        assertThrows(IllegalArgumentException.class, () -> graph.depthFirst(0));
        assertThrows(IllegalArgumentException.class, () -> graph.breadthFirstDistances(0));
        assertThrows(IllegalArgumentException.class, () -> graph.unitWeightDijkstraDistances(0));
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(0, 0));
        assertThrows(NullPointerException.class, () -> graph.addVertex(null));
        graph.addVertex(0);
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(0, 1));
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(1, 0));
        assertThrows(NullPointerException.class, () -> graph.addEdge(0, null));
        assertThrows(NullPointerException.class, () -> graph.depthFirst(null));
        assertEquals(List.of(0), graph.breadthFirst(0));
    }

    @Test
    void traversalResultsAreIndependentUnmodifiableSnapshots() {
        Graph<Integer> graph = graph(true, 3);
        graph.addEdge(0, 1);
        List<Integer> bfs = graph.breadthFirst(0);
        List<Integer> dfs = graph.depthFirst(0);
        Map<Integer, Integer> distances = graph.breadthFirstDistances(0);
        Map<Integer, Integer> priorityDistances = graph.unitWeightDijkstraDistances(0);
        assertThrows(UnsupportedOperationException.class, () -> bfs.add(2));
        assertThrows(UnsupportedOperationException.class, () -> dfs.removeFirst());
        assertThrows(UnsupportedOperationException.class, () -> distances.put(2, 2));
        assertThrows(UnsupportedOperationException.class,
                () -> priorityDistances.entrySet().iterator().next().setValue(9));
        graph.addEdge(1, 2);
        assertEquals(List.of(0, 1), bfs);
        assertEquals(List.of(0, 1), dfs);
        assertEquals(Map.of(0, 0, 1, 1), distances);
        assertEquals(distances, priorityDistances);
        assertEquals(List.of(0, 1, 2), graph.breadthFirst(0));
    }

    @Test
    void seededTraversalsMatchIndependentAllPairsOracle() {
        SplittableRandom random = new SplittableRandom(SEED);
        for (int trial = 0; trial < 72; trial++) {
            int size = random.nextInt(1, 25);
            boolean directed = trial % 2 == 0;
            boolean dense = trial % 3 == 0;
            Graph<Integer> graph = graph(directed, size);
            boolean[][] edges = new boolean[size][size];
            int proposals = dense ? size * size : size * 2;
            for (int index = 0; index < proposals; index++) {
                int from = random.nextInt(size);
                int to = random.nextInt(size);
                assertEquals(!edges[from][to], graph.addEdge(from, to), "seed " + SEED + ", trial " + trial);
                edges[from][to] = true;
                if (!directed) {
                    edges[to][from] = true;
                }
            }
            int[][] oracle = allPairsDistances(edges);
            for (int source = 0; source < size; source++) {
                String origin = "seed " + SEED + ", trial " + trial + ", source " + source;
                Map<Integer, Integer> expected = expectedReachable(oracle[source]);
                Map<Integer, Integer> bfs = graph.breadthFirstDistances(source);
                Map<Integer, Integer> dijkstra = graph.unitWeightDijkstraDistances(source);
                assertEquals(expected, bfs, origin);
                assertEquals(expected, dijkstra, origin);
                assertEquals(new ArrayList<>(bfs.keySet()), new ArrayList<>(dijkstra.keySet()), origin);
                for (List<Integer> traversal : List.of(graph.breadthFirst(source), graph.depthFirst(source))) {
                    assertEquals(source, traversal.getFirst(), origin);
                    assertEquals(expected.size(), traversal.size(), origin);
                    assertEquals(expected.keySet(), new HashSet<>(traversal), origin);
                }
            }
        }
    }

    @Test
    void handlesLongChainsAndDenseGraphs() {
        int chainSize = 16_384;
        Graph<Integer> sparse = graph(true, chainSize);
        for (int vertex = 1; vertex < chainSize; vertex++) {
            sparse.addEdge(vertex - 1, vertex);
        }
        List<Integer> chain = sparse.depthFirst(0);
        assertEquals(chainSize, chain.size());
        assertEquals(chainSize - 1, chain.getLast());
        assertEquals(chain, sparse.breadthFirst(0));
        assertEquals(chainSize - 1, sparse.breadthFirstDistances(0).get(chainSize - 1));
        assertEquals(chainSize - 1, sparse.unitWeightDijkstraDistances(0).get(chainSize - 1));

        int denseSize = 160;
        Graph<Integer> dense = graph(false, denseSize);
        for (int from = 0; from < denseSize; from++) {
            for (int to = from + 1; to < denseSize; to++) {
                dense.addEdge(from, to);
            }
        }
        assertEquals(denseSize, dense.depthFirst(0).size());
        Map<Integer, Integer> hops = dense.breadthFirstDistances(0);
        assertEquals(denseSize, hops.size());
        assertEquals(0, hops.get(0));
        assertEquals(denseSize - 1, hops.values().stream().filter(distance -> distance == 1).count());
        assertEquals(hops, dense.unitWeightDijkstraDistances(0));
    }

    private static Graph<Integer> graph(boolean directed, int size) {
        Graph<Integer> result = new Graph<>(directed);
        for (int vertex = 0; vertex < size; vertex++) {
            result.addVertex(vertex);
        }
        return result;
    }

    private static int[][] allPairsDistances(boolean[][] edges) {
        int[][] result = new int[edges.length][edges.length];
        for (int from = 0; from < edges.length; from++) {
            Arrays.fill(result[from], UNREACHABLE);
            for (int to = 0; to < edges.length; to++) {
                if (edges[from][to]) {
                    result[from][to] = 1;
                }
            }
            result[from][from] = 0;
        }
        for (int middle = 0; middle < edges.length; middle++) {
            for (int from = 0; from < edges.length; from++) {
                for (int to = 0; to < edges.length; to++) {
                    result[from][to] = Math.min(result[from][to], result[from][middle] + result[middle][to]);
                }
            }
        }
        return result;
    }

    private static Map<Integer, Integer> expectedReachable(int[] distances) {
        Map<Integer, Integer> expected = new LinkedHashMap<>();
        for (int vertex = 0; vertex < distances.length; vertex++) {
            if (distances[vertex] < UNREACHABLE) {
                expected.put(vertex, distances[vertex]);
            }
        }
        return expected;
    }
}
