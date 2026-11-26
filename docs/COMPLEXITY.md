# Time, memory and behavior

The sizes are array length `n`, current tree entry count `n` and height `h`, current table entry count `n` and bucket capacity `c`, heap size `n`, and reachable graph vertices and adjacency entries `V` and `E`. For an undirected graph, a non-loop edge uses two adjacency entries. Comparisons, equality, hashing and reference moves are treated as constant-cost operations. Graph costs assume expected constant-cost map and set lookups. Reported auxiliary memory excludes the input and separately identified returned snapshots.

| Array sorting | Best | Average assumption | Worst | Auxiliary space | Stability |
| --- | --- | --- | --- | --- | --- |
| Insertion | Θ(n) already ordered | Θ(n²), random distinct keys | Θ(n²), reverse order | O(1) | Stable |
| Merge | Θ(n) already ordered, joins can be skipped | Θ(n log n), random distinct keys | Θ(n log n) | O(n) buffer and O(log n) call stack | Stable |
| Quicksort | Θ(n) when all keys compare equal | Θ(n log n) on uniformly shuffled distinct keys | Θ(n²), adverse pivots | O(log n) bounded call stack | Unstable |
| Heapsort | Θ(n) when all keys compare equal | Θ(n log n), random distinct keys | Θ(n log n) | O(1) | Unstable |

All four sorts mutate the supplied array and retain every element occurrence. Merge allocates a work array. Quicksort groups ties and recurses on the smaller side, so its depth bound also holds for adverse pivots.

| Structure and operation | Best | Expected or amortized | Worst | Auxiliary memory |
| --- | --- | --- | --- | --- |
| Unbalanced BST add, contains, remove | O(1) | O(log n) for a tree built from a random permutation of distinct keys without subsequent adverse mutations | O(n) when height approaches size | O(1) |
| BST in-order snapshot | Θ(n) | Θ(n) | Θ(n) | O(h) traversal stack plus Θ(n) result |
| Chained map get, remove | O(1) | O(1) with well-distributed hashes | O(n) in one long chain | O(1) |
| Chained map put | O(1) | O(1) amortized over dispersed hashes and geometric growth | O(n) for growth or a long chain | O(n) when allocating a larger bucket array |
| Binary minimum heap push | O(1) without sifting or growth | O(log n) amortized over geometric capacity growth | O(n) when the backing list grows | O(n) for that backing allocation |
| Binary minimum heap pop | O(1) if already ordered at the root | O(log n) upper bound | O(log n) | O(1) |
| Structure size and heap peek | O(1) | O(1) | O(1) | O(1) |

The tree stores Θ(n) nodes. Hash storage is O(n + c). The heap retains backing capacity proportional to its peak size. The map likewise retains buckets after removal. Arbitrary equal-priority order is part of the heap contract.

| Graph operation | Cost | Memory |
| --- | --- | --- |
| Add vertex or edge | Expected amortized O(1) under dispersed hashes | Expected amortized O(1) per stored insertion |
| Size | O(1) | O(1) |
| BFS traversal or BFS distances | O(V + E) under the lookup assumption | O(V), including the result |
| DFS traversal | O(V + E) under the lookup assumption | O(V), including the result |
| Unit-weight Dijkstra | O(V + E + V log V) under the lookup assumption | O(V), including the result |

Each traversal processes reachable adjacency entries. Unit weights make the first discovered distance optimal in min-distance queue order, bounding queue insertions by reachable vertices. Dijkstra uses a heap to select the next distance. BFS uses a FIFO queue and delivers the same hop distances for unit weights. The adjacency representation stores O(V + E) for the whole graph when these sizes describe the entire graph.

An individual graph insertion can rehash its container. With `W` vertices in the full graph and constant-cost key equality, a conservative worst-case bound under clustered hashes is O(W) per insertion and O(W(V + E)) for traversal, with up to O(V log V) extra queue work for Dijkstra. Under dispersed hashes the expected and amortized entries above apply. The tables describe algorithmic memory separately from stored references.

The benchmark records finite synthetic workloads on the measured JVM. Its observations depend on fixture distributions, allocation and runtime conditions. These time and memory bounds follow from the implementations and the stated assumptions. [Contract](SPEC.md) · [Benchmarks](BENCHMARK.md)
