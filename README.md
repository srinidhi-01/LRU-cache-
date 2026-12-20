# Thread-Safe LRU Cache (Java 17, Maven)

A generic, fixed-capacity, thread-safe LRU (Least Recently Used) cache built from a
`HashMap` and a custom doubly linked list. It does **not** use `LinkedHashMap` or
`removeEldestEntry`.

## Project structure

```
java-lru-cache/
├── pom.xml
├── README.md
└── src/
    ├── main/java/com/example/lru/
    │   ├── LRUCache.java        # the cache
    │   └── LRUCacheDemo.java    # runnable demo
    └── test/java/com/example/lru/
        └── LRUCacheTest.java    # JUnit 5 tests
```

## Requirements

- JDK 17 or later
- Apache Maven 3.6+

## Commands

```bash
# Run the unit tests
mvn test

# Compile and package
mvn clean package

# Run the demo (after compiling)
mvn compile exec:java

# Or run the demo directly from compiled classes
mvn compile
java -cp target/classes com.example.lru.LRUCacheDemo
```

## API

| Method | Description |
|---|---|
| `new LRUCache<>(capacity)` | Creates a cache; capacity must be >= 1 |
| `V get(K key)` | Returns the value and marks it most recently used; `null` if absent |
| `void put(K key, V value)` | Inserts or updates; evicts the LRU entry if over capacity |
| `int size()` / `int capacity()` | Current entry count / maximum |
| `boolean containsKey(K key)` | Presence check; does not change recency |
| `void clear()` | Removes all entries |

## Behavior and validation

- **Invalid capacity:** `capacity <= 0` throws `IllegalArgumentException`.
- **Null keys:** rejected with `NullPointerException` in `get`, `put`, and `containsKey`.
- **Null values:** rejected with `NullPointerException` in `put`.
- **Why reject null values?** `get` returns `null` for a missing key. Disallowing null
  values keeps that result unambiguous: `null` always means "not in the cache".
- **Updating an existing key** replaces its value and marks it most recently used.

## How it works: HashMap + doubly linked list

Each structure covers the other's weakness:

- A **HashMap** maps `key -> Node` and gives O(1) lookup.
- A **doubly linked list** orders nodes by recency: the node right after the head
  sentinel is the most recently used (MRU), and the node right before the tail
  sentinel is the least recently used (LRU).

```
head <-> [MRU] <-> ... <-> [LRU] <-> tail
          ^                  ^
     most recent         evict this one
```

Operations:

- **get(key):** look up the node in the map, unlink it from its position, and
  re-insert it right after `head`. Return its value.
- **put(key, value), key exists:** update the node's value and move it to the front.
- **put(key, value), key is new:** if the cache is full, take `tail.prev` (the LRU
  node), unlink it, and remove its key from the map. Then create the new node, add
  it to the map, and insert it at the front.

Every node stores its own `key`. That is what allows O(1) eviction: when the LRU
node is removed from the list, we know which map entry to delete. Because the list is
doubly linked, a node can be unlinked in O(1) without scanning. Sentinel head and
tail nodes remove all null/edge-case checks from linking and unlinking.

## Time complexity

| Operation | Average time | Notes |
|---|---|---|
| `get` | O(1) | one hash lookup plus constant pointer updates |
| `put` | O(1) | hash lookup/insert, optional eviction, pointer updates |
| `size`, `containsKey` | O(1) | |
| `clear` | O(1) relative to list work; the map clear is O(n) | |

HashMap operations are O(1) on average (O(n) worst case under heavy hash collisions,
though Java's HashMap treeifies long buckets). Space is O(capacity).

## Thread safety

All public methods that touch shared state (`get`, `put`, `size`, `containsKey`,
`clear`, `toString`) are `synchronized` on the cache instance, so only one thread
operates on the cache at a time.

- **`get` also needs the lock.** It reorders the linked list, so it is a write
  operation, not a read-only one. A read/write lock would not help here.
- **Atomicity:** each operation is atomic. The map and list are always updated
  together inside one critical section, so they never become inconsistent.
- **Visibility:** `synchronized` provides happens-before guarantees, so changes made
  by one thread are visible to the next thread that acquires the lock.
- **`capacity` is `final`,** so `capacity()` needs no lock.
- **Trade-off:** a single lock is simple and correct, but throughput is limited under
  very high contention. Sharding (several caches selected by key hash) is a common
  next step if that matters.
- **Compound operations are not atomic.** For example, `if (cache.get(k) == null)
  cache.put(k, v)` can interleave with other threads. Synchronize externally if you
  need check-then-act semantics.

## Tests

`LRUCacheTest` covers:

- put/get, missing key, and updating an existing key
- eviction of the least recently used entry
- `get` and update refreshing recency
- capacity of 1, `containsKey` not changing recency, `clear`
- invalid capacity and null key/value handling
- a concurrent test: 8 threads performing 20,000 mixed `put`/`get` operations each on
  a shared cache, verifying that values are never corrupted and size never exceeds
  capacity

## Uploading to GitHub

```bash
cd java-lru-cache
git init
git add .
git commit -m "Thread-safe LRU cache"
git branch -M main
git remote add origin https://github.com/<your-user>/java-lru-cache.git
git push -u origin main
```

Add a `.gitignore` containing `target/` so build output is not committed.
