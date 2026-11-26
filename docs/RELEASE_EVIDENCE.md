# Source release verification

The verifier builds the Java 21 library JAR, runs the JUnit suites with assertions and a 256 MiB test heap, compiles the example and benchmark against the resulting JAR, and executes both. Java compiler lint warnings are errors. Text checks enforce LF and UTF-8 and check tabs and trailing whitespace in Java and Maven source files.

| Suite | Cases | Coverage |
| --- | ---: | --- |
| Sorting | 5 | Preserved multiset and comparator order against `Arrays.sort`, stability, empty and singleton inputs, duplicates, and large duplicate-heavy and organ-pipe inputs. |
| Binary search tree | 6 | Reference `TreeSet` mutations, iterative deep-tree traversal, key equality and leaf, one-child, two-child and root deletion. |
| Chained hash map | 5 | Expected `HashMap` behavior, deliberate collisions, repeated growth and preservation of key-value associations. |
| Binary heap | 5 | Expected `PriorityQueue` behavior and an independent parent-child invariant after generated mutations. |
| Graph | 6 | Directed and undirected fixtures, deterministic traversal, unreachable vertices, cycles and loops, long chains, dense graphs, and distances against an independent Floyd–Warshall model. |

The sorting generator uses seed `0x534F5254` for 240 fixtures. Graph generation uses `0x47524150484C` for 72 fixtures and checks every start vertex. The tree uses seeds `0x2FC5910F` and `0x34AF920D` for two sequences of 1,600 operations. The chained map uses `0x1A082D6B` and `0x44B50663` for two sequences of 2,000 operations, plus 400 constant-hash inserts. The heap uses `0x602983D1` and `0x120AF6E5` for two sequences of 2,000 operations. Failures identify the corresponding seed and case. The fixed seeds turn generated checks into repeatable regression tests over a finite sample. Standalone fuzz targets in v0.1.0: zero.

The clean Ubuntu workflow runs the same verifier on push and pull requests, checks the JAR dependency boundary with `jdeps` and validates local Markdown links. It uploads the JUnit XML, sample output and runtime module report, scans reachable history for secrets, and builds the exact source archive. Full performance measurements use a separate benchmark invocation. [Workflow](../.github/workflows/ci.yml) · [Benchmark method and findings](BENCHMARK.md)

From a Git checkout containing the reviewed commit, use the full SHA as the argument.

```powershell
python -B scripts/release_source.py build $reviewedCommit
python -B scripts/release_source.py verify $reviewedCommit
```

The packager checks the approved path inventory, records the exact commit in the ZIP comment and verifies Git blob contents, mode, checksum and ZIP integrity. [v0.1.0 notes](releases/v0.1.0.md) · [License and scope](../THIRD_PARTY_NOTICES.md)
