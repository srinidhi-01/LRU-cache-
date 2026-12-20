package com.example.lru;

import java.util.HashMap;
import java.util.Map;

/**
 * A fixed-capacity, thread-safe LRU (Least Recently Used) cache.
 *
 * <p>Implemented with a {@link HashMap} (key -> node) and a custom doubly linked
 * list that keeps entries ordered from most recently used (head side) to least
 * recently used (tail side). Both {@link #get} and {@link #put} run in O(1)
 * average time.
 *
 * <h2>Null policy</h2>
 * <ul>
 *   <li>{@code null} keys are rejected: {@link NullPointerException}.</li>
 *   <li>{@code null} values are rejected: {@link NullPointerException}. This keeps
 *       {@code get(key) == null} unambiguous: it always means "not present".</li>
 * </ul>
 *
 * <h2>Capacity policy</h2>
 * Capacity must be {@code >= 1}, otherwise {@link IllegalArgumentException}.
 *
 * <h2>Thread safety</h2>
 * Every public method is {@code synchronized} on the cache instance. Note that
 * {@code get} mutates recency order, so it also needs exclusive access.
 *
 * @param <K> key type (should have a consistent equals/hashCode)
 * @param <V> value type
 */
public class LRUCache<K, V> {

    /** Doubly linked list node. */
    private static final class Node<K, V> {
        final K key;
        V value;
        Node<K, V> prev;
        Node<K, V> next;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<K, Node<K, V>> map;

    // Sentinel nodes: head.next is the MRU entry, tail.prev is the LRU entry.
    private final Node<K, V> head;
    private final Node<K, V> tail;

    /**
     * Creates a cache with the given capacity.
     *
     * @param capacity maximum number of entries; must be at least 1
     * @throws IllegalArgumentException if {@code capacity <= 0}
     */
    public LRUCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive, got: " + capacity);
        }
        this.capacity = capacity;
        this.map = new HashMap<>(Math.max(16, (int) (capacity / 0.75f) + 1));
        this.head = new Node<>(null, null);
        this.tail = new Node<>(null, null);
        head.next = tail;
        tail.prev = head;
    }

    /**
     * Returns the value for the key and marks it as most recently used.
     *
     * @param key the key; must not be null
     * @return the value, or {@code null} if the key is absent
     * @throws NullPointerException if key is null
     */
    public synchronized V get(K key) {
        requireNonNull(key, "key");
        Node<K, V> node = map.get(key);
        if (node == null) {
            return null;
        }
        unlink(node);
        addFirst(node);
        return node.value;
    }

    /**
     * Inserts or updates an entry and marks it as most recently used. If the
     * cache exceeds capacity, the least recently used entry is evicted.
     *
     * @param key   the key; must not be null
     * @param value the value; must not be null
     * @throws NullPointerException if key or value is null
     */
    public synchronized void put(K key, V value) {
        requireNonNull(key, "key");
        requireNonNull(value, "value");

        Node<K, V> existing = map.get(key);
        if (existing != null) {
            existing.value = value;
            unlink(existing);
            addFirst(existing);
            return;
        }

        if (map.size() == capacity) {
            Node<K, V> lru = tail.prev;
            unlink(lru);
            map.remove(lru.key);
        }

        Node<K, V> node = new Node<>(key, value);
        map.put(key, node);
        addFirst(node);
    }

    /** Returns the current number of entries. */
    public synchronized int size() {
        return map.size();
    }

    /** Returns the maximum number of entries. */
    public int capacity() {
        return capacity;
    }

    /** Returns true if the key is present. Does NOT change recency. */
    public synchronized boolean containsKey(K key) {
        requireNonNull(key, "key");
        return map.containsKey(key);
    }

    /** Removes all entries. */
    public synchronized void clear() {
        map.clear();
        head.next = tail;
        tail.prev = head;
    }

    @Override
    public synchronized String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (Node<K, V> n = head.next; n != tail; n = n.next) {
            if (sb.length() > 1) {
                sb.append(", ");
            }
            sb.append(n.key).append('=').append(n.value);
        }
        return sb.append("] (MRU -> LRU)").toString();
    }

    // ---- linked list helpers (callers hold the lock) ----

    private void unlink(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
        node.prev = null;
        node.next = null;
    }

    private void addFirst(Node<K, V> node) {
        node.next = head.next;
        node.prev = head;
        head.next.prev = node;
        head.next = node;
    }

    private static void requireNonNull(Object o, String name) {
        if (o == null) {
            throw new NullPointerException(name + " must not be null");
        }
    }
}
