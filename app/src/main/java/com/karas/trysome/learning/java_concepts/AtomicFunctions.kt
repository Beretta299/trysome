package com.karas.trysome.learning.java_concepts

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * =====================================================
 * ATOMIC OPERATIONS & FUNCTIONS
 * =====================================================
 *
 * WHY THIS MATTERS:
 * In multi-threaded environments, simple operations like counter++ are NOT atomic.
 * Atomic classes provide thread-safe operations without locks, which is faster
 * than synchronized blocks.
 *
 * WHAT YOU'LL LEARN:
 * - Why volatile isn't enough for compound operations
 * - AtomicInteger, AtomicBoolean, AtomicReference
 * - CAS (Compare-And-Swap) — the foundation of lock-free programming
 * - When to use atomic vs synchronized vs locks
 *
 * THE PROBLEM:
 * counter++ is actually THREE operations:
 * 1. READ the current value
 * 2. ADD 1 to it
 * 3. WRITE the new value back
 *
 * If two threads do this simultaneously, one increment can be lost.
 * This is called a "race condition" or "lost update".
 */

// =====================================================
// 1. THE PROBLEM — Why we need atomics
// =====================================================

/**
 * Demonstrates why regular variables are NOT thread-safe for concurrent modifications.
 */
fun demonstrateRaceCondition() {
    // NON-ATOMIC counter — will lose increments
    var unsafeCounter = 0

    val threads = List(10) {
        Thread {
            repeat(1000) {
                unsafeCounter++  // NOT ATOMIC — read, increment, write
            }
        }
    }
    threads.forEach { it.start() }
    threads.forEach { it.join() }

    // Expected: 10,000. Actual: usually less due to race conditions
    println("Unsafe counter (expected 10000): $unsafeCounter")

    // ATOMIC counter — no lost increments
    val safeCounter = AtomicInteger(0)

    val safeThreads = List(10) {
        Thread {
            repeat(1000) {
                safeCounter.incrementAndGet()  // ATOMIC — single indivisible operation
            }
        }
    }
    safeThreads.forEach { it.start() }
    safeThreads.forEach { it.join() }

    println("Atomic counter (always 10000): ${safeCounter.get()}")
}

// =====================================================
// 2. VOLATILE — Why it's NOT enough
// =====================================================

/**
 * volatile guarantees:
 * - Visibility — all threads see the latest value immediately
 * - No caching — reads/writes go directly to main memory
 *
 * volatile does NOT guarantee:
 * - Atomicity of compound operations (read-modify-write)
 *
 * Use volatile only for simple flags or single reads/writes, NOT for counters.
 *
 * In Kotlin, use @Volatile annotation (equivalent to Java's volatile keyword).
 */
class VolatileExample {
    // @Volatile ensures visibility across threads
    @Volatile
    var running = true  // Good use — simple boolean flag

    @Volatile
    var counter = 0     // Bad use — counter++ is still not atomic!

    fun demonstrateVisibility() {
        // Without @Volatile, thread might cache `running` and never see the update
        val worker = Thread {
            while (running) {
                // Do work...
            }
            println("Worker stopped (saw running=false)")
        }
        worker.start()

        Thread.sleep(100)
        running = false  // @Volatile ensures worker sees this immediately
        worker.join()
    }
}

// =====================================================
// 3. AtomicInteger — Thread-safe counters
// =====================================================

/**
 * AtomicInteger provides atomic operations on an int value.
 * Uses CAS (Compare-And-Swap) internally — no locks needed.
 */
fun demonstrateAtomicInteger() {
    val counter = AtomicInteger(0)

    // Basic operations
    counter.set(10)                          // Set value
    println("get: ${counter.get()}")         // 10
    println("getAndIncrement: ${counter.getAndIncrement()}")  // 10 (returns old, then increments)
    println("after increment: ${counter.get()}")              // 11
    println("incrementAndGet: ${counter.incrementAndGet()}")  // 12 (increments, then returns new)
    println("addAndGet(5): ${counter.addAndGet(5)}")         // 17
    println("getAndAdd(3): ${counter.getAndAdd(3)}")         // 17 (returns old)
    println("after add: ${counter.get()}")                    // 20

    // decrementAndGet / getAndDecrement
    println("decrementAndGet: ${counter.decrementAndGet()}") // 19

    // compareAndSet — the foundation of CAS
    // Only sets the value if current value matches expected
    val success = counter.compareAndSet(19, 100)  // current IS 19 → set to 100
    println("CAS success: $success, value: ${counter.get()}") // true, 100

    val fail = counter.compareAndSet(19, 200)  // current is 100, NOT 19 → no change
    println("CAS fail: $fail, value: ${counter.get()}")       // false, 100

    // updateAndGet — apply a function atomically
    counter.set(10)
    val doubled = counter.updateAndGet { it * 2 }  // Atomically: read → apply function → write
    println("updateAndGet (doubled): $doubled") // 20

    // accumulateAndGet — combine with another value atomically
    val accumulated = counter.accumulateAndGet(5) { current, delta -> current + delta }
    println("accumulateAndGet (+5): $accumulated") // 25
}

// =====================================================
// 4. AtomicBoolean — Thread-safe flags
// =====================================================

/**
 * AtomicBoolean is useful for one-time initialization flags,
 * shutdown signals, and lock-free coordination.
 */
