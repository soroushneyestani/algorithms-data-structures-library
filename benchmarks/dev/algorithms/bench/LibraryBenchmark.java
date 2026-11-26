package dev.algorithms.bench;

import com.sun.management.OperatingSystemMXBean;
import com.sun.management.ThreadMXBean;
import dev.algorithms.collections.BinaryHeap;
import dev.algorithms.collections.ChainedHashMap;
import dev.algorithms.graph.Graph;
import dev.algorithms.sort.Sorts;
import dev.algorithms.tree.BinarySearchTree;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Reproducible single-process comparison harness for the supplied Java workloads. */
public final class LibraryBenchmark {
    private static final long ROOT_SEED = 823_741_093L;
    private static final Comparator<Integer> ORDER = Comparator.naturalOrder();
    private static final ThreadMXBean ALLOCATION_COUNTER = allocationCounter();

    private LibraryBenchmark() {
    }

    public static void main(String[] args) {
        Settings settings = Settings.parse(args);
        printMetadata(settings);
        benchmarkSorting(settings);
        benchmarkCollections(settings);
        benchmarkGraphs(settings);
    }

    private static void printMetadata(Settings settings) {
        Runtime runtime = Runtime.getRuntime();
        System.out.println("# source_commit=" + settings.commit());
        System.out.println("# mode=" + (settings.smoke() ? "smoke" : "full"));
        System.out.println("# java=" + Runtime.version() + " " + System.getProperty("java.vendor"));
        System.out.println("# vm=" + System.getProperty("java.vm.name"));
        System.out.println("# os=" + System.getProperty("os.name") + " " + System.getProperty("os.version")
                + " " + System.getProperty("os.arch"));
        System.out.println("# logical_processors=" + runtime.availableProcessors());
        String processor = System.getenv("PROCESSOR_IDENTIFIER");
        if (processor != null && !processor.isBlank()) {
            System.out.println("# processor_identifier=" + processor);
        }
        System.out.println("# max_heap_bytes=" + runtime.maxMemory());
        if (ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean operatingSystem) {
            System.out.println("# total_memory_bytes=" + operatingSystem.getTotalMemorySize());
        }
        System.out.println("# allocations=current-thread allocated bytes, excluding fixture setup and validation");
        System.out.println("# timing=System.nanoTime, nanoseconds per complete dataset workload");
        System.out.println("workload,implementation,distribution,input_size,seed,workloads_per_sample,warmups,trials,"
                + "min_ns_per_workload,median_ns_per_workload,max_ns_per_workload,median_allocated_bytes_per_workload");
    }

    private static void benchmarkSorting(Settings settings) {
        List<SortAlgorithm> algorithms = List.of(
                new SortAlgorithm("insertion", values -> Sorts.insertionSort(values, ORDER)),
                new SortAlgorithm("merge", values -> Sorts.mergeSort(values, ORDER)),
                new SortAlgorithm("quick", values -> Sorts.quickSort(values, ORDER)),
                new SortAlgorithm("heap", values -> Sorts.heapSort(values, ORDER)),
                new SortAlgorithm("java_arrays_sort", values -> Arrays.sort(values, ORDER)));
        int[] sizes = settings.smoke() ? new int[]{32} : new int[]{128, 1024, 4096};
        for (int size : sizes) {
            for (Distribution distribution : Distribution.values()) {
                long seed = ROOT_SEED + 31L * size + distribution.ordinal();
                Integer[] input = sortingInput(size, distribution, seed);
                Integer[] expected = input.clone();
                Arrays.sort(expected, ORDER);
                for (SortAlgorithm algorithm : algorithms) {
                    String label = distribution.name().toLowerCase(Locale.ROOT);
                    measure("sort", algorithm.name(), label, size, seed, settings,
                            () -> prepareSort(input, expected, algorithm.sort(), settings.batch()));
                }
            }
        }
    }

