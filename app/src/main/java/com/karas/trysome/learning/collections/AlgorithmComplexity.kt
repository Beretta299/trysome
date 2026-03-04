package com.karas.trysome.learning.collections

/**
 * =====================================================
 * ALGORITHM COMPLEXITY & COLLECTION OPERATIONS
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Knowing the time complexity of collection operations is crucial for writing
 * performant code and is one of the most common interview topics.
 *
 * WHAT YOU'LL LEARN:
 * - Big O notation basics: O(1), O(log n), O(n), O(n log n), O(n²)
 * - Time complexity of common operations on each collection type
 * - How to choose the right collection based on performance needs
 *
 * COMPLEXITY CHEAT SHEET:
 * ┌─────────────────────────────────────────────────────────────┐
 * │ Collection     │ get/access │ search  │ insert  │ delete   │
 * ├─────────────────────────────────────────────────────────────┤
 * │ ArrayList      │ O(1)       │ O(n)    │ O(n)*   │ O(n)     │
 * │ LinkedList     │ O(n)       │ O(n)    │ O(1)**  │ O(1)**   │
 * │ HashMap        │ O(1)       │ O(1)    │ O(1)    │ O(1)     │
 * │ LinkedHashMap  │ O(1)       │ O(1)    │ O(1)    │ O(1)     │
 * │ TreeMap        │ O(log n)   │ O(log n)│ O(log n)│ O(log n) │
 * │ HashSet        │ —          │ O(1)    │ O(1)    │ O(1)     │
 * │ TreeSet        │ —          │ O(log n)│ O(log n)│ O(log n) │
 * │ ArrayDeque     │ O(1)       │ O(n)    │ O(1)*** │ O(1)***  │
 * └─────────────────────────────────────────────────────────────┘
 *
 * * ArrayList insert: O(1) amortized at end, O(n) in middle (shifting)
 * ** LinkedList: O(1) only if you already have the node reference
 * *** ArrayDeque: O(1) at head/tail only
 *
 * All HashMap/HashSet complexities are AMORTIZED — worst case is O(n) due to hash collisions.
 */

// =====================================================
// 1. O(1) — CONSTANT TIME
// =====================================================

/**
 * O(1) means the operation takes the same time regardless of collection size.
 * The number of elements doesn't matter — it's always "one step".
 *
 * Examples: HashMap get/put, ArrayList get by index, ArrayDeque addFirst/addLast
 */
fun demonstrateO1() {
    // HashMap get/put — O(1) average
    // Hash function computes bucket directly, no scanning needed
    val map = HashMap<String, Int>()
    map["key1"] = 100     // O(1) — compute hash, store in bucket
    val value = map["key1"] // O(1) — compute hash, retrieve from bucket
    println("HashMap get O(1): $value")

    // ArrayList get by index — O(1)
    // Array stores elements contiguously in memory; index = direct memory offset
    val list = ArrayList(listOf(10, 20, 30, 40, 50))
    val element = list[3]   // O(1) — base_address + (index * element_size)
    println("ArrayList get O(1): $element") // 40

    // ArrayList add at END — O(1) amortized
    // Usually O(1), but occasionally O(n) when internal array needs resizing
    list.add(60) // O(1) amortized

    // HashSet contains — O(1) average
    val set = hashSetOf("apple", "banana", "cherry")
    val found = set.contains("banana") // O(1) — compute hash, check bucket
    println("HashSet contains O(1): $found")
}

// =====================================================
// 2. O(log n) — LOGARITHMIC TIME
// =====================================================

/**
 * O(log n) means the operation time grows logarithmically.
 * Each step halves the remaining search space (think binary search).
 *
 * For 1,000,000 elements: only ~20 steps needed (log₂ 1,000,000 ≈ 20)
 *
 * Examples: TreeMap/TreeSet operations, binary search on sorted array
 */
