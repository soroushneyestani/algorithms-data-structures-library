package dev.algorithms.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.TreeSet;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class BinarySearchTreeTest {
    @Test
    void handlesEmptyTreeAndRejectsNullInputs() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>(Comparator.naturalOrder());

        assertFalse(tree.contains(0));
        assertFalse(tree.remove(0));
        assertEquals(0, tree.size());
        assertEquals(List.of(), tree.inOrder());
        assertThrows(NullPointerException.class, () -> new BinarySearchTree<>(null));
        assertThrows(NullPointerException.class, () -> tree.add(null));
        assertThrows(NullPointerException.class, () -> tree.contains(null));
        assertThrows(NullPointerException.class, () -> tree.remove(null));
        assertEquals(0, tree.size());
    }

    @Test
    void preservesFirstComparatorEquivalentKeyAndSnapshot() {
        BinarySearchTree<String> tree = new BinarySearchTree<>(String.CASE_INSENSITIVE_ORDER);
        assertTrue(tree.add("Report"));
        assertFalse(tree.add("REPORT"));
        assertTrue(tree.contains("report"));
        assertEquals(1, tree.size());

        List<String> snapshot = tree.inOrder();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.set(0, "other"));
        assertTrue(tree.remove("REPORT"));
        assertTrue(tree.add("summary"));

        assertEquals(List.of("Report"), snapshot);
        assertEquals(List.of("summary"), tree.inOrder());
    }

    @Test
    void deletesLeavesAndSingleChildrenAndSplicesTwoChildRoot() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>(Comparator.naturalOrder());
        for (int key : new int[]{50, 30, 80, 20, 40, 60, 90, 65, 85, 95}) {
            assertTrue(tree.add(key));
        }
        assertTrue(tree.remove(20));
        assertEquals(List.of(30, 40, 50, 60, 65, 80, 85, 90, 95), tree.inOrder());
        assertTrue(tree.remove(30));
        assertEquals(List.of(40, 50, 60, 65, 80, 85, 90, 95), tree.inOrder());
        assertTrue(tree.remove(50));
        assertEquals(List.of(40, 60, 65, 80, 85, 90, 95), tree.inOrder());
        assertFalse(tree.remove(50));
        assertFalse(tree.contains(50));
        assertEquals(7, tree.size());
    }

    @Test
    void deletesRootWhenRightChildIsItsSuccessorAndWhenRootHasOneChild() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>(Comparator.naturalOrder());
        for (int key : new int[]{8, 3, 9, 10}) {
            tree.add(key);
        }
        assertTrue(tree.remove(8));
        assertEquals(List.of(3, 9, 10), tree.inOrder());
        assertTrue(tree.remove(10));
        assertTrue(tree.remove(9));
        assertEquals(List.of(3), tree.inOrder());
        assertTrue(tree.remove(3));
        assertFalse(tree.remove(3));
        assertEquals(0, tree.size());
    }

    @Test
    void handlesADeepUnbalancedTreeIteratively() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>(Comparator.naturalOrder());
        int height = 4_000;
        for (int key = height; key >= 1; key--) {
            tree.add(key);
        }

        assertTrue(tree.contains(1));
        assertTrue(tree.remove(1));
        assertTrue(tree.remove(height));
        assertEquals(height - 2, tree.size());
        assertEquals(IntStream.range(2, height).boxed().toList(), tree.inOrder());
    }

    @Test
    void seededMutationsPreserveStrictInOrderTraversalAndContents() {
        Comparator<Integer> ordering = Comparator.reverseOrder();
        for (long seed : new long[]{0x2FC5910FL, 0x34AF920DL}) {
            SplittableRandom random = new SplittableRandom(seed);
            BinarySearchTree<Integer> tree = new BinarySearchTree<>(ordering);
            TreeSet<Integer> model = new TreeSet<>(ordering);

            for (int step = 0; step < 1_600; step++) {
                int key = random.nextInt(-128, 129);
                String context = "seed=" + seed + ", step=" + step + ", key=" + key;
                switch (random.nextInt(4)) {
                    case 0, 1 -> assertEquals(model.add(key), tree.add(key), context);
                    case 2 -> assertEquals(model.remove(key), tree.remove(key), context);
                    default -> assertEquals(model.contains(key), tree.contains(key), context);
                }
                assertEquals(model.size(), tree.size(), context);
                // A strict in-order sequence of the right cardinality verifies the ordering
                // partition at each node without reimplementing tree mutation.
                assertEquals(List.copyOf(model), tree.inOrder(), context);
            }
        }
    }
}
