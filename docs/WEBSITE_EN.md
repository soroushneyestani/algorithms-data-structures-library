# Algorithms Library

Algorithms Library is a Java 21 project for studying algorithm behavior through a small reusable API. It implements four comparator-based array sorts, an unbalanced binary search tree, a chained hash map, a minimum heap and deterministic graph traversal. The core runs on the JDK alone. A Maven build verifies the library and a synthetic example exercises all five areas through their public APIs. [Java API contract](SPEC.md) · [Runnable example](../examples/dev/algorithms/demo/LibraryExample.java)

## The engineering problem

An algorithm choice depends on the contract as much as its complexity. Equal-key items may need to retain arrival order. A search tree's height changes with insertion order. A hash table's expected lookup cost depends on hash distribution. A graph with unit costs admits a simpler frontier than one with arbitrary costs. This project makes those assumptions explicit and checks behavior against independent references.

The example works with synthetic request IDs, priorities and locations. Stable merging keeps both copies of a repeated request ID. The tree exposes an ordered snapshot of unique IDs. The map updates a request's state and returns its previous value. The heap returns the lowest priority value. A directed graph with a cycle and an isolated vertex then provides one fixture for checking both reachability and shortest hop distances.

## API and implementation decisions

| Component | Contract and operational trade-off |
| --- | --- |
| Sorting | Insertion, merge, quick and heap sort mutate the supplied array under a comparator. Insertion and merge preserve equal-key order. Merge uses a work array and skips ordered joins. Three-way quicksort groups equal keys and recurses into the smaller partition, bounding stack depth while retaining a quadratic worst case. Heapsort uses constant auxiliary space. |
| Binary search tree | Comparator equality defines unique keys. In-order traversal returns an unmodifiable snapshot. Deletion handles leaf, one-child and two-child cases. An input sequence that produces a tall tree can make lookup and mutation linear. |
| Chained hash map | Separate chains keep colliding keys accessible, and geometric capacity growth reassigns existing entries to buckets. Replacement and deletion return the previous value. Lookup cost depends on chain length. Keys and values are non-null. |
| Binary heap | The comparator minimum appears at the root. Push and pop restore the parent–child ordering with a sift. Empty `peek` and `pop` return `null`. Equal priorities have unspecified order. |
| Graph | Directed or undirected adjacency preserves neighbor insertion order. Iterative BFS and DFS visit reachable vertices once. The distance APIs return unmodifiable maps and omit unreachable vertices. |

The public methods use explicit ordering and ownership contracts. Mutable containers are intended for single-threaded operations or caller-managed synchronization. Returning a snapshot protects the container's internal structure while keeping the original element references. [Architecture decision](adr/0001-library-and-comparison.md) · [Complexity and caveats](COMPLEXITY.md)

## One graph, two shortest-distance computations

BFS reads a FIFO queue, visiting vertices by hop count. Unit-weight Dijkstra chooses the smallest known distance via a priority queue and breaks distance ties by enqueue order. Both compute the same distance map when each edge costs one. In the included graph, `Depot → North → Harbor` takes two hops and `Island` has no entry in either result. DFS takes a different traversal order on the same graph because it follows a branch before advancing to the next neighbor.

The acceptance check compares distances before timing either algorithm. Generated directed and undirected graphs are also checked against Floyd–Warshall, an independent all-pairs oracle. The exposed Dijkstra method models unit edge costs and returns distances. This makes the comparison about frontier overhead on an identical workload. [Graph tests](../src/test/java/dev/algorithms/graph/GraphTest.java)

## Correctness evidence and benchmark design

Edge tests cover duplicate values, empty inputs, adverse sorting patterns, missing graph vertices, cycles, self-loops, tree deletion and colliding map keys. Seeded properties compare sorted arrays with `Arrays.sort`, tree mutations with `TreeSet`, hash associations with `HashMap` and heap behavior with reference ordering. Tests record the seed and trial or step so the generated inputs can be reproduced.

The benchmark uses seeded arrays and operation sequences. It compares equivalent selected workloads with `Arrays.sort`, `TreeSet`, `HashMap` and `PriorityQueue`. Each sort starts from an equally prepared array, with input cloning outside the timed region. The storage and priority comparisons measure complete operation sequences. The graph workloads compare BFS with unit-weight Dijkstra on the same graph. Warm-up runs are separate from timed trials. The measured output reports a median and observed range, plus current-thread allocation where the JVM exposes it. The complexity table follows the code and its assumptions. Timings describe the recorded workloads on the measured JVM. [Benchmark report](BENCHMARK.md) · [Complexity table](COMPLEXITY.md)

In the Windows 11 run with Temurin 21, computing the full distance map for the sparse 4,096-vertex directed graph took a median of 0.549 ms with BFS and 0.855 ms with unit-weight Dijkstra. On the dense 512-vertex fixture, the respective medians were 1.517 ms and 1.257 ms. The distance maps agreed on both fixtures. The run validated 116 benchmark cases.
