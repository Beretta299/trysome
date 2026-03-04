package com.karas.trysome.learning.coroutines

import kotlinx.coroutines.*

/**
 * =====================================================
 * COROUTINE EXCEPTION HANDLING — Complete Guide
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Exception handling in coroutines is fundamentally different from regular try/catch.
 * Misunderstanding it leads to crashes, swallowed exceptions, and hard-to-debug issues.
 * This is one of the most common Android interview topics.
 *
 * WHAT YOU'LL LEARN:
 * - How exceptions propagate in structured concurrency
 * - CoroutineExceptionHandler — when it works and when it doesn't
 * - SupervisorJob / supervisorScope — preventing cascade failures
 * - launch vs async exception differences
 * - Practical error handling patterns
 *
 * KEY RULE:
 * When a child coroutine fails, it cancels the parent, which cancels ALL other children.
 * This is the "cascade cancellation" behavior of structured concurrency.
 *
 * EXCEPTION PROPAGATION FLOW:
 *
 *   Child throws exception
 *        |
 *   Child is cancelled
 *        |
 *   Exception propagated to parent
 *        |
 *   Parent cancels ALL other children
 *        |
 *   Parent cancels itself
 *        |
 *   Exception propagated to parent's parent (and so on...)
 *        |
 *   Reaches root -> CoroutineExceptionHandler (if installed) or crashes
 */

// =====================================================
// 1. DEFAULT BEHAVIOR — Cascade Cancellation
// =====================================================

/**
 * By default, when a child coroutine fails:
 * 1. The failed child is cancelled
 * 2. The exception is sent to the parent
 * 3. The parent cancels ALL remaining children
 * 4. The parent fails with the same exception
 *
 * This is "structured concurrency" — failure is propagated up.
 */
fun demonstrateCascadeCancellation() = runBlocking {
    println("--- Cascade Cancellation ---")

    try {
        coroutineScope {
            // Child 1 — will fail
            launch {
                delay(100)
                println("Child 1: throwing exception!")
                throw RuntimeException("Child 1 failed")
            }

            // Child 2 — will be cancelled because sibling failed
            launch {
                try {
                    delay(2000)  // Long work
                    println("Child 2: finished")  // NEVER printed
                } catch (e: CancellationException) {
                    println("Child 2: cancelled because sibling failed!")
                    throw e  // Always rethrow CancellationException!
                }
            }

            // Child 3 — also cancelled
            launch {
                try {
                    delay(2000)
                    println("Child 3: finished")  // NEVER printed
                } catch (e: CancellationException) {
                    println("Child 3: also cancelled!")
                    throw e
                }
            }
        }
    } catch (e: RuntimeException) {
        println("Caught in parent: ${e.message}")
    }
}

// =====================================================
// 2. CoroutineExceptionHandler
// =====================================================

/**
 * CoroutineExceptionHandler is a "last resort" handler for UNCAUGHT exceptions.
 *
 * IMPORTANT RULES:
 * - Works on ROOT coroutines only (top-level launch)
 * - Must be installed on the root CoroutineScope or root launch
 * - Does NOT work on child coroutines (exception goes to parent first)
 * - Does NOT work with async (exception is delivered via Deferred.await())
 * - Does NOT prevent cancellation of sibling coroutines
 *
 * Think of it as Thread.UncaughtExceptionHandler for coroutines.
 */
fun demonstrateCoroutineExceptionHandler() = runBlocking {
    println("\n--- CoroutineExceptionHandler ---")

    val handler = CoroutineExceptionHandler { _, exception ->
        println("Handler caught: ${exception.message}")
    }

    // Works — handler on root coroutine scope
    val scope = CoroutineScope(Job() + handler)
    scope.launch {
        throw RuntimeException("Root coroutine failure")
    }.join()
    // Output: Handler caught: Root coroutine failure

    // Does NOT work with async — exception is in Deferred
    val scope3 = CoroutineScope(Job() + handler)
    val deferred = scope3.async {
        throw RuntimeException("Async failure")
    }
    try {
        deferred.await()  // Exception thrown HERE, not caught by handler
    } catch (e: RuntimeException) {
        println("Caught async exception via await(): ${e.message}")
    }
}

// =====================================================
// 3. SupervisorJob — Preventing Cascade
// =====================================================

/**
 * SupervisorJob changes the exception propagation:
 * - Child failure does NOT cancel the parent or siblings
 * - Each child fails independently
 * - Exceptions still need to be handled (via CEH or try/catch)
 *
 * USE WHEN: Independent tasks that shouldn't affect each other.
 * Example: Loading multiple UI sections — one failing shouldn't break all.
 */