fun demonstrateOLogN() {
    // TreeMap — all operations are O(log n)
    // Internally uses a Red-Black tree (self-balancing BST)
    val treeMap = java.util.TreeMap<Int, String>()
    treeMap[5] = "Five"     // O(log n) — navigate tree to find insert position
    treeMap[3] = "Three"
    treeMap[7] = "Seven"
    treeMap[1] = "One"
    treeMap[9] = "Nine"
    println("TreeMap (sorted): $treeMap")

    val found = treeMap[3]        // O(log n) — traverse tree
    val ceiling = treeMap.ceilingKey(4) // O(log n) — smallest key >= 4
    println("TreeMap get O(log n): $found")
    println("TreeMap ceiling of 4: $ceiling") // 5

    // Binary search on sorted list — O(log n)
    val sortedList = (1..1_000_000).toList()
    val index = sortedList.binarySearch(500_000) // O(log n) — ~20 comparisons
    println("Binary search found at index: $index")

    // TreeSet — O(log n)
    val treeSet = java.util.TreeSet(listOf(50, 20, 80, 10, 30))
    println("TreeSet first: ${treeSet.first()}") // 10, O(log n)
    println("TreeSet last: ${treeSet.last()}")   // 80, O(log n)
}

// =====================================================
// 3. O(n) — LINEAR TIME
// =====================================================

/**
 * O(n) means the operation time grows proportionally to collection size.
 * You might need to visit every element.
 *
 * Examples: List.contains(), ArrayList insert in middle, finding max in unsorted list
 */
fun demonstrateON() {
    val list = (1..100).toList()

    // List.contains() — O(n)
    // Must scan from beginning until element is found (or reach end)
    val found = list.contains(99) // Worst case: checks 99 elements
    println("List.contains O(n): $found")

    // ArrayList add in middle — O(n)
    // Must shift all elements after insertion point
    val mutableList = ArrayList(list)
    mutableList.add(0, 999) // O(n) — shifts ALL 100 elements right
    println("After insert at 0, size: ${mutableList.size}")

    // ArrayList remove from middle — O(n)
    mutableList.removeAt(50) // O(n) — shifts ~50 elements left

    // Finding max in unsorted list — O(n)
    val numbers = listOf(42, 17, 93, 5, 68)
    val max = numbers.max() // O(n) — must check every element
    println("Max value O(n): $max")

    // filter, map, forEach — all O(n)
    val evens = list.filter { it % 2 == 0 } // O(n) — visits each element
    println("Filtered evens count: ${evens.size}")

    // LinkedList get by index — O(n)
    // Must traverse from head node by node
    val linkedList = java.util.LinkedList((1..100).toList())
    val elem = linkedList[50] // O(n) — traverses 50 nodes
    println("LinkedList get(50) O(n): $elem")
}

// =====================================================
// 4. O(n log n) — LINEARITHMIC TIME
// =====================================================

/**
 * O(n log n) is the best achievable complexity for comparison-based sorting.
 *
 * Examples: Collections.sort(), list.sorted(), Arrays.sort()
 */
fun demonstrateONLogN() {
    // Sorting — O(n log n)
    // Kotlin/Java uses TimSort (hybrid of merge sort + insertion sort)
    val unsorted = listOf(5, 2, 8, 1, 9, 3, 7, 4, 6)
    val sorted = unsorted.sorted() // O(n log n)
    println("Sorted O(n log n): $sorted")

    // Sort by custom comparator — still O(n log n)
    val words = listOf("banana", "apple", "cherry", "date")
    val sortedByLength = words.sortedBy { it.length } // O(n log n)
    println("Sorted by length: $sortedByLength")
}

// =====================================================
// 5. O(n²) — QUADRATIC TIME (avoid when possible!)
// =====================================================

/**
 * O(n²) means nested iterations over the collection.
 * Performance degrades rapidly with size. Avoid for large datasets.
 *
 * Common causes: nested loops, bubble sort, checking all pairs
 */
fun demonstrateON2() {
    // Nested loop — checking all pairs — O(n²)
    val list = listOf(1, 2, 3, 4, 5)
    val pairs = mutableListOf<Pair<Int, Int>>()
    for (i in list.indices) {
        for (j in i + 1 until list.size) {
            pairs.add(list[i] to list[j])
        }
    }
    println("All pairs O(n²): $pairs")

    // ANTI-PATTERN: Using list.contains() inside a loop
    // O(n) contains × O(n) loop = O(n²)!
    val listA = (1..100).toList()
    val listB = (50..150).toList()

    // BAD: O(n²) — contains() is O(n) on a list
    val intersectionBad = listA.filter { listB.contains(it) } // O(n²)

    // GOOD: O(n) — convert to HashSet first, contains() becomes O(1)
    val setB = listB.toHashSet()  // O(n) one-time cost
    val intersectionGood = listA.filter { setB.contains(it) } // O(n)

    println("Intersection (same result): $intersectionGood")
}