fun demonstrateAtomicBoolean() {
    val initialized = AtomicBoolean(false)

    // One-time initialization pattern
    fun initialize() {
        // compareAndSet ensures only ONE thread runs initialization
        if (initialized.compareAndSet(false, true)) {
            println("Initializing... (only happens once)")
            // ... expensive initialization ...
        } else {
            println("Already initialized, skipping")
        }
    }

    // Simulate multiple threads trying to initialize
    val threads = List(5) {
        Thread { initialize() }
    }
    threads.forEach { it.start() }
    threads.forEach { it.join() }

    // getAndSet — set new value, return old
    val flag = AtomicBoolean(true)
    val wasTrue = flag.getAndSet(false) // Atomically: get old value, set new
    println("Was true: $wasTrue, now: ${flag.get()}") // true, false
}

// =====================================================
// 5. AtomicReference — Thread-safe object references
// =====================================================

/**
 * AtomicReference<T> provides atomic operations on object references.
 * Useful for lock-free data structures and immutable state updates.
 */
fun demonstrateAtomicReference() {
    data class UserState(val name: String, val loginCount: Int)

    val stateRef = AtomicReference(UserState("Alice", 0))

    // Atomic update using compareAndSet loop (lock-free pattern)
    fun incrementLoginCount() {
        var updated: Boolean
        do {
            val current = stateRef.get()
            val newState = current.copy(loginCount = current.loginCount + 1)
            updated = stateRef.compareAndSet(current, newState)
            // If another thread changed state between get and compareAndSet,
            // this returns false and we retry with the new value
        } while (!updated)
    }

    // Simulate concurrent logins
    val threads = List(10) {
        Thread { incrementLoginCount() }
    }
    threads.forEach { it.start() }
    threads.forEach { it.join() }

    println("Login count (always 10): ${stateRef.get().loginCount}")

    // updateAndGet — simpler version of the CAS loop above
    stateRef.updateAndGet { current ->
        current.copy(loginCount = current.loginCount + 1)
    }
    println("After updateAndGet: ${stateRef.get().loginCount}") // 11

    // getAndUpdate — returns OLD value
    val oldState = stateRef.getAndUpdate { current ->
        current.copy(name = "Bob")
    }
    println("Old state: $oldState, New state: ${stateRef.get()}")
}

// =====================================================
// 6. CAS (Compare-And-Swap) Explained
// =====================================================

/**
 * CAS is the hardware-level operation that makes atomics possible.
 *
 * HOW CAS WORKS (pseudocode):
 *
 *   fun compareAndSwap(memoryLocation, expectedValue, newValue): Boolean {
 *       // This entire block is ONE atomic CPU instruction
 *       if (memoryLocation.value == expectedValue) {
 *           memoryLocation.value = newValue
 *           return true  // Success — value was what we expected, now updated
 *       }
 *       return false  // Failure — someone else changed it first
 *   }
 *
 * WHY CAS IS FASTER THAN LOCKS:
 * - No thread suspension/resumption (expensive OS operations)
 * - No lock contention or deadlock risk
 * - Threads keep running and retry instead of blocking
 *
 * CAS DRAWBACKS:
 * - ABA problem: value changed A→B→A, CAS thinks nothing changed
 *   (solved by AtomicStampedReference which tracks version numbers)
 * - Busy-waiting: if contention is very high, threads waste CPU retrying
 * - Only works for single variables (can't atomically update two things)
 */
fun demonstrateCAS() {
    val value = AtomicInteger(100)

    // Simulating a lock-free withdrawal
    fun withdraw(amount: Int): Boolean {
        while (true) {
            val current = value.get()
            if (current < amount) return false  // Insufficient funds
            val newValue = current - amount
            if (value.compareAndSet(current, newValue)) {
                return true  // Successfully withdrew
            }
            // If CAS failed, another thread modified the value — retry
        }
    }

    val threads = List(5) {
        Thread {
            val success = withdraw(25)
            println("Thread $it withdraw 25: $success, balance: ${value.get()}")
        }
    }
    threads.forEach { it.start() }
    threads.forEach { it.join() }

    println("Final balance: ${value.get()}")
    // 4 threads succeed (4 × 25 = 100), 1 fails (insufficient)
}

// =====================================================
// 7. SYNCHRONIZED vs ATOMIC vs LOCK — When to use what
// =====================================================

/**
 * COMPARISON:
 *
 * ┌───────────────┬──────────────┬───────────────┬───────────────┐
 * │               │ synchronized │ Atomic*       │ ReentrantLock │
 * ├───────────────┼──────────────┼───────────────┼───────────────┤
 * │ Mechanism     │ Monitor lock │ CAS (hw)      │ Lock object   │
 * │ Blocking      │ Yes          │ No (spin)     │ Yes           │
 * │ Performance   │ Moderate     │ Best (low     │ Best (high    │
 * │               │              │ contention)   │ contention)   │
 * │ Deadlock risk │ Yes          │ No            │ Yes           │
 * │ Scope         │ Block/method │ Single var    │ Block         │
 * │ Complexity    │ Simple       │ Simple-Medium │ Medium        │
 * │ Use case      │ Protect      │ Counters,     │ Complex       │
 * │               │ critical     │ flags, simple │ critical      │
 * │               │ sections     │ state         │ sections      │
 * └───────────────┴──────────────┴───────────────┴───────────────┘
 *
 * RULE OF THUMB:
 * - Single counter/flag → AtomicInteger/AtomicBoolean
 * - Single object state → AtomicReference
 * - Multiple related variables → synchronized or ReentrantLock
 * - Need tryLock/timeout → ReentrantLock
 * - Kotlin coroutines → use Mutex instead of all above
 */

fun main() {
    println("=== Race Condition Demo ===")
    demonstrateRaceCondition()

    println("\n=== AtomicInteger ===")
    demonstrateAtomicInteger()

    println("\n=== AtomicBoolean ===")
    demonstrateAtomicBoolean()

    println("\n=== AtomicReference ===")
    demonstrateAtomicReference()

    println("\n=== CAS Demo ===")
    demonstrateCAS()
}
