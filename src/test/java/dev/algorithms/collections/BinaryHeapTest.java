package dev.algorithms.collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

class BinaryHeapTest {
    @Test
    void handlesEmptyAndSingleElementAndRejectsNullInputs() {
        BinaryHeap<Integer> heap = new BinaryHeap<>(Comparator.naturalOrder());

        assertNull(heap.peek());
        assertNull(heap.pop());
        assertEquals(0, heap.size());
        assertThrows(NullPointerException.class, () -> new BinaryHeap<>(null));
        assertThrows(NullPointerException.class, () -> heap.push(null));
        assertEquals(0, heap.size());
        heap.push(-3);
        assertEquals(1, heap.size());
        assertEquals(-3, heap.peek());
        assertEquals(-3, heap.pop());
        assertNull(heap.pop());
        assertEquals(0, heap.size());
    }

    @Test
    void preservesDistinctElementsWithTheSamePriority() {
        BinaryHeap<Job> heap = new BinaryHeap<>(Comparator.comparingInt(Job::priority));
        Job first = new Job(3, "first");
        Job second = new Job(3, "second");
        Job urgent = new Job(-1, "urgent");
        heap.push(first);
        heap.push(urgent);
        heap.push(second);

        assertEquals(urgent, heap.pop());
        assertEquals(Set.of(first, second), Set.of(heap.pop(), heap.pop()));
        assertNull(heap.pop());
    }

    @Test
    void restoresTheInvariantAfterAscendingAndDescendingInput() throws ReflectiveOperationException {
        List<Integer> ascending = List.of(-11, -7, -7, 0, 2, 8, 10);
        List<Comparator<Integer>> orderings = List.of(Comparator.naturalOrder(), Comparator.reverseOrder());
        for (Comparator<Integer> comparator : orderings) {
            for (List<Integer> input : List.of(ascending, ascending.reversed())) {
                BinaryHeap<Integer> heap = new BinaryHeap<>(comparator);
                for (int value : input) {
                    heap.push(value);
                    assertLocalOrdering(heap, comparator, input.toString());
                }
                List<Integer> expected = new ArrayList<>(input);
                expected.sort(comparator);
                for (int value : expected) {
                    assertEquals(value, heap.pop());
                    assertLocalOrdering(heap, comparator, input.toString());
                }
                assertNull(heap.peek());
            }
        }
    }

    @Test
    void checksTheHeapPropertyAfterEachSeededMutation() throws ReflectiveOperationException {
        Comparator<Integer> comparator = Comparator.reverseOrder();
        for (long seed : new long[]{0x602983D1L, 0x120AF6E5L}) {
            SplittableRandom random = new SplittableRandom(seed);
            BinaryHeap<Integer> heap = new BinaryHeap<>(comparator);
            PriorityQueue<Integer> model = new PriorityQueue<>(comparator);
            for (int step = 0; step < 2_000; step++) {
                String context = "seed=" + seed + ", step=" + step;
                if (random.nextInt(5) < 3) {
                    int value = random.nextInt(-50, 51);
                    heap.push(value);
                    model.offer(value);
                } else {
                    assertEquals(model.poll(), heap.pop(), context);
                }
                assertEquals(model.peek(), heap.peek(), context);
                assertEquals(model.size(), heap.size(), context);
                assertLocalOrdering(heap, comparator, context);
            }
        }
    }

    @Test
    void comparisonFailureLeavesTheHeapIntact() throws ReflectiveOperationException {
        AtomicBoolean reject = new AtomicBoolean();
        BinaryHeap<Integer> heap = new BinaryHeap<>((left, right) -> {
            if (reject.get()) {
                throw new IllegalArgumentException("rejected comparison");
            }
            return Integer.compare(left, right);
        });
        for (int value : new int[]{4, 1, 7, 3, 5}) {
            heap.push(value);
        }
        List<?> snapshot = List.copyOf(elements(heap));
        reject.set(true);
        assertThrows(IllegalArgumentException.class, () -> heap.push(0));
        assertThrows(IllegalArgumentException.class, heap::pop);
        assertEquals(snapshot, elements(heap));
        reject.set(false);
        assertEquals(1, heap.pop());
        assertEquals(3, heap.peek());
    }

    private static void assertLocalOrdering(BinaryHeap<Integer> heap, Comparator<Integer> comparator,
                                            String context) throws ReflectiveOperationException {
        List<?> values = elements(heap);
        for (int child = 1; child < values.size(); child++) {
            int parent = (child - 1) / 2;
            int comparison = comparator.compare(Integer.class.cast(values.get(parent)),
                                                Integer.class.cast(values.get(child)));
            assertTrue(comparison <= 0, context);
        }
    }

    private static List<?> elements(BinaryHeap<?> heap) throws ReflectiveOperationException {
        Field field = BinaryHeap.class.getDeclaredField("elements");
        field.setAccessible(true);
        return (List<?>) field.get(heap);
    }

    private record Job(int priority, String name) {
    }
}
