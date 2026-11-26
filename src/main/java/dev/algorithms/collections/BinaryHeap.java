package dev.algorithms.collections;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Objects;

/**
 * An array-backed binary heap whose root is a comparator minimum.
 *
 * <p>Elements are non-null and retained by reference. Equal-priority elements
 * may be removed in any order. The caller must keep the ordering consistent
 * while elements are stored and synchronize shared mutable access.
 *
 * @param <T> the element type
 */
public final class BinaryHeap<T> {
    private final Comparator<? super T> comparator;
    private final ArrayList<T> elements = new ArrayList<>();

    /**
     * Creates an empty heap.
     *
     * @param comparator the non-null total ordering of priorities
     */
    public BinaryHeap(Comparator<? super T> comparator) {
        this.comparator = Objects.requireNonNull(comparator, "comparator");
    }

    /**
     * Pushes a non-null element and restores the heap ordering.
     * A comparison exception leaves the heap entries unchanged.
     *
     * @param value the element to push
     */
    public void push(T value) {
        Objects.requireNonNull(value, "value");
        int insertedAt = elements.size();
        int destination = insertedAt;
        // Determine the destination before moving references, so comparison
        // failures leave the heap untouched.
        while (destination > 0) {
            int parent = parentIndex(destination);
            if (comparator.compare(value, elements.get(parent)) >= 0) {
                break;
            }
            destination = parent;
        }

        elements.add(value);
        for (int index = insertedAt; index > destination; index = parentIndex(index)) {
            elements.set(index, elements.get(parentIndex(index)));
        }
        elements.set(destination, value);
    }

    /**
     * Reads the current minimum without removing it.
     *
     * @return a minimum element, or {@code null} when the heap is empty
     */
    public T peek() {
        return elements.isEmpty() ? null : elements.getFirst();
    }

    /**
     * Removes a comparator-minimum element, if one exists.
     * A comparison exception leaves the heap entries unchanged.
     *
     * @return the removed element, or {@code null} when the heap is empty
     */
    public T pop() {
        if (elements.size() <= 1) {
            return elements.isEmpty() ? null : elements.removeLast();
        }
        int lastIndex = elements.size() - 1;
        T replacement = elements.getLast();
        int destination = 0;
        // The last element is being moved and is excluded from child selection.
        while (destination < lastIndex / 2) {
            int child = 2 * destination + 1;
            int right = child + 1;
            if (right < lastIndex && comparator.compare(elements.get(right), elements.get(child)) < 0) {
                child = right;
            }
            if (comparator.compare(replacement, elements.get(child)) <= 0) {
                break;
            }
            destination = child;
        }

        T minimum = elements.getFirst();
        elements.removeLast();
        // Slide children toward the root along the chosen path.
        for (int index = destination; index > 0; index = parentIndex(index)) {
            replacement = elements.set(index, replacement);
        }
        elements.set(0, replacement);
        return minimum;
    }

    /**
     * Returns the current number of elements.
     *
     * @return the heap size
     */
    public int size() {
        return elements.size();
    }

    private static int parentIndex(int index) {
        return (index - 1) / 2;
    }
}
