package dev.algorithms.sort;

import java.util.Comparator;
import java.util.Objects;

/**
 * In-place array sorting algorithms ordered by an explicit comparator.
 *
 * <p>Each method requires a non-null array and a comparator that defines a consistent total order
 * for its elements. The comparator determines whether null elements are supported.
 */
public final class Sorts {
    private Sorts() {
    }

    /** Sorts by stable insertion, shifting only elements strictly greater than the next input. */
    public static <T> void insertionSort(T[] values, Comparator<? super T> comparator) {
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(comparator, "comparator");
        for (int index = 1; index < values.length; index++) {
            T value = values[index];
            int slot = index;
            while (slot > 0 && comparator.compare(value, values[slot - 1]) < 0) {
                values[slot] = values[slot - 1];
                slot--;
            }
            values[slot] = value;
        }
    }

    /** Sorts by stable merging, using one auxiliary array and skipping already ordered joins. */
    public static <T> void mergeSort(T[] values, Comparator<? super T> comparator) {
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(comparator, "comparator");
        if (values.length > 1) {
            mergeSortRange(values, values.clone(), 0, values.length, comparator);
        }
    }

    /** Sorts by three-way partitioning, with deterministic pivots and a bounded recursion stack. */
    public static <T> void quickSort(T[] values, Comparator<? super T> comparator) {
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(comparator, "comparator");
        quickSortRange(values, 0, values.length, comparator);
    }

    /** Sorts by building and draining a comparator maximum heap within the original array. */
    public static <T> void heapSort(T[] values, Comparator<? super T> comparator) {
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(comparator, "comparator");
        for (int root = values.length / 2 - 1; root >= 0; root--) {
            siftDown(values, root, values.length, comparator);
        }
        for (int end = values.length - 1; end > 0; end--) {
            swap(values, 0, end);
            siftDown(values, 0, end, comparator);
        }
    }

    private static <T> void mergeSortRange(
            T[] values, T[] buffer, int start, int end, Comparator<? super T> comparator) {
        if (end - start < 2) {
            return;
        }
        int middle = start + (end - start) / 2;
        mergeSortRange(values, buffer, start, middle, comparator);
        mergeSortRange(values, buffer, middle, end, comparator);
        if (comparator.compare(values[middle - 1], values[middle]) <= 0) {
            return;
        }

        System.arraycopy(values, start, buffer, start, end - start);
        int left = start;
        int right = middle;
        for (int destination = start; destination < end; destination++) {
            if (left < middle && (right == end || comparator.compare(buffer[left], buffer[right]) <= 0)) {
                values[destination] = buffer[left++];
            } else {
                values[destination] = buffer[right++];
            }
        }
    }

    private static <T> void quickSortRange(T[] values, int start, int end, Comparator<? super T> comparator) {
        while (end - start > 1) {
            int middle = start + (end - start) / 2;
            T pivot = median(values[start], values[middle], values[end - 1], comparator);
            int lower = start;
            int next = start;
            int upper = end;
            // The partitions are smaller, equal, unclassified and greater from left to right.
            while (next < upper) {
                int relation = comparator.compare(values[next], pivot);
                if (relation < 0) {
                    swap(values, lower++, next++);
                } else if (relation > 0) {
                    swap(values, next, --upper);
                } else {
                    next++;
                }
            }

            // Recurse into the smaller side and continue with the larger side in this frame.
            if (lower - start < end - upper) {
                quickSortRange(values, start, lower, comparator);
                start = upper;
            } else {
                quickSortRange(values, upper, end, comparator);
                end = lower;
            }
        }
    }

    private static <T> T median(T first, T middle, T last, Comparator<? super T> comparator) {
        if (comparator.compare(first, middle) > 0) {
            T previousFirst = first;
            first = middle;
            middle = previousFirst;
        }
        if (comparator.compare(middle, last) <= 0) {
            return middle;
        }
        return comparator.compare(first, last) < 0 ? last : first;
    }

    private static <T> void siftDown(T[] values, int root, int size, Comparator<? super T> comparator) {
        T value = values[root];
        while (root < size / 2) {
            int child = root * 2 + 1;
            int right = child + 1;
            if (right < size && comparator.compare(values[child], values[right]) < 0) {
                child = right;
            }
            if (comparator.compare(value, values[child]) >= 0) {
                break;
            }
            values[root] = values[child];
            root = child;
        }
        values[root] = value;
    }

    private static <T> void swap(T[] values, int first, int second) {
        T value = values[first];
        values[first] = values[second];
        values[second] = value;
    }
}
