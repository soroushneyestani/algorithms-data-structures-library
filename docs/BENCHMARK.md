# Benchmark methodology

The benchmark measures complete workloads on synthetic inputs. It compares the library's sorting and collection APIs with Java standard-library operations using equivalent inputs. A separate graph experiment compares BFS and unit-weight Dijkstra on the same directed graph. The source includes the [benchmark driver](../benchmarks/dev/algorithms/bench/LibraryBenchmark.java) and a [hop-distance example](../examples/dev/algorithms/demo/LibraryExample.java).

## Reproduce a run

Use Java 21, Maven, Python 3 and PowerShell 7. Open a clean Git checkout of the source to be measured and run the following commands from its root. The verifier builds the library JAR and compiles the benchmark and example classes. The class path separator adapts to the host operating system.

```powershell
$source = (git rev-parse --verify HEAD).Trim()
if (git status --porcelain) { throw 'Run benchmarks from a clean source checkout.' }
pwsh -NoProfile -File scripts/verify.ps1
if ($LASTEXITCODE -ne 0) { throw 'Verification failed.' }
$classPath = 'target/algorithms-library-0.1.0.jar' + [IO.Path]::PathSeparator + 'target/example-benchmark-classes'
java -Xms512m -Xmx512m -cp $classPath dev.algorithms.bench.LibraryBenchmark --commit $source |
    Set-Content -LiteralPath 'target/benchmark-full.csv' -Encoding utf8NoBOM
if ($LASTEXITCODE -ne 0) { throw 'Benchmark failed.' }
Get-FileHash -LiteralPath 'target/benchmark-full.csv' -Algorithm SHA256
```

Use the same Java 21 executable for the verifier and the benchmark. The full mode requires the caller to supply the exact 40-character source identifier. The CSV records the supplied identifier alongside the runtime, operating system, architecture, logical CPUs, reported total memory and JVM heap limit.

For a quick execution check using the same compiled classes, run the smoke mode. CI uses this mode to exercise the workload and result checks on a small fixture. Its timings describe that particular short execution.

```powershell
java -ea -Xmx256m -cp $classPath dev.algorithms.bench.LibraryBenchmark --smoke
```

## Inputs and comparisons

| Workload | Full inputs | Compared operations |
| --- | --- | --- |
| Sorting | 128, 1,024 and 4,096 boxed integers per array. Uniform random, sorted, reversed, nearly sorted, many duplicates and organ-pipe inputs | Insertion, merge, quick and heap sort versus `Arrays.sort(T[], Comparator)` |
| Map | 128, 2,048 and 16,384 distinct shuffled keys | Build an empty `ChainedHashMap` or `HashMap`, then put, get and remove all associations |
| Ordered set | The same shuffled keys and sizes as the map workload | Build an empty `BinarySearchTree` or `TreeSet`, then add, find and remove every key |
| Priority queue | 128, 2,048 and 16,384 integers drawn from nine priorities | Build an empty `BinaryHeap` or `PriorityQueue`, push all values, then pop every comparator minimum |
| Hop distances | Directed sparse graphs with 256 vertices and 1,024 arcs, or 4,096 vertices and 16,384 arcs. Directed dense graphs with 128 vertices and 8,192 arcs, or 512 vertices and 131,072 arcs | Compute reachable unit-weight distances from vertex zero with BFS and Dijkstra on each identical graph |

The root seed is `823741093`. Sorting derives its seed as `root + 31 * size + distributionIndex` in the table's order. The generator takes full-range `Random.nextInt()` values for the random case. Nearly sorted inputs begin sorted and undergo `max(1, size / 100)` seeded swaps. Duplicate-heavy arrays use integers from −4 through 4. An organ-pipe value at index `i` is `min(i, size - 1 - i)`. The comparisons use natural ordering over boxed integers. Equal values retain their multiplicity. Applications that depend on the identity order of comparator-equal records should choose a stable sort. [Arrays API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Arrays.html) · [Sort contracts and complexity](COMPLEXITY.md)

The map, set and priority queue seed is `root + size`. Fisher–Yates shuffles the unique keys `0` through `size - 1`. Map values are deterministically derived by XOR with `0x5A5A5A5A`. The priority queue uses the duplicate-heavy integer generator. The implementations use default capacity and comparator choices appropriate to the selected workload. Each timed collection cycle includes construction and any resizing. [HashMap API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html) · [TreeSet API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/TreeSet.html) · [PriorityQueue API](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/PriorityQueue.html)

Each graph starts with a directed cycle that makes every vertex reachable. Each vertex receives seeded random distinct non-self arcs until it reaches the configured out-degree. The seed is `root + 31 * vertexCount + outDegree`. Both algorithms use the same completed graph and start vertex. Their complete distance maps are compared before timing begins. The fixture also checks that the start is zero hops away and that vertex one is one hop away. The small example demonstrates a two-hop route and a disconnected vertex.

## Measurement and interpretation

Full mode runs 116 cases in a single JVM process. Each case runs five warm-up samples and seven measured samples with eight complete workloads per sample. Smoke mode uses 38 cases, two warm-ups and three measured samples with two workloads each. Its sorting and collection inputs contain 32 elements and its graph contains 16 vertices and 48 arcs.