    private static Integer[] sortingInput(int size, Distribution distribution, long seed) {
        Random random = new Random(seed);
        Integer[] input = new Integer[size];
        for (int i = 0; i < size; i++) {
            input[i] = switch (distribution) {
                case RANDOM -> random.nextInt();
                case SORTED, NEARLY_SORTED -> i - size / 2;
                case REVERSED -> size / 2 - i;
                case DUPLICATES -> random.nextInt(9) - 4;
                case ORGAN_PIPE -> Math.min(i, size - 1 - i);
            };
        }
        if (distribution == Distribution.NEARLY_SORTED) {
            for (int i = 0; i < Math.max(1, size / 100); i++) {
                swap(input, random.nextInt(size), random.nextInt(size));
            }
        }
        return input;
    }

    private static Trial prepareSort(Integer[] input, Integer[] expected, Consumer<Integer[]> sort, int batch) {
        List<Integer[]> copies = new ArrayList<>(batch);
        for (int i = 0; i < batch; i++) {
            copies.add(input.clone());
        }
        return new Trial(() -> copies.forEach(sort), () -> {
            for (Integer[] copy : copies) {
                require(Arrays.equals(copy, expected), "Sort output differed from the reference.");
            }
        });
    }

    private static void benchmarkCollections(Settings settings) {
        int[] sizes = settings.smoke() ? new int[]{32} : new int[]{128, 2048, 16384};
        for (int size : sizes) {
            long seed = ROOT_SEED + size;
            Integer[] keys = uniqueShuffledKeys(size, seed);
            Integer[] values = new Integer[size];
            long sum = 0;
            for (int i = 0; i < size; i++) {
                values[i] = keys[i] ^ 0x5A5A5A5A;
                sum += values[i];
            }
            benchmarkMap(settings, keys, values, seed, 2 * sum);
            benchmarkTree(settings, keys, seed);
            benchmarkHeap(settings, size, seed);
        }
    }

    private static Integer[] uniqueShuffledKeys(int size, long seed) {
        Random random = new Random(seed);
        Integer[] keys = new Integer[size];
        Arrays.setAll(keys, index -> index);
        for (int i = size - 1; i > 0; i--) {
            swap(keys, i, random.nextInt(i + 1));
        }
        return keys;
    }

    private static void benchmarkMap(Settings settings, Integer[] keys, Integer[] values, long seed, long expected) {
        measure("put_get_remove", "chained_hash_map", "shuffled_unique", keys.length, seed, settings,
                () -> prepareChecksums(settings.batch(), expected, () -> {
                    ChainedHashMap<Integer, Integer> map = new ChainedHashMap<>();
                    return mapCycle(keys, values, map::put, map::get, map::remove);
                }));
        measure("put_get_remove", "java_hash_map", "shuffled_unique", keys.length, seed, settings,
                () -> prepareChecksums(settings.batch(), expected, () -> {
                    HashMap<Integer, Integer> map = new HashMap<>();
                    return mapCycle(keys, values, map::put, map::get, map::remove);
                }));
    }

    private static long mapCycle(Integer[] keys, Integer[] values, BiConsumer<Integer, Integer> put,
                                 Function<Integer, Integer> get, Function<Integer, Integer> remove) {
        for (int i = 0; i < keys.length; i++) {
            put.accept(keys[i], values[i]);
        }
        long checksum = 0;
        for (Integer key : keys) {
            checksum += get.apply(key);
        }
        for (Integer key : keys) {
            checksum += remove.apply(key);
        }
        return checksum;
    }

    private static void benchmarkTree(Settings settings, Integer[] keys, long seed) {
        long expected = 2L * keys.length;
        measure("add_contains_remove", "binary_search_tree", "shuffled_unique", keys.length, seed, settings,
                () -> prepareChecksums(settings.batch(), expected, () -> {
                    BinarySearchTree<Integer> tree = new BinarySearchTree<>(ORDER);
                    return treeCycle(keys, tree::add, tree::contains, tree::remove);
                }));
        measure("add_contains_remove", "java_tree_set", "shuffled_unique", keys.length, seed, settings,
                () -> prepareChecksums(settings.batch(), expected, () -> {
                    TreeSet<Integer> tree = new TreeSet<>(ORDER);
                    return treeCycle(keys, tree::add, tree::contains, tree::remove);
                }));
    }

