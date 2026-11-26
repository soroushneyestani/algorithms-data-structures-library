package dev.algorithms.collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

class ChainedHashMapTest {
    @Test
    void handlesEmptyMapAndRejectsNullInputs() {
        ChainedHashMap<Integer, String> table = new ChainedHashMap<>();

        assertEquals(0, table.size());
        assertNull(table.get(1));
        assertNull(table.remove(1));
        assertThrows(NullPointerException.class, () -> table.put(null, "x"));
        assertThrows(NullPointerException.class, () -> table.put(1, null));
        assertThrows(NullPointerException.class, () -> table.get(null));
        assertThrows(NullPointerException.class, () -> table.remove(null));
        assertEquals(0, table.size());
    }

    @Test
    void replacesEqualKeysAndUnlinksHeadMiddleAndTailCollisions() {
        ChainedHashMap<TestKey, String> table = new ChainedHashMap<>();
        for (int key = 1; key <= 5; key++) {
            assertNull(table.put(new TestKey(key, true), "value " + key));
        }
        assertEquals("value 3", table.put(new TestKey(3, true), "new third"));
        assertEquals(5, table.size());
        assertEquals("new third", table.remove(new TestKey(3, true)));
        assertEquals("value 5", table.remove(new TestKey(5, true)));
        assertEquals("value 1", table.remove(new TestKey(1, true)));
        assertNull(table.remove(new TestKey(3, true)));
        assertEquals("value 2", table.get(new TestKey(2, true)));
        assertEquals("value 4", table.get(new TestKey(4, true)));
        assertEquals(2, table.size());

        assertNull(table.put(new TestKey(3, true), "reinserted"));
        assertEquals("reinserted", table.get(new TestKey(3, true)));
        assertEquals(3, table.size());
    }

    @Test
    void growsAtTheLoadBoundaryAndRetainsCapacityAfterRemoval() throws ReflectiveOperationException {
        ChainedHashMap<Integer, String> table = new ChainedHashMap<>();
        for (int key = 0; key < 6; key++) {
            assertNull(table.put(key, "value " + key));
        }
        assertEquals(8, capacity(table));
        assertEquals("value 2", table.put(2, "replacement"));
        assertEquals(8, capacity(table));
        assertEquals(6, table.size());
        assertNull(table.put(6, "value 6"));
        assertEquals(16, capacity(table));
        assertEquals("replacement", table.get(2));
        for (int key = 0; key < 7; key++) {
            table.remove(key);
        }
        assertEquals(0, table.size());
        assertEquals(16, capacity(table));
    }

    @Test
    void preservesAllCollidingAssociationsThroughRepeatedGrowth() throws ReflectiveOperationException {
        ChainedHashMap<TestKey, Integer> table = new ChainedHashMap<>();
        int expectedCapacity = 8;
        for (int key = 0; key < 400; key++) {
            assertNull(table.put(new TestKey(key, true), -key));
            if (key == expectedCapacity * 3 / 4) {
                expectedCapacity *= 2;
                assertEquals(expectedCapacity, capacity(table));
                for (int inserted = 0; inserted <= key; inserted++) {
                    assertEquals(-inserted, table.get(new TestKey(inserted, true)));
                }
            }
        }
        assertEquals(1_024, capacity(table));
        assertEquals(400, table.size());
        for (int key = 0; key < 400; key += 2) {
            assertEquals(-key, table.remove(new TestKey(key, true)));
        }
        for (int key = 0; key < 400; key++) {
            TestKey lookup = new TestKey(key, true);
            if (key % 2 == 0) {
                assertNull(table.get(lookup));
                assertNull(table.put(lookup, key));
            } else {
                assertEquals(-key, table.get(lookup));
            }
        }
        assertEquals(400, table.size());
    }

    @Test
    void seededMixedHashMutationsMatchTheStandardMap() {
        for (long seed : new long[]{0x1A082D6BL, 0x44B50663L}) {
            SplittableRandom random = new SplittableRandom(seed);
            ChainedHashMap<TestKey, Integer> table = new ChainedHashMap<>();
            Map<TestKey, Integer> model = new HashMap<>();
            for (int step = 0; step < 2_000; step++) {
                int id = random.nextInt(-120, 121);
                TestKey key = new TestKey(id, id % 3 == 0);
                int value = random.nextInt();
                String context = "seed=" + seed + ", step=" + step + ", key=" + key;
                switch (random.nextInt(4)) {
                    case 0, 1 -> assertEquals(model.put(key, value), table.put(key, value), context);
                    case 2 -> assertEquals(model.remove(key), table.remove(key), context);
                    default -> assertEquals(model.get(key), table.get(key), context);
                }
                assertEquals(model.size(), table.size(), context);
                if (step % 32 == 0 || step == 1_999) {
                    for (int candidate = -120; candidate <= 120; candidate++) {
                        TestKey lookup = new TestKey(candidate, candidate % 3 == 0);
                        assertEquals(model.get(lookup), table.get(lookup), context);
                    }
                }
            }
        }
    }

    private static int capacity(ChainedHashMap<?, ?> table) throws ReflectiveOperationException {
        Field buckets = ChainedHashMap.class.getDeclaredField("buckets");
        buckets.setAccessible(true);
        return ((Object[]) buckets.get(table)).length;
    }

    private record TestKey(int id, boolean collision) {
        @Override
        public int hashCode() {
            return collision ? -1 : Integer.rotateLeft(id, 16);
        }
    }
}
