# 0001 Library language, API and benchmark scope

Accepted 2026-11-26.

Use Java 21 LTS for the complete library, Java examples and benchmark workloads. The checked Windows toolchain is Eclipse Temurin 21.0.13.1+2 and Maven 3.9.16. The build targets Java 21. Maven resolves pinned build plugins and JUnit Jupiter 6.1.3 for tests. Python 3 is used for text-format and source archive verification. The public classes use Java comparators and collections without external runtime dependencies. [Third-party notices](../../THIRD_PARTY_NOTICES.md)

The modules separate in-place array sorting, a deliberately unbalanced binary search tree, an explicit chained hash table, a binary heap, and a vertex and adjacency based graph. The API favors observable return values and invariant tests over implementation access for consumers. Seeded generated tests use independent standard collection models or reachability references.

The brief requires a controlled comparison of BFS and Dijkstra on identical unweighted inputs. Dijkstra is exposed as a unit-weight comparison; the scope ends at traversal and hop distances on that graph. Standard API comparisons use the same seeds and input sizes and separate fixture setup from the measured operation. JVM warm-up, repeated observations and sample variability are reported.

The Algorithms was reviewed as a living educational catalog. Its Java repository currently distributes many contributed examples under MIT. Here the focus is a small original API with reproducible correctness and cost comparisons. [Reference site](https://the-algorithms.com/) · [Upstream Java license](https://github.com/TheAlgorithms/Java/blob/master/LICENSE) · [Java 21 Arrays API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Arrays.html)
