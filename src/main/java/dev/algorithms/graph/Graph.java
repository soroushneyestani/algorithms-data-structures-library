package dev.algorithms.graph;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * A mutable adjacency graph with deterministic neighbor order and unit edge costs.
 *
 * <p>Vertices are non-null and identify themselves by stable equality and hash codes. Traversals
 * return independent, unmodifiable snapshots. Callers must synchronize shared mutable graphs.
 *
 * @param <T> vertex type
 */
public final class Graph<T> {
    private final Map<T, Set<T>> adjacency = new LinkedHashMap<>();
    private final boolean directed;

    /** Creates a directed graph when directed is true and an undirected graph otherwise. */
    public Graph(boolean directed) {
        this.directed = directed;
    }

    /** Adds a non-null vertex and returns whether it was new. */
    public boolean addVertex(T vertex) {
        Objects.requireNonNull(vertex, "vertex");
        if (adjacency.containsKey(vertex)) {
            return false;
        }
        adjacency.put(vertex, new LinkedHashSet<>());
        return true;
    }

    /**
     * Adds an edge between existing vertices. Self-loops are allowed and duplicate edges return false.
     *
     * @throws IllegalArgumentException if an endpoint is absent
     */
    public boolean addEdge(T from, T to) {
        Set<T> outgoing = neighbors(from);
        Set<T> incoming = neighbors(to);
        boolean added = outgoing.add(to);
        if (added && !directed) {
            incoming.add(from);
        }
        return added;
    }

    /** Returns the number of vertices. */
    public int size() {
        return adjacency.size();
    }

    /**
     * Returns reachable vertices in breadth-first order, following edge insertion order at each vertex.
     *
     * @throws IllegalArgumentException if the start is absent
     */
    public List<T> breadthFirst(T start) {
        return List.copyOf(breadthFirstDistances(start).keySet());
    }

    /**
     * Returns reachable vertices in depth-first preorder, following edge insertion order at each vertex.
     *
     * @throws IllegalArgumentException if the start is absent
     */
    public List<T> depthFirst(T start) {
        Set<T> initial = neighbors(start);
        Set<T> visited = new LinkedHashSet<>();
        Deque<Iterator<T>> stack = new ArrayDeque<>();
        visited.add(start);
        stack.push(initial.iterator());
        while (!stack.isEmpty()) {
            Iterator<T> edges = stack.peek();
            if (!edges.hasNext()) {
                stack.pop();
                continue;
            }
            T next = edges.next();
            if (visited.add(next)) {
                stack.push(neighbors(next).iterator());
            }
        }
        return List.copyOf(visited);
    }

    /**
     * Returns minimum hop distances to reachable vertices, in breadth-first discovery order.
     *
     * @throws IllegalArgumentException if the start is absent
     */
    public Map<T, Integer> breadthFirstDistances(T start) {
        neighbors(start);
        Map<T, Integer> distances = new LinkedHashMap<>();
        Deque<T> frontier = new ArrayDeque<>();
        distances.put(start, 0);
        frontier.addLast(start);
        while (!frontier.isEmpty()) {
            T current = frontier.removeFirst();
            int nextDistance = distances.get(current) + 1;
            for (T neighbor : neighbors(current)) {
                if (distances.putIfAbsent(neighbor, nextDistance) == null) {
                    frontier.addLast(neighbor);
                }
            }
        }
        return Collections.unmodifiableMap(distances);
    }

    /**
     * Runs Dijkstra with cost one per edge and returns reachable distances in discovery order.
     * Queue entries with equal distances are visited in enqueue order.
     *
     * @throws IllegalArgumentException if the start is absent
     */
    public Map<T, Integer> unitWeightDijkstraDistances(T start) {
        neighbors(start);
        Map<T, Integer> distances = new LinkedHashMap<>();
        Comparator<Visit<T>> order = Comparator.<Visit<T>>comparingInt(Visit::distance)
                .thenComparingLong(Visit::sequence);
        PriorityQueue<Visit<T>> frontier = new PriorityQueue<>(order);
        long sequence = 0;
        distances.put(start, 0);
        frontier.add(new Visit<>(start, 0, sequence++));
        while (!frontier.isEmpty()) {
            Visit<T> current = frontier.remove();
            if (current.distance() != distances.get(current.vertex())) {
                continue;
            }
            int nextDistance = current.distance() + 1;
            for (T neighbor : neighbors(current.vertex())) {
                Integer previous = distances.get(neighbor);
                if (previous == null || nextDistance < previous) {
                    distances.put(neighbor, nextDistance);
                    frontier.add(new Visit<>(neighbor, nextDistance, sequence++));
                }
            }
        }
        return Collections.unmodifiableMap(distances);
    }

    private Set<T> neighbors(T vertex) {
        Objects.requireNonNull(vertex, "vertex");
        Set<T> result = adjacency.get(vertex);
        if (result == null) {
            throw new IllegalArgumentException("Vertex must be added to the graph first");
        }
        return result;
    }

    private record Visit<T>(T vertex, int distance, long sequence) {
    }
}
