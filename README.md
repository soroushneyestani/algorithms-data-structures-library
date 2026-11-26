# Algorithms Library

Algorithms Library is a Java 21 library for comparator-based sorting, basic collections and graph traversal. It pairs seeded correctness checks with repeatable comparisons against standard Java operations. The Algorithms served as an educational reference. This library consists of a small original API with explicit behavior and invariants. [The Algorithms](https://the-algorithms.com/) · [Documentation](docs/README.md)

## Build and verify

Use JDK 21, Maven 3.9, Python 3 and PowerShell. Maven resolves pinned build plugins and test dependencies. The library itself uses the JDK at runtime.

```powershell
pwsh -NoProfile -File scripts/verify.ps1
```

The verifier checks UTF-8 formatting, compiles with `-Xlint:all -Werror`, runs JUnit and the seeded property tests, builds a library JAR and runs the example and short benchmark suite from that JAR. Results and the artifact are under `target/`. [Verification details](docs/RELEASE_EVIDENCE.md)

## Use the API

Add `target/algorithms-library-0.1.0.jar` to the application classpath. In a caller with `import dev.algorithms.sort.Sorts;` and `import java.util.Comparator;`, the following keeps the array and sorts it in place.

```java
Integer[] values = {7, -2, 7, 3};
Sorts.mergeSort(values, Comparator.naturalOrder());
```

The example also adds and removes unique keys in a BST, updates a key in the chained map and drains the smallest heap priority. On a directed graph, it checks that BFS and unit-weight Dijkstra both reach Harbor in two hops from Depot, and that the disconnected Island is absent from both distance maps. [Runnable example](examples/dev/algorithms/demo/LibraryExample.java)

| Public API | Contract |
| --- | --- |
| `Sorts` | Insertion, merge, quick and heap sorts mutate a supplied array under a comparator. All preserve duplicates. Insertion and merge preserve relative order of comparator ties. |
| `BinarySearchTree<T>` | Iterative unbalanced tree with comparator-based uniqueness, insertion, lookup, deletion and ordered snapshots. |
| `ChainedHashMap<K,V>` | Value replacement, lookup and removal with separate chains and growth at the 75% threshold. |
| `BinaryHeap<T>` | Comparator-configured minimum heap with push, peek and pop. Equal priorities have unspecified relative order. |
| `Graph<T>` | Directed or undirected adjacency graph. BFS and iterative DFS follow neighbor insertion order. BFS and unit-weight Dijkstra return reachable hop distances. |

Mutable structures require caller synchronization. Keys must maintain their comparison, equality and hashing behavior while stored. The BST can reach linear height, long collision chains can cause linear map operations, and median-of-three quicksort has quadratic worst-case time. Dijkstra is scoped to unit weights for the controlled comparison. [API contract](docs/SPEC.md) · [Complexity](docs/COMPLEXITY.md) · [Benchmarks](docs/BENCHMARK.md)

[MIT License](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md)
