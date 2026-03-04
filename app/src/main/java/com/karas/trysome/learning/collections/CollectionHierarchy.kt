package com.karas.trysome.learning.collections

/**
 * =====================================================
 * KOTLIN/JAVA COLLECTION HIERARCHY
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Understanding the collection hierarchy helps you choose the right data structure,
 * write more efficient code, and answer interview questions about collections confidently.
 *
 * WHAT YOU'LL LEARN:
 * - The full hierarchy from Iterable down to concrete implementations
 * - Mutable vs Immutable interfaces in Kotlin
 * - When to use List vs Set vs Map vs Queue
 *
 * ASCII HIERARCHY DIAGRAM:
 *
 *                        Iterable<T>
 *                            |
 *                      Collection<T>
 *                      /     |      \
 *                   List<T> Set<T>  (Queue<T> — Java only)
 *                    |       |            |
 *              MutableList MutableSet   Deque<T>
 *                    |       |
 *              ArrayList  HashSet
 *              LinkedList TreeSet
 *                         LinkedHashSet
 *
 *   Map<K,V>  (NOT part of Collection hierarchy!)
 *       |
 *   MutableMap<K,V>
 *       |
 *   HashMap / LinkedHashMap / TreeMap
 *
 * KEY INSIGHT: Map does NOT extend Collection or Iterable.
 * However, map.entries, map.keys, and map.values ARE collections.
 */

// =====================================================
// 1. IMMUTABLE vs MUTABLE COLLECTIONS IN KOTLIN
// =====================================================

/**
 * Kotlin distinguishes between read-only and mutable collection interfaces.
 *
 * Read-only (default):        Mutable:
 * - List<T>                   - MutableList<T>
 * - Set<T>                    - MutableSet<T>
 * - Map<K,V>                  - MutableMap<K,V>
 * - Collection<T>             - MutableCollection<T>
 * - Iterable<T>               - MutableIterable<T>
 *
 * IMPORTANT: "Read-only" does NOT mean "immutable"!
 * A read-only reference can point to a mutable collection underneath.
 */
fun demonstrateReadOnlyVsMutable() {
    // Read-only list — you CANNOT call add(), remove(), etc.
    val readOnlyList: List<String> = listOf("A", "B", "C")
    // readOnlyList.add("D")  // ← Compile error! No add() on List<T>

    // Mutable list — full modification access
    val mutableList: MutableList<String> = mutableListOf("A", "B", "C")
    mutableList.add("D")       // ✅ Works fine
    mutableList.removeAt(0)    // ✅ Works fine

    // GOTCHA: Read-only reference can point to a mutable list
    val underlyingMutable = mutableListOf("X", "Y")
    val readOnlyView: List<String> = underlyingMutable  // Implicit upcast
    // readOnlyView.add("Z")          // ← Compile error
    underlyingMutable.add("Z")         // ← This works, and readOnlyView now sees "Z" too!
    println("Read-only view sees changes: $readOnlyView") // [X, Y, Z]
}

// =====================================================
// 2. LIST — Ordered, allows duplicates
// =====================================================

/**
 * List<T> — Ordered collection with index-based access. Allows duplicate elements.
 *
 * Implementations:
 * - ArrayList — backed by array, fast random access O(1), slow insert in middle O(n)
 * - LinkedList — backed by nodes, fast insert/remove O(1), slow random access O(n)
 *
 * USE WHEN: You need ordered data with index access, duplicates are OK.
 */
fun demonstrateList() {
    // Default listOf() creates an ArrayList under the hood
    val fruits = listOf("Apple", "Banana", "Apple", "Cherry")
    println("Element at index 1: ${fruits[1]}")          // Banana
    println("Contains duplicates: ${fruits.count { it == "Apple" }}") // 2

    // MutableList for modifications
    val mutableFruits = mutableListOf("Apple", "Banana")
    mutableFruits.add("Cherry")
    mutableFruits.add(0, "Mango")  // Insert at index 0
    println("After modifications: $mutableFruits")

    // ArrayList explicitly
    val arrayList = ArrayList<Int>(100)  // Initial capacity hint
    arrayList.addAll(listOf(1, 2, 3))

    // LinkedList — use java.util.LinkedList for true linked list
    val linkedList = java.util.LinkedList<Int>()
    linkedList.addFirst(1)
    linkedList.addLast(2)
    linkedList.addFirst(0)
    println("LinkedList: $linkedList") // [0, 1, 2]
}

// =====================================================
// 3. SET — Unordered (mostly), NO duplicates
// =====================================================

/**
 * Set<T> — Collection that contains no duplicate elements.
 *
 * Implementations:
 * - HashSet — backed by HashMap, O(1) add/remove/contains, NO ordering guarantee
 * - LinkedHashSet — maintains insertion order, O(1) operations
 * - TreeSet — sorted order (natural or comparator), O(log n) operations
 *
 * USE WHEN: You need uniqueness. Choose implementation based on ordering needs.
 */
fun demonstrateSet() {
    // Default setOf() creates a LinkedHashSet (preserves insertion order)
    val colors = setOf("Red", "Green", "Blue", "Red")
    println("Set size (no dupes): ${colors.size}") // 3

    // HashSet — fastest, no order guarantee
    val hashSet = hashSetOf("Banana", "Apple", "Cherry")
    println("HashSet (no guaranteed order): $hashSet")

    // LinkedHashSet — preserves insertion order
    val linkedHashSet = linkedSetOf("Banana", "Apple", "Cherry")
    println("LinkedHashSet (insertion order): $linkedHashSet") // [Banana, Apple, Cherry]

    // TreeSet — sorted
    val treeSet = sortedSetOf("Banana", "Apple", "Cherry")
    println("TreeSet (sorted): $treeSet") // [Apple, Banana, Cherry]

    // Set operations
    val set1 = setOf(1, 2, 3, 4)
    val set2 = setOf(3, 4, 5, 6)
    println("Union: ${set1.union(set2)}")           // [1, 2, 3, 4, 5, 6]
    println("Intersect: ${set1.intersect(set2)}")   // [3, 4]
    println("Subtract: ${set1.subtract(set2)}")     // [1, 2]
}