    private static long treeCycle(Integer[] keys, Consumer<Integer> add, Predicate<Integer> contains,
                                  Predicate<Integer> remove) {
        for (Integer key : keys) {
            add.accept(key);
        }
        long checksum = 0;
        for (Integer key : keys) {
            checksum += contains.test(key) ? 1 : 0;
        }
        for (Integer key : keys) {
            checksum += remove.test(key) ? 1 : 0;
        }
        return checksum;
    }

    private static void benchmarkHeap(Settings settings, int size, long seed) {
        Integer[] values = sortingInput(size, Distribution.DUPLICATES, seed);
        Integer[] ordered = values.clone();
        Arrays.sort(ordered, ORDER);
        long fingerprint = 1;
        for (int value : ordered) {
            fingerprint = 31 * fingerprint + value;
        }
        long expected = fingerprint;
        measure("push_pop", "binary_heap", "duplicates", size, seed, settings,
                () -> prepareChecksums(settings.batch(), expected, () -> {
                    BinaryHeap<Integer> heap = new BinaryHeap<>(ORDER);
                    return heapCycle(values, heap::push, heap::pop);
                }));
        measure("push_pop", "java_priority_queue", "duplicates", size, seed, settings,
                () -> prepareChecksums(settings.batch(), expected, () -> {
                    PriorityQueue<Integer> queue = new PriorityQueue<>(ORDER);
                    return heapCycle(values, queue::offer, queue::poll);
                }));
    }

    private static long heapCycle(Integer[] values, Consumer<Integer> push, Supplier<Integer> pop) {
        for (Integer value : values) {
            push.accept(value);
        }
        long fingerprint = 1;
        for (int i = 0; i < values.length; i++) {
            fingerprint = 31 * fingerprint + pop.get();
        }
        return fingerprint;
    }

    private static Trial prepareChecksums(int batch, long expected, LongSupplier workload) {
        long[] checksums = new long[batch];
        return new Trial(() -> {
            for (int i = 0; i < checksums.length; i++) {
                checksums[i] = workload.getAsLong();
            }
        }, () -> {
            for (long checksum : checksums) {
                require(checksum == expected, "Collection output differed from the reference.");
            }
        });
    }

    private static void benchmarkGraphs(Settings settings) {
        if (settings.smoke()) {
            compareDistances(settings, 16, 3, "sparse");
            return;
        }
        compareDistances(settings, 256, 4, "sparse");
        compareDistances(settings, 4096, 4, "sparse");
        compareDistances(settings, 128, 64, "dense");
        compareDistances(settings, 512, 256, "dense");
    }

    private static void compareDistances(Settings settings, int size, int outDegree, String label) {
        long seed = ROOT_SEED + 31L * size + outDegree;
        Graph<Integer> graph = directedGraph(size, outDegree, seed);
        Map<Integer, Integer> expected = graph.breadthFirstDistances(0);
        Map<Integer, Integer> dijkstra = graph.unitWeightDijkstraDistances(0);
        require(expected.size() == size && expected.get(0) == 0 && expected.get(1) == 1 && expected.equals(dijkstra),
                "BFS and unit-weight Dijkstra failed to match on the fixed graph.");
        String workload = label + "_e" + ((long) size * outDegree);
        measure("hop_distances", "bfs", workload, size, seed, settings,
                () -> prepareDistances(settings.batch(), expected, () -> graph.breadthFirstDistances(0)));
        measure("hop_distances", "unit_weight_dijkstra", workload, size, seed, settings,
                () -> prepareDistances(settings.batch(), expected, () -> graph.unitWeightDijkstraDistances(0)));
    }

    private static Graph<Integer> directedGraph(int size, int outDegree, long seed) {
        Random random = new Random(seed);
        Graph<Integer> graph = new Graph<>(true);
        for (int vertex = 0; vertex < size; vertex++) {
            graph.addVertex(vertex);
        }
        for (int from = 0; from < size; from++) {
            graph.addEdge(from, (from + 1) % size);
            for (int added = 1; added < outDegree;) {
                int to = random.nextInt(size);
                if (to != from && graph.addEdge(from, to)) {
                    added++;
                }
            }
        }
        return graph;
    }

