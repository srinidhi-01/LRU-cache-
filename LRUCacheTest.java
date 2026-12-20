package com.example.lru;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class LRUCacheTest {

    @Test
    void putAndGetReturnsValue() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        assertEquals(1, cache.get("a"));
    }

    @Test
    void getMissingKeyReturnsNull() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        assertNull(cache.get("missing"));
    }

    @Test
    void updateExistingKeyReplacesValueWithoutGrowing() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("a", 100);
        assertEquals(100, cache.get("a"));
        assertEquals(1, cache.size());
    }

    @Test
    void evictsLeastRecentlyUsedWhenCapacityExceeded() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3); // evicts a
        assertNull(cache.get("a"));
        assertEquals(2, cache.get("b"));
        assertEquals(3, cache.get("c"));
        assertEquals(2, cache.size());
    }

    @Test
    void getRefreshesRecency() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");     // a is now MRU, b is LRU
        cache.put("c", 3);  // evicts b
        assertEquals(1, cache.get("a"));
        assertNull(cache.get("b"));
        assertEquals(3, cache.get("c"));
    }

    @Test
    void updateRefreshesRecency() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("a", 10); // a is MRU
        cache.put("c", 3);  // evicts b
        assertEquals(10, cache.get("a"));
        assertNull(cache.get("b"));
    }

    @Test
    void capacityOneKeepsOnlyLatest() {
        LRUCache<Integer, String> cache = new LRUCache<>(1);
        cache.put(1, "one");
        cache.put(2, "two");
        assertNull(cache.get(1));
        assertEquals("two", cache.get(2));
    }

    @Test
    void containsKeyDoesNotChangeRecency() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        assertTrue(cache.containsKey("a"));
        cache.put("c", 3); // a still LRU -> evicted
        assertFalse(cache.containsKey("a"));
    }

    @Test
    void clearRemovesEverything() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.clear();
        assertEquals(0, cache.size());
        assertNull(cache.get("a"));
        cache.put("b", 2);
        assertEquals(2, cache.get("b"));
    }

    @Test
    void invalidCapacityThrows() {
        assertThrows(IllegalArgumentException.class, () -> new LRUCache<String, String>(0));
        assertThrows(IllegalArgumentException.class, () -> new LRUCache<String, String>(-5));
    }

    @Test
    void nullKeyAndValueRejected() {
        LRUCache<String, String> cache = new LRUCache<>(2);
        assertThrows(NullPointerException.class, () -> cache.put(null, "v"));
        assertThrows(NullPointerException.class, () -> cache.put("k", null));
        assertThrows(NullPointerException.class, () -> cache.get(null));
    }

    @Test
    void concurrentAccessKeepsCacheConsistent() throws Exception {
        final int capacity = 50;
        final int threads = 8;
        final int opsPerThread = 20_000;
        LRUCache<Integer, Integer> cache = new LRUCache<>(capacity);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                start.await();
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                for (int i = 0; i < opsPerThread; i++) {
                    int key = rnd.nextInt(200);
                    if (rnd.nextBoolean()) {
                        cache.put(key, key * 2);
                    } else {
                        Integer v = cache.get(key);
                        if (v != null) {
                            assertEquals(key * 2, v); // values never corrupted
                        }
                    }
                    assertTrue(cache.size() <= capacity);
                }
                return null;
            }));
        }

        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS); // propagates any assertion/exception
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));

        assertTrue(cache.size() <= capacity);
        assertTrue(cache.size() > 0);
    }
}
