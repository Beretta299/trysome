package com.karas.trysome.learning.java_concepts

/**
 * =====================================================
 * MUTABLE vs IMMUTABLE CONCEPTS
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Understanding mutability is fundamental to writing thread-safe, predictable code.
 * Immutability prevents whole classes of bugs related to shared state.
 *
 * WHAT YOU'LL LEARN:
 * - Mutable vs immutable objects in Java/Kotlin
 * - Defensive copying and why it matters
 * - Kotlin's val vs var vs mutable collections
 * - Thread-safety implications of mutability
 *
 * KEY CONCEPT:
 * "Mutable" = can be changed after creation
 * "Immutable" = cannot be changed after creation (any "change" creates a new object)
 */

// =====================================================
// 1. VAL vs VAR — Reference mutability
// =====================================================

/**
 * val = immutable REFERENCE (like Java's `final`)
 * var = mutable REFERENCE
 *
 * CRITICAL: val does NOT make the OBJECT immutable, only the REFERENCE!
 */
fun demonstrateValVsVar() {
    // var — reference can be reassigned
    var mutableRef = "Hello"
    mutableRef = "World"  // ✅ OK — var can be reassigned
    println("var reassigned: $mutableRef")

    // val — reference CANNOT be reassigned
    val immutableRef = "Hello"
    // immutableRef = "World"  // ❌ Compile error — val cannot be reassigned

    // GOTCHA: val with mutable object — reference is fixed, object can still change!
    val mutableList = mutableListOf(1, 2, 3)
    // mutableList = mutableListOf(4, 5, 6)  // ❌ Cannot reassign val
    mutableList.add(4)  // ✅ But CAN modify the list contents!
    println("val mutableList after add: $mutableList") // [1, 2, 3, 4]

    // Truly immutable: val + immutable type
    val immutableList = listOf(1, 2, 3)
    // immutableList.add(4)  // ❌ No add() method on List<T>
    // immutableList = listOf(4, 5)  // ❌ Cannot reassign val
    println("Truly immutable list: $immutableList")
}

// =====================================================
// 2. IMMUTABLE OBJECTS — String, data class
// =====================================================

/**
 * Immutable objects cannot be modified after creation.
 * Any "modification" creates a new object.
 *
 * Benefits:
 * - Thread-safe by default (no synchronization needed)
 * - Safe as HashMap keys (hashCode won't change)
 * - Easier to reason about (no unexpected state changes)
 * - Can be freely shared between components
 */
fun demonstrateImmutableObjects() {
    // String is immutable in both Java and Kotlin
    val str = "Hello"
    val upper = str.uppercase()  // Creates a NEW string, original unchanged
    println("Original: $str, Upper: $upper") // Hello, HELLO

    // Kotlin data class — immutable by convention (use val properties)
    data class Point(val x: Int, val y: Int)

    val p1 = Point(1, 2)
    // p1.x = 5  // ❌ Compile error — val property
    val p2 = p1.copy(x = 5)  // Creates NEW Point, p1 unchanged
    println("Original: $p1, Copied: $p2") // Point(1,2), Point(5,2)

    // ANTI-PATTERN: Mutable data class
    data class MutablePoint(var x: Int, var y: Int) // Avoid this!

    val mp = MutablePoint(1, 2)
    mp.x = 5 // Possible but dangerous — breaks if used as HashMap key
    println("Mutable point: $mp")
}

// =====================================================
// 3. DEFENSIVE COPYING
// =====================================================

/**
 * Defensive copying protects internal state from external modification.
 * Without it, callers can modify your object's internals through references.
 */
fun demonstrateDefensiveCopying() {
    // PROBLEM: Exposing internal mutable state
    class BadRepository {
        private val items = mutableListOf("A", "B", "C")

        fun getItems(): MutableList<String> = items  // Leaks internal reference!
    }

    val badRepo = BadRepository()
    val leaked = badRepo.getItems()
    leaked.add("HACKED")  // Modifies internal state!
    println("Bad repo items (corrupted): ${badRepo.getItems()}") // [A, B, C, HACKED]

    // SOLUTION 1: Return immutable type
    class GoodRepository1 {
        private val items = mutableListOf("A", "B", "C")

        fun getItems(): List<String> = items  // Read-only view (but still references same list)
    }

    // SOLUTION 2: Return a defensive copy
    class GoodRepository2 {
        private val items = mutableListOf("A", "B", "C")

        fun getItems(): List<String> = items.toList()  // Creates a copy, internal state safe
    }

    val goodRepo = GoodRepository2()
    val copy = goodRepo.getItems()
    // copy is a separate list — modifications don't affect internal state
    println("Good repo items (safe): ${goodRepo.getItems()}") // [A, B, C]

    // SOLUTION 3: Java's Collections.unmodifiableList()
    val original = mutableListOf("X", "Y", "Z")
    val unmodifiable = java.util.Collections.unmodifiableList(original)
    // unmodifiable.add("W")  // ← Throws UnsupportedOperationException at RUNTIME
    // Note: original list changes WILL still be visible through unmodifiable
    original.add("W")
    println("Unmodifiable sees changes: $unmodifiable") // [X, Y, Z, W] — gotcha!

    // Best practice: Collections.unmodifiableList(ArrayList(original))
    // This copies first, then wraps — truly immutable
}