    private static Trial prepareDistances(int batch, Map<Integer, Integer> expected,
                                          Supplier<Map<Integer, Integer>> distances) {
        List<Map<Integer, Integer>> results = new ArrayList<>(batch);
        return new Trial(() -> {
            for (int i = 0; i < batch; i++) {
                results.add(distances.get());
            }
        }, () -> {
            for (Map<Integer, Integer> result : results) {
                require(result.equals(expected), "Measured traversal output differed from the reference.");
            }
        });
    }

    private static void measure(String operation, String implementation, String distribution, int size, long seed,
                                Settings settings, Supplier<Trial> prepare) {
        long[] times = new long[settings.trials()];
        long[] allocations = new long[settings.trials()];
        for (int i = -settings.warmups(); i < settings.trials(); i++) {
            Trial trial = prepare.get();
            long allocatedBefore = allocatedBytes();
            long start = System.nanoTime();
            trial.run().run();
            long elapsed = System.nanoTime() - start;
            long allocatedAfter = allocatedBytes();
            trial.check().run();
            if (i >= 0) {
                times[i] = elapsed;
                allocations[i] = allocatedBefore < 0 || allocatedAfter < 0 ? -1 : allocatedAfter - allocatedBefore;
            }
        }
        Arrays.sort(times);
        Arrays.sort(allocations);
        String medianAllocation = allocations[0] < 0 ? "NA" : String.format(Locale.ROOT, "%.1f",
                (double) allocations[allocations.length / 2] / settings.batch());
        System.out.printf(Locale.ROOT, "%s,%s,%s,%d,%d,%d,%d,%d,%.1f,%.1f,%.1f,%s%n",
                operation, implementation, distribution, size, seed, settings.batch(), settings.warmups(),
                settings.trials(), (double) times[0] / settings.batch(),
                (double) times[times.length / 2] / settings.batch(),
                (double) times[times.length - 1] / settings.batch(), medianAllocation);
    }

    private static ThreadMXBean allocationCounter() {
        if (ManagementFactory.getThreadMXBean() instanceof ThreadMXBean allocation
                && allocation.isThreadAllocatedMemorySupported() && allocation.isThreadAllocatedMemoryEnabled()) {
            return allocation;
        }
        return null;
    }

    private static long allocatedBytes() {
        return ALLOCATION_COUNTER == null ? -1
                : ALLOCATION_COUNTER.getThreadAllocatedBytes(Thread.currentThread().threadId());
    }

    private static void swap(Integer[] array, int left, int right) {
        Integer temporary = array[left];
        array[left] = array[right];
        array[right] = temporary;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private enum Distribution {
        RANDOM, SORTED, REVERSED, NEARLY_SORTED, DUPLICATES, ORGAN_PIPE
    }

    private record SortAlgorithm(String name, Consumer<Integer[]> sort) {
    }

    private record Trial(Runnable run, Runnable check) {
    }

    private record Settings(boolean smoke, String commit) {
        private static Settings parse(String[] args) {
            boolean smoke = false;
            String commit = "unspecified";
            for (int i = 0; i < args.length; i++) {
                if ("--smoke".equals(args[i]) && !smoke) {
                    smoke = true;
                } else if ("--commit".equals(args[i]) && "unspecified".equals(commit)
                        && i + 1 < args.length && args[i + 1].matches("[0-9a-f]{40}")) {
                    commit = args[++i];
                } else {
                    throw new IllegalArgumentException("Usage: LibraryBenchmark [--smoke] [--commit SOURCE_SHA]");
                }
            }
            if (!smoke && "unspecified".equals(commit)) {
                throw new IllegalArgumentException("A full benchmark requires --commit SOURCE_SHA.");
            }
            return new Settings(smoke, commit);
        }

        private int warmups() {
            return smoke ? 2 : 5;
        }

        private int trials() {
            return smoke ? 3 : 7;
        }

        private int batch() {
            return smoke ? 2 : 8;
        }
    }
}