Fixture generation, boxing of input values, sort-array copying and result validation take place outside the timer. The timed portion uses `System.nanoTime()` and retains results for checking. Sorting validates element-by-element equality with a sorted reference, collection cycles check lookup results or an order-sensitive checksum, and each graph result is compared with the verified distance map. Each CSV row reports the minimum, median and maximum sampled time divided by the number of complete workloads in its sample. An input size of 4,096 for sorting means a full sort of one 4,096-element array. A size of 16,384 for a map cycle means inserting, looking up and removing all 16,384 keys. Graph size is the vertex count and the distribution label records the arc count.

The allocation column gives median current-thread allocated bytes per workload when the JVM supplies thread allocation counters. `NA` indicates unavailable accounting. Timings include allocations made by the algorithm, its result containers and the measured collection cycles. JVM compilation, garbage collection and system load can contribute to the observed spread. The fixed-order measurements characterize these workloads on the recorded machine. The independent [complexity table](COMPLEXITY.md) describes asymptotic bounds and assumptions.

## Windows measurements

The full Windows run measured the original implementation on 2026-11-26. The release uses an independent source history. Its 15 benchmark-relevant files are byte-identical to the measured revision. The file-set fingerprint is `4f3386bd3940b74b70986a01afc0fce5cbf4e67cce6d403a58515056116ea718`. To reproduce it, compute SHA-256 over UTF-8 records sorted by repository-relative path, using one lowercase file SHA-256, two spaces, a slash-separated path and one LF per record. Include every file under `src/`, `examples/` and `benchmarks/`, plus `pom.xml`, `scripts/check_format.py` and `scripts/verify.ps1`. It used Windows 11 AMD64, an Intel Core i5-13500H reporting 16 logical processors, 68,426,391,552 bytes of system memory, and Eclipse Temurin `21.0.13.1+2-LTS` with a 512 MiB initial and maximum JVM heap. The run validated all 116 cases and recorded 6,496 timed workloads. The retained `windows-full.csv` contains all sizes and sample summaries, with SHA-256 `9f0ff17cbcbe5a6a9db1cc2098bbea1266478a7ee7d6231600e64e7defac6df3`.

### Sorting 4,096 boxed integers

All times below are medians in microseconds for one complete array sort. The range and allocated bytes describe the random case.

| Implementation | Random µs | Random range µs | Random bytes | Sorted µs | Reversed µs | Nearly sorted µs | Duplicates µs | Organ pipe µs |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Insertion | 6,893.863 | 6,857.275–7,082.700 | 0 | 10.763 | 13,915.100 | 221.150 | 6,285.463 | 6,939.500 |
| Merge | 439.763 | 431.025–477.500 | 16,400 | 17.150 | 285.600 | 113.975 | 338.313 | 157.788 |
| Quick | 365.663 | 361.538–371.450 | 0 | 495.113 | 376.525 | 218.875 | 68.350 | 552.825 |
| Heap | 313.825 | 311.725–326.750 | 0 | 231.450 | 240.650 | 241.913 | 246.613 | 241.750 |
| `Arrays.sort` | 1,136.388 | 753.450–1,180.200 | 15,696 | 3.275 | 7.163 | 50.638 | 365.775 | 17.263 |

`Arrays.sort` recorded the lowest median on the sorted, reversed, nearly sorted and organ-pipe arrays at this size. Three-way quicksort recorded 68.350 µs on the nine-value fixture. Insertion sort measured 10.763 µs on sorted input and 13,915.100 µs on reversed input, illustrating the cost of shifting many values. Merge sort allocated its working array each time, including on ordered data. The random-data `Arrays.sort` range shows more variability than the other four algorithms in this run.

### Collection cycles of 16,384 items

Each value is the cost of the complete cycle, with default construction and any growth included.

| Cycle | Implementation | Median ms | Range ms | Median allocated bytes |
| --- | --- | ---: | ---: | ---: |
| Put, get, remove | `ChainedHashMap` | 0.535 | 0.496–0.609 | 786,680 |
| Put, get, remove | `HashMap` | 0.483 | 0.471–0.519 | 786,656 |
| Add, contains, remove | `BinarySearchTree` | 4.958 | 4.920–5.493 | 393,288 |
| Add, contains, remove | `TreeSet` | 5.228 | 5.185–5.270 | 655,472 |
| Push, pop | `BinaryHeap` | 1.506 | 1.481–1.539 | 253,360 |
| Push, pop | `PriorityQueue` | 1.270 | 1.228–1.327 | 236,872 |

The standard map and priority queue recorded lower medians on these cycles. The two tree ranges overlap for the shuffled fixture. Ordered insertion can make the unbalanced tree substantially deeper, as documented in the complexity table.

### All reachable hop distances

Both algorithms returned equal distance maps for every graph. Each timing is one full distance calculation from vertex zero.

| Graph | Vertices | Arcs | BFS median µs | BFS range µs | Dijkstra median µs | Dijkstra range µs |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Sparse | 256 | 1,024 | 95.5 | 38.3–119.2 | 199.4 | 161.6–260.7 |
| Sparse | 4,096 | 16,384 | 549.4 | 527.6–641.9 | 854.9 | 846.4–883.7 |
| Dense | 128 | 8,192 | 48.4 | 48.0–72.3 | 43.9 | 40.7–65.8 |
| Dense | 512 | 131,072 | 1,516.5 | 1,461.9–1,694.3 | 1,256.5 | 1,160.2–1,414.4 |

BFS recorded lower medians on both sparse graphs and unit-weight Dijkstra recorded lower medians on both dense graphs in this run. These are observations of the specific implementations, including their map and queue operations. For unit-weight graphs, BFS offers the simpler traversal and the linear expected time bound under the documented hashing assumptions.
