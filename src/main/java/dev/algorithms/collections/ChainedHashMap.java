package dev.algorithms.collections;

import java.util.Objects;

/**
 * A map with separate collision chains and power-of-two bucket counts.
 *
 * <p>Non-null keys and values are retained by reference. Keys must preserve their
 * equality and hash behavior while stored. Capacity grows before an insertion
 * would exceed a 75 percent load, up to the maximum bucket count. Removal retains
 * capacity. The caller must synchronize shared mutable access.
 *
 * @param <K> the key type
 * @param <V> the value type
 */
public final class ChainedHashMap<K, V> {
    private static final int INITIAL_CAPACITY = 8;
    private static final int MAX_CAPACITY = 1 << 30;

    private Entry<K, V>[] buckets = allocateBuckets(INITIAL_CAPACITY);
    private int size;

    /** Creates an empty table with eight buckets. */
    public ChainedHashMap() {
    }

    /**
     * Inserts or replaces a value.
     *
     * @param key a non-null key
     * @param value a non-null value
     * @return the previous value, or {@code null} when the key was absent
     */
    public V put(K key, V value) {
        Objects.requireNonNull(value, "value");
        int hash = hash(key);
        Entry<K, V> current = find(key, hash);
        if (current != null) {
            V previous = current.value;
            current.value = value;
            return previous;
        }

        int capacity = buckets.length;
        if (size >= capacity - capacity / 4 && capacity < MAX_CAPACITY) {
            grow(capacity * 2);
        }
        int index = bucketIndex(hash, buckets.length);
        buckets[index] = new Entry<>(key, value, hash, buckets[index]);
        size++;
        return null;
    }

    /**
     * Looks up a non-null key.
     *
     * @param key the key to find
     * @return the stored value, or {@code null} when the key is absent
     */
    public V get(K key) {
        Entry<K, V> entry = find(key, hash(key));
        return entry == null ? null : entry.value;
    }

    /**
     * Removes a non-null key.
     *
     * @param key the key to remove
     * @return the removed value, or {@code null} when the key was absent
     */
    public V remove(K key) {
        int hash = hash(key);
        int index = bucketIndex(hash, buckets.length);
        Entry<K, V> previous = null;
        for (Entry<K, V> entry = buckets[index]; entry != null; entry = entry.next) {
            if (entry.hash == hash && key.equals(entry.key)) {
                if (previous == null) {
                    buckets[index] = entry.next;
                } else {
                    previous.next = entry.next;
                }
                size--;
                return entry.value;
            }
            previous = entry;
        }
        return null;
    }

    /**
     * Returns the current number of associations.
     *
     * @return the map size
     */
    public int size() {
        return size;
    }

    private Entry<K, V> find(K key, int hash) {
        for (Entry<K, V> entry = buckets[bucketIndex(hash, buckets.length)]; entry != null; entry = entry.next) {
            if (entry.hash == hash && key.equals(entry.key)) {
                return entry;
            }
        }
        return null;
    }

    private void grow(int capacity) {
        Entry<K, V>[] expanded = allocateBuckets(capacity);
        for (Entry<K, V> chain : buckets) {
            while (chain != null) {
                Entry<K, V> next = chain.next;
                int index = bucketIndex(chain.hash, capacity);
                chain.next = expanded[index];
                expanded[index] = chain;
                chain = next;
            }
        }
        buckets = expanded;
    }

    private static int hash(Object key) {
        int raw = Objects.requireNonNull(key, "key").hashCode();
        return raw ^ (raw >>> 16);
    }

    private static int bucketIndex(int hash, int capacity) {
        return hash & (capacity - 1);
    }

    @SuppressWarnings("unchecked")
    private static <K, V> Entry<K, V>[] allocateBuckets(int capacity) {
        // Every entry in this private array is created by its owning map.
        return (Entry<K, V>[]) new Entry<?, ?>[capacity];
    }

    private static final class Entry<K, V> {
        private final K key;
        private final int hash;
        private V value;
        private Entry<K, V> next;

        private Entry(K key, V value, int hash, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.hash = hash;
            this.next = next;
        }
    }
}