// =====================================================
// 4. MAP — Key-Value pairs
// =====================================================

/**
 * Map<K, V> — Associates keys to values. Each key is unique.
 *
 * NOT part of Collection<T> hierarchy! But map.keys is a Set, map.values is a Collection.
 *
 * Implementations:
 * - HashMap — O(1) get/put, no ordering
 * - LinkedHashMap — O(1) operations, preserves insertion order
 * - TreeMap — O(log n) operations, sorted by key
 *
 * USE WHEN: You need fast lookup by key.
 */
fun demonstrateMap() {
    // Default mapOf() creates LinkedHashMap
    val capitals = mapOf(
        "Ukraine" to "Kyiv",
        "France" to "Paris",
        "Japan" to "Tokyo"
    )
    println("Capital of Ukraine: ${capitals["Ukraine"]}") // Kyiv
    println("Keys: ${capitals.keys}")     // Set<String>
    println("Values: ${capitals.values}") // Collection<String>

    // MutableMap
    val mutableMap = mutableMapOf("a" to 1, "b" to 2)
    mutableMap["c"] = 3                  // Add entry
    mutableMap.remove("a")               // Remove by key
    mutableMap.putIfAbsent("b", 99)      // Won't overwrite, "b" exists
    println("MutableMap: $mutableMap")    // {b=2, c=3}

    // getOrDefault, getOrPut
    val value = mutableMap.getOrDefault("z", 0)
    println("getOrDefault for missing key: $value") // 0

    val computed = mutableMap.getOrPut("d") { 42 }
    println("getOrPut created: $computed, map: $mutableMap") // 42, {b=2, c=3, d=42}

    // TreeMap — sorted keys
    val sortedMap = sortedMapOf("c" to 3, "a" to 1, "b" to 2)
    println("Sorted map: $sortedMap") // {a=1, b=2, c=3}
}

// =====================================================
// 5. QUEUE & DEQUE (Java interop)
// =====================================================

/**
 * Queue<T> — FIFO (First-In-First-Out) collection.
 * Deque<T> — Double-ended queue, can act as both queue and stack.
 *
 * Kotlin doesn't have its own Queue interface, but you can use Java's.
 *
 * USE WHEN: You need FIFO processing (task queues, BFS) or stack behavior.
 */
fun demonstrateQueue() {
    // ArrayDeque as a Queue (FIFO)
    val queue: java.util.Queue<String> = java.util.LinkedList()
    queue.offer("First")
    queue.offer("Second")
    queue.offer("Third")
    println("Queue peek: ${queue.peek()}")   // First (doesn't remove)
    println("Queue poll: ${queue.poll()}")   // First (removes)
    println("Queue after poll: $queue")      // [Second, Third]

    // ArrayDeque as a Stack (LIFO)
    val stack = ArrayDeque<String>()
    stack.addLast("Bottom")
    stack.addLast("Middle")
    stack.addLast("Top")
    println("Stack last: ${stack.last()}")        // Top
    println("Stack removeLast: ${stack.removeLast()}") // Top
    println("Stack: $stack")                       // [Bottom, Middle]
}

// =====================================================
// 6. CHOOSING THE RIGHT COLLECTION
// =====================================================

/**
 * DECISION GUIDE:
 *
 * Need ordered data + index access?          → List (ArrayList)
 * Need ordered data + frequent insert/remove? → LinkedList
 * Need unique elements?                       → Set
 *   - Don't care about order?                 → HashSet
 *   - Need insertion order?                   → LinkedHashSet
 *   - Need sorted order?                      → TreeSet
 * Need key-value lookup?                      → Map
 *   - Don't care about order?                 → HashMap
 *   - Need insertion order?                   → LinkedHashMap
 *   - Need sorted keys?                       → TreeMap
 * Need FIFO processing?                       → Queue (LinkedList or ArrayDeque)
 * Need stack (LIFO)?                          → ArrayDeque
 *
 * KOTLIN-SPECIFIC TIPS:
 * - Prefer read-only types (List, Set, Map) in function signatures
 * - Only expose MutableList/MutableSet/MutableMap when mutation is needed
 * - Use buildList { }, buildSet { }, buildMap { } for efficient construction
 */
fun demonstrateBuildFunctions() {
    // buildList — efficient way to construct a list
    val list = buildList {
        add("A")
        add("B")
        addAll(listOf("C", "D"))
        if (true) add("E")
    }
    println("Built list: $list") // [A, B, C, D, E]

    // buildMap
    val map = buildMap {
        put("key1", 1)
        put("key2", 2)
    }
    println("Built map: $map") // {key1=1, key2=2}
}

fun main() {
    println("=== Read-only vs Mutable ===")
    demonstrateReadOnlyVsMutable()

    println("\n=== List ===")
    demonstrateList()

    println("\n=== Set ===")
    demonstrateSet()

    println("\n=== Map ===")
    demonstrateMap()

    println("\n=== Queue & Deque ===")
    demonstrateQueue()

    println("\n=== Build Functions ===")
    demonstrateBuildFunctions()
}
