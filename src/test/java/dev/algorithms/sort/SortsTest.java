package dev.algorithms.sort;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

final class SortsTest {
    private static final long SEED = 0x534F5254L;
    private static final Comparator<Integer> ASCENDING = Comparator.naturalOrder();

    @Test
    void matchesJdkOnEmptySingletonOrderedAndDuplicateInputs() {
        List<Integer[]> fixtures = List.of(
                new Integer[0],
                new Integer[] {1},
                new Integer[] {-5, -2, 0, 3, 6},
                new Integer[] {6, 3, 0, -2, -5},
                new Integer[] {-7, -7, -7, -7},
                new Integer[] {0, -2, 4, -2, 0, Integer.MAX_VALUE, Integer.MIN_VALUE});
        for (Integer[] fixture : fixtures) {
            assertMatchesJdk(fixture, ASCENDING, Arrays.toString(fixture));
            assertMatchesJdk(fixture, ASCENDING.reversed(), Arrays.toString(fixture));
        }
        assertMatchesJdk(new Integer[] {null, 3, null, -4, 0}, Comparator.nullsFirst(ASCENDING), "nullable");
    }

    @Test
    void preservesStableOrderForEqualKeysWherePromised() {
        Tagged[] input = {new Tagged(2, 0), new Tagged(1, 1), new Tagged(2, 2),
            new Tagged(0, 3), new Tagged(1, 4), new Tagged(2, 5)};
        Comparator<Tagged> byKey = Comparator.comparingInt(Tagged::key);
        Tagged[] expected = input.clone();
        Arrays.sort(expected, byKey);
        for (NamedSorter<Tagged> sorter : SortsTest.<Tagged>sorters()) {
            Tagged[] actual = input.clone();
            sorter.sort().apply(actual, byKey);
            assertEquals(Set.of(input), Set.of(actual), sorter.name());
            assertArrayEquals(Arrays.stream(expected).mapToInt(Tagged::key).toArray(),
                    Arrays.stream(actual).mapToInt(Tagged::key).toArray(), sorter.name());
            if (sorter.stable()) {
                assertArrayEquals(expected, actual, sorter.name());
            }
        }
    }

    @Test
    void seededValuesHaveJdkOrderingAndExactMultiplicity() {
        SplittableRandom random = new SplittableRandom(SEED);
        for (int trial = 0; trial < 240; trial++) {
            Integer[] input = new Integer[random.nextInt(193)];
            boolean duplicateHeavy = trial % 2 == 0;
            for (int index = 0; index < input.length; index++) {
                input[index] = duplicateHeavy ? random.nextInt(-8, 9) : random.nextInt();
            }
            Comparator<Integer> order = trial % 3 == 0 ? ASCENDING.reversed() : ASCENDING;
            assertMatchesJdk(input, order, "seed " + SEED + ", trial " + trial);
        }
    }

    @Test
    void divideAndConquerSortsHandleLargeDuplicateAndAdversarialArrays() {
        SplittableRandom random = new SplittableRandom(SEED);
        Integer[] randomized = new Integer[40_000];
        for (int index = 0; index < randomized.length; index++) {
            randomized[index] = random.nextInt(-64, 65);
        }
        Integer[] organPipe = new Integer[8_193];
        for (int index = 0; index < organPipe.length; index++) {
            organPipe[index] = Math.min(index, organPipe.length - 1 - index);
        }
        for (Integer[] input : List.of(randomized, organPipe)) {
            Integer[] expected = input.clone();
            Arrays.sort(expected, ASCENDING);
            for (NamedSorter<Integer> sorter : SortsTest.<Integer>sorters().subList(1, 4)) {
                Integer[] actual = input.clone();
                sorter.sort().apply(actual, ASCENDING);
                assertArrayEquals(expected, actual, sorter.name() + ", length " + input.length);
            }
        }
    }

    @Test
    void requiresAnArrayAndComparatorEvenForTrivialInputs() {
        for (NamedSorter<Integer> sorter : SortsTest.<Integer>sorters()) {
            assertThrows(NullPointerException.class, () -> sorter.sort().apply(null, ASCENDING), sorter.name());
            assertThrows(NullPointerException.class, () -> sorter.sort().apply(new Integer[0], null), sorter.name());
        }
    }

    private static void assertMatchesJdk(Integer[] input, Comparator<Integer> order, String trial) {
        Integer[] expected = input.clone();
        Arrays.sort(expected, order);
        for (NamedSorter<Integer> sorter : SortsTest.<Integer>sorters()) {
            Integer[] actual = input.clone();
            sorter.sort().apply(actual, order);
            assertArrayEquals(expected, actual, sorter.name() + ", " + trial);
        }
    }

    private static <T> List<NamedSorter<T>> sorters() {
        return List.of(new NamedSorter<>("insertion", true, Sorts::insertionSort),
                new NamedSorter<>("merge", true, Sorts::mergeSort),
                new NamedSorter<>("quick", false, Sorts::quickSort),
                new NamedSorter<>("heap", false, Sorts::heapSort));
    }

    private record Tagged(int key, int arrival) {
    }

    private record NamedSorter<T>(String name, boolean stable, Sorter<T> sort) {
    }

    @FunctionalInterface
    private interface Sorter<T> {
        void apply(T[] values, Comparator<? super T> comparator);
    }
}