fun demonstrateSupervisorJob() = runBlocking {
    println("\n--- SupervisorJob ---")

    val handler = CoroutineExceptionHandler { _, exception ->
        println("Handler caught: ${exception.message}")
    }

    // SupervisorJob — children fail independently
    val supervisor = CoroutineScope(SupervisorJob() + handler)

    // Child 1 — fails
    supervisor.launch {
        delay(100)
        println("Child 1: throwing exception")
        throw RuntimeException("Child 1 failed")
    }

    // Child 2 — NOT cancelled, continues running
    supervisor.launch {
        delay(200)
        println("Child 2: still running! (not affected by child 1)")
    }

    // Child 3 — NOT cancelled, continues running
    supervisor.launch {
        delay(300)
        println("Child 3: also still running!")
    }

    delay(500)  // Wait for all to complete
    supervisor.cancel()
}

// =====================================================
// 4. supervisorScope — Scoped supervisor behavior
// =====================================================

/**
 * supervisorScope { } creates a scope where children fail independently,
 * similar to SupervisorJob but scoped to a block.
 *
 * KEY DIFFERENCE from coroutineScope:
 * - coroutineScope: one child fails -> all fail
 * - supervisorScope: one child fails -> others continue
 *
 * IMPORTANT: supervisorScope itself still throws if a child fails
 * and there's no handler. Use try/catch around individual children.
 */
fun demonstrateSupervisorScope() = runBlocking {
    println("\n--- supervisorScope ---")

    supervisorScope {
        // Child 1 — fails
        val child1 = launch {
            delay(100)
            throw RuntimeException("Child 1 failed in supervisorScope")
        }

        // Child 2 — continues despite child1's failure
        val child2 = launch {
            delay(200)
            println("supervisorScope Child 2: completed successfully!")
        }

        // We need to handle child1's exception somehow
        try {
            child1.join()
        } catch (_: Exception) {
            // Note: join() doesn't rethrow the exception
            // The exception is handled by the scope's exception handler
        }

        child2.join()
    }
}

// =====================================================
// 5. launch vs async — Exception Differences
// =====================================================

/**
 * launch and async handle exceptions DIFFERENTLY:
 *
 * launch:
 * - Exception is propagated IMMEDIATELY to the parent
 * - Handled by CoroutineExceptionHandler (if root) or parent scope
 * - Fire-and-forget semantics
 *
 * async:
 * - Exception is STORED in the Deferred result
 * - Thrown when you call await()
 * - You can catch it with try/catch around await()
 * - BUT: the exception still propagates to parent scope!
 *
 * GOTCHA: Even with async, the exception cancels the parent scope!
 * The fact that it's in Deferred doesn't prevent structured concurrency propagation.
 */
fun demonstrateLaunchVsAsync() = runBlocking {
    println("\n--- launch vs async ---")

    // launch — exception propagated immediately
    try {
        coroutineScope {
            launch {
                throw RuntimeException("launch failure")
            }
        }
    } catch (e: RuntimeException) {
        println("launch exception caught in coroutineScope: ${e.message}")
    }

    // async in supervisorScope — exception ONLY in Deferred
    println("\nasync in supervisorScope:")
    supervisorScope {
        val deferred = async {
            throw RuntimeException("async in supervisor")
        }
        try {
            deferred.await()
        } catch (e: RuntimeException) {
            println("Caught from await() only: ${e.message}")
        }
        // Other children continue fine
        println("supervisorScope continues after async failure")
    }
}

// =====================================================
// 6. try/catch Inside Coroutines
// =====================================================

/**
 * try/catch inside a coroutine works for LOCAL error handling.
 * The exception doesn't propagate to parent if caught locally.
 *
 * This is the SIMPLEST and most RECOMMENDED approach for most cases.
 */
fun demonstrateTryCatchInCoroutine() = runBlocking {
    println("\n--- try/catch Inside Coroutines ---")

    coroutineScope {
        // Child 1 — catches its own exception
        launch {
            try {
                delay(100)
                throw RuntimeException("Handled locally")
            } catch (e: RuntimeException) {
                println("Child 1 handled its own exception: ${e.message}")
                // Exception does NOT propagate to parent!
            }
        }

        // Child 2 — not affected because child 1 caught its exception
        launch {
            delay(200)
            println("Child 2: running fine (child 1 handled its own error)")
        }
    }
}

// =====================================================
// 7. PRACTICAL PATTERNS
// =====================================================

/**
 * Pattern 1: ViewModel-style error handling
 * Use supervisorScope + try/catch for independent operations.
 */