// =====================================================
// 4. MUTABLE COLLECTIONS & THREAD SAFETY
// =====================================================

/**
 * Mutable shared state = bugs waiting to happen.
 *
 * Thread-safety strategies:
 * 1. Make it immutable (best)
 * 2. Use synchronized collections
 * 3. Use concurrent collections (ConcurrentHashMap, etc.)
 * 4. Copy-on-write collections
 */
fun demonstrateThreadSafety() {
    // SOLUTION 1: Immutable collections (no synchronization needed)
    val immutableMap = mapOf("a" to 1, "b" to 2)
    // Safe to read from any thread — can't be modified

    // SOLUTION 2: Synchronized wrapper
    val syncMap = java.util.Collections.synchronizedMap(mutableMapOf<String, Int>())
    syncMap["a"] = 1  // Thread-safe put
    syncMap["b"] = 2  // Thread-safe put
    println("Synchronized map: $syncMap")

    // SOLUTION 3: ConcurrentHashMap (better performance than synchronized)
    val concurrentMap = java.util.concurrent.ConcurrentHashMap<String, Int>()
    concurrentMap["a"] = 1
    concurrentMap["b"] = 2
    concurrentMap.putIfAbsent("a", 99)  // Atomic operation
    println("ConcurrentMap: $concurrentMap")

    // SOLUTION 4: Copy-on-write (good for read-heavy scenarios)
    val cowList = java.util.concurrent.CopyOnWriteArrayList<String>()
    cowList.add("item1")
    cowList.add("item2")
    // Every write creates a new internal array — reads never block
    println("CopyOnWriteArrayList: $cowList")
}

// =====================================================
// 5. KOTLIN-SPECIFIC PATTERNS
// =====================================================

/**
 * Kotlin provides elegant patterns for managing mutability.
 */
fun demonstrateKotlinPatterns() {
    // Pattern 1: Private mutable, public read-only
    // Very common in ViewModels
    class UserRepository {
        private val _users = mutableListOf<String>()
        val users: List<String> get() = _users  // Expose as read-only

        fun addUser(name: String) {
            _users.add(name)
        }
    }

    val repo = UserRepository()
    repo.addUser("Alice")
    repo.addUser("Bob")
    // repo.users.add("Charlie")  // ❌ Compile error — List<String> has no add()
    println("Users: ${repo.users}")

    // Pattern 2: toMutableList() for local modifications
    val original = listOf(1, 2, 3)
    val modified = original.toMutableList().apply {
        add(4)
        removeAt(0)
    }.toList()  // Convert back to immutable
    println("Original: $original, Modified: $modified")

    // Pattern 3: Persistent/structural sharing (conceptual)
    // Each "modification" creates a new collection, old one is unchanged
    val list1 = listOf(1, 2, 3)
    val list2 = list1 + 4          // New list [1, 2, 3, 4]
    val list3 = list1 - 2          // New list [1, 3]
    println("list1: $list1, list2: $list2, list3: $list3")
}

// =====================================================
// 6. INTERVIEW TIPS
// =====================================================

/**
 * COMMON INTERVIEW QUESTIONS:
 *
 * Q: "What's the difference between val and var?"
 * A: val = immutable reference (can't reassign), var = mutable reference (can reassign).
 *    But val does NOT make the object immutable — `val list = mutableListOf()` can still be modified.
 *
 * Q: "How do you make a truly immutable class in Kotlin?"
 * A: Use data class with all val properties of immutable types.
 *    Expose copy() for "modifications". Don't expose internal mutable state.
 *
 * Q: "What is defensive copying?"
 * A: Creating a copy of mutable data before returning it, preventing callers
 *    from modifying your internal state through the returned reference.
 *
 * Q: "Is String mutable or immutable?"
 * A: Immutable. Operations like uppercase(), replace() return NEW strings.
 *    StringBuilder is the mutable counterpart.
 *
 * Q: "How do you handle thread-safe collections?"
 * A: Prefer immutable collections. If mutation is needed, use ConcurrentHashMap,
 *    CopyOnWriteArrayList, or synchronized wrappers. In Kotlin coroutines,
 *    use Mutex or confine state to a single coroutine.
 */

fun main() {
    println("=== val vs var ===")
    demonstrateValVsVar()

    println("\n=== Immutable Objects ===")
    demonstrateImmutableObjects()

    println("\n=== Defensive Copying ===")
    demonstrateDefensiveCopying()

    println("\n=== Thread Safety ===")
    demonstrateThreadSafety()

    println("\n=== Kotlin Patterns ===")
    demonstrateKotlinPatterns()
}
