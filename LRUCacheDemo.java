package com.example.lru;

/** Small demo showing insertion, retrieval, updating, and eviction. */
public class LRUCacheDemo {

    public static void main(String[] args) {
        LRUCache<String, Integer> cache = new LRUCache<>(3);

        System.out.println("=== Insertion ===");
        cache.put("A", 1);
        cache.put("B", 2);
        cache.put("C", 3);
        System.out.println("After put A, B, C: " + cache);

        System.out.println("\n=== Retrieval ===");
        System.out.println("get(A) = " + cache.get("A") + "  (A becomes most recently used)");
        System.out.println("Cache: " + cache);
        System.out.println("get(Z) = " + cache.get("Z") + "  (missing key returns null)");

        System.out.println("\n=== Update ===");
        cache.put("B", 20);
        System.out.println("put(B, 20): " + cache);

        System.out.println("\n=== Eviction ===");
        cache.put("D", 4);
        System.out.println("put(D, 4) exceeds capacity 3, evicting LRU entry (C)");
        System.out.println("Cache: " + cache);
        System.out.println("get(C) = " + cache.get("C"));
        System.out.println("size = " + cache.size() + ", capacity = " + cache.capacity());

        System.out.println("\n=== Invalid usage ===");
        try {
            new LRUCache<String, String>(0);
        } catch (IllegalArgumentException e) {
            System.out.println("Capacity 0 -> IllegalArgumentException: " + e.getMessage());
        }
        try {
            cache.put(null, 1);
        } catch (NullPointerException e) {
            System.out.println("Null key -> NullPointerException: " + e.getMessage());
        }
    }
}