class ErrorHandlingViewModel {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Pattern: Each operation handles its own errors
    fun loadData() {
        viewModelScope.launch {
            try {
                val data = fetchData()
                println("Data loaded: $data")
            } catch (e: Exception) {
                println("Error loading data: ${e.message}")
            }
        }
    }

    // Pattern: Multiple independent loads
    fun loadDashboard() {
        viewModelScope.launch {
            // supervisorScope so one failure doesn't cancel others
            supervisorScope {
                launch {
                    try {
                        val user = fetchUser()
                        println("User loaded: $user")
                    } catch (e: Exception) {
                        println("User load failed: ${e.message}")
                    }
                }

                launch {
                    try {
                        val posts = fetchPosts()
                        println("Posts loaded: $posts")
                    } catch (e: Exception) {
                        println("Posts load failed: ${e.message}")
                    }
                }
            }
            println("Dashboard load complete")
        }
    }

    private suspend fun fetchData(): String {
        delay(100)
        return "Sample data"
    }

    private suspend fun fetchUser(): String {
        delay(100)
        return "User123"
    }

    private suspend fun fetchPosts(): List<String> {
        delay(100)
        return listOf("Post 1", "Post 2")
    }

    fun clear() {
        viewModelScope.cancel()
    }
}

/**
 * Pattern 2: Retry with exponential backoff
 */
suspend fun <T> retryWithBackoff(
    maxRetries: Int = 3,
    initialDelay: Long = 100,
    maxDelay: Long = 1000,
    factor: Double = 2.0,
    block: suspend () -> T
): T {
    var currentDelay = initialDelay
    repeat(maxRetries - 1) { attempt ->
        try {
            return block()
        } catch (e: Exception) {
            if (e is CancellationException) throw e  // Never retry cancellation!
            println("Attempt ${attempt + 1} failed: ${e.message}, retrying in ${currentDelay}ms")
        }
        delay(currentDelay)
        currentDelay = (currentDelay * factor).toLong().coerceAtMost(maxDelay)
    }
    return block()  // Last attempt — let exception propagate
}

// =====================================================
// 8. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * EXCEPTION HANDLING CHEAT SHEET:
 *
 * ┌──────────────────────┬──────────────────────────────────────────┐
 * │ Scenario             │ Solution                                 │
 * ├──────────────────────┼──────────────────────────────────────────┤
 * │ Single operation     │ try/catch inside launch { }              │
 * │ Multiple independent │ supervisorScope + try/catch per child    │
 * │ Global handler       │ CEH on root scope (last resort)          │
 * │ async result         │ try/catch around await()                 │
 * │ ViewModel            │ SupervisorJob scope + try/catch per op   │
 * │ Retry logic          │ Custom retry wrapper (see pattern above) │
 * └──────────────────────┴──────────────────────────────────────────┘
 *
 * KEY INTERVIEW POINTS:
 *
 * Q: "What happens when a child coroutine throws an exception?"
 * A: Exception propagates to parent -> parent cancels all children -> parent fails.
 *    This is "cascade cancellation" in structured concurrency.
 *
 * Q: "How does SupervisorJob differ from regular Job?"
 * A: SupervisorJob doesn't cancel other children when one fails.
 *    Each child fails independently. Useful for UI with independent sections.
 *
 * Q: "Where should CoroutineExceptionHandler be installed?"
 * A: On the ROOT scope only. It doesn't work on child coroutines.
 *    Think of it as the uncaught exception handler — last resort.
 *
 * Q: "What's the difference between launch and async for exceptions?"
 * A: launch propagates immediately. async stores in Deferred and throws at await().
 *    But BOTH propagate to parent scope in structured concurrency.
 *
 * Q: "Should you catch CancellationException?"
 * A: No! Always rethrow it. Catching it breaks structured concurrency cancellation.
 *    Use: catch (e: Exception) { if (e is CancellationException) throw e; handle(e) }
 */

fun main() = runBlocking {
    demonstrateCascadeCancellation()
    demonstrateCoroutineExceptionHandler()
    demonstrateSupervisorJob()
    demonstrateSupervisorScope()
    demonstrateLaunchVsAsync()
    demonstrateTryCatchInCoroutine()

    println("\n--- Practical: ViewModel Pattern ---")
    val vm = ErrorHandlingViewModel()
    vm.loadData()
    delay(300)
    vm.clear()

    println("\n--- Practical: Retry Pattern ---")
    var attempt = 0
    val result = retryWithBackoff(maxRetries = 3) {
        attempt++
        if (attempt < 3) throw RuntimeException("Attempt $attempt failed")
        "Success on attempt $attempt"
    }
    println("Retry result: $result")
}