// =====================================================
// 6. PERFORMANCE COMPARISON DEMO
// =====================================================

/**
 * Practical demonstration showing WHY collection choice matters.
 */
fun performanceComparison() {
    val size = 100_000

    // ArrayList vs LinkedList — get by index
    val arrayList = ArrayList((1..size).toList())
    val linkedList = java.util.LinkedList((1..size).toList())

    // ArrayList.get(50000) — O(1), instant
    val startArray = System.nanoTime()
    repeat(1000) { arrayList[size / 2] }
    val arrayTime = System.nanoTime() - startArray

    // LinkedList.get(50000) — O(n), must traverse 50000 nodes each time
    val startLinked = System.nanoTime()
    repeat(1000) { linkedList[size / 2] }
    val linkedTime = System.nanoTime() - startLinked

    println("ArrayList.get(middle) × 1000: ${arrayTime / 1_000_000}ms")
    println("LinkedList.get(middle) × 1000: ${linkedTime / 1_000_000}ms")
    println("LinkedList is ~${linkedTime / arrayTime}x slower for random access")

    // List.contains vs HashSet.contains
    val list = (1..size).toList()
    val hashSet = list.toHashSet()

    val startListContains = System.nanoTime()
    repeat(1000) { list.contains(size / 2) }
    val listContainsTime = System.nanoTime() - startListContains

    val startSetContains = System.nanoTime()
    repeat(1000) { hashSet.contains(size / 2) }
    val setContainsTime = System.nanoTime() - startSetContains

    println("\nList.contains × 1000: ${listContainsTime / 1_000_000}ms")
    println("HashSet.contains × 1000: ${setContainsTime / 1_000_000}ms")
    println("HashSet is ~${listContainsTime / maxOf(setContainsTime, 1)}x faster for lookups")
}

// =====================================================
// 7. INTERVIEW TIPS
// =====================================================

/**
 * COMMON INTERVIEW QUESTIONS & ANSWERS:
 *
 * Q: "What's the time complexity of HashMap.get()?"
 * A: O(1) average, O(n) worst case (all keys hash to same bucket).
 *    In Java 8+, worst case improved to O(log n) because long chains become trees.
 *
 * Q: "When would you use TreeMap over HashMap?"
 * A: When you need keys in sorted order, range queries (subMap, headMap, tailMap),
 *    or ceiling/floor operations. Trade-off: O(log n) vs O(1) for basic ops.
 *
 * Q: "How does ArrayList handle capacity?"
 * A: Starts with default capacity (10 in Java). When full, creates new array ~1.5x larger
 *    and copies elements. That's why add is "amortized O(1)" — most adds are O(1),
 *    but occasional resize is O(n).
 *
 * Q: "ArrayList vs LinkedList — which should I use?"
 * A: Almost always ArrayList. It has better cache locality (contiguous memory),
 *    lower memory overhead, and O(1) random access. LinkedList only wins for
 *    frequent insertions/removals at known positions (which is rare in practice).
 *
 * Q: "How do you avoid O(n²) when checking if two lists share elements?"
 * A: Convert one to a HashSet, then iterate the other.
 *    list.contains(x) is O(n), set.contains(x) is O(1).
 */

fun main() {
    println("=== O(1) — Constant Time ===")
    demonstrateO1()

    println("\n=== O(log n) — Logarithmic Time ===")
    demonstrateOLogN()

    println("\n=== O(n) — Linear Time ===")
    demonstrateON()

    println("\n=== O(n log n) — Linearithmic Time ===")
    demonstrateONLogN()

    println("\n=== O(n²) — Quadratic Time ===")
    demonstrateON2()

    println("\n=== Performance Comparison ===")
    performanceComparison()
}
