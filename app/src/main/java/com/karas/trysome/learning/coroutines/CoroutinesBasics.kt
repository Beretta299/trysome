package com.karas.trysome.learning.coroutines

import kotlinx.coroutines.*
import kotlin.system.measureTimeMillis

/**
 * =====================================================
 * COROUTINES BASICS — Complete Guide
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Coroutines are the standard way to handle asynchronous work in Kotlin
 * and modern Android development. They replace callbacks, RxJava chains,
 * and AsyncTask with sequential, readable code. Every Android interview
 * expects solid coroutine fundamentals.
 *
 * WHAT YOU'LL LEARN:
 * - What coroutines are and how they differ from threads
 * - Coroutine builders: launch, async, runBlocking
 * - Dispatchers and thread pools
 * - Structured concurrency and parent-child relationships
 * - Job lifecycle and state machine
 * - Cooperative cancellation patterns
 * - Suspend functions and compiler transformations
 * - Practical patterns: sequential vs concurrent execution
 *
 * COMPLEMENTS:
 * This file covers coroutine fundamentals. For exception handling,
 * SupervisorJob, supervisorScope, CoroutineExceptionHandler, and
 * error-handling patterns, see CoroutineExceptionHandling.kt.
 *
 * COROUTINE MENTAL MODEL:
 *
 *   ┌─────────────────────────────────────────────────┐
 *   │              Thread (OS-level)                   │
 *   │  ┌──────────┐ ┌──────────┐ ┌──────────┐        │
 *   │  │Coroutine │ │Coroutine │ │Coroutine │  ...    │
 *   │  │    A     │ │    B     │ │    C     │        │
 *   │  └──────────┘ └──────────┘ └──────────┘        │
 *   │                                                 │
 *   │  Thousands of coroutines share a few threads!   │
 *   └─────────────────────────────────────────────────┘
 */

// =====================================================
// 1. WHAT ARE COROUTINES
// =====================================================

/**
 * Coroutines are lightweight, suspendable computations.
 * Unlike threads, they don't map 1:1 to OS threads.
 * You can run 100,000 coroutines on a handful of threads.
 *
 * CONCURRENCY vs PARALLELISM:
 *
 *   Concurrency (single core):
 *   ──[A]──[B]──[A]──[B]──[A]──   (interleaved, not simultaneous)
 *
 *   Parallelism (multi-core):
 *   Core 1: ──[A]──[A]──[A]──
 *   Core 2: ──[B]──[B]──[B]──     (truly simultaneous)
 *
 * Coroutines provide CONCURRENCY. Whether they execute in PARALLEL
 * depends on the dispatcher and available CPU cores.
 *
 * The `suspend` keyword marks a function that can pause (suspend)
 * execution without blocking the underlying thread. When a coroutine
 * suspends, the thread is free to run other coroutines.
 *
 * UNDER THE HOOD — Continuation-Passing Style (CPS):
 * The Kotlin compiler transforms every suspend function into a state
 * machine. Each suspension point becomes a state. A Continuation object
 * carries the state and knows how to resume. You never write this
 * yourself — the compiler does it automatically.
 *
 *   suspend fun fetchData(): String {
 *       val a = networkCall()   // suspension point 1
 *       val b = dbQuery(a)      // suspension point 2
 *       return b
 *   }
 *
 *   // Compiler generates roughly:
 *   // fun fetchData(continuation: Continuation<String>): Any? {
 *   //     when (continuation.label) {
 *   //         0 -> { label = 1; return networkCall(continuation) }
 *   //         1 -> { label = 2; return dbQuery(result, continuation) }
 *   //         2 -> { return result }
 *   //     }
 *   // }
 */
fun demonstrateWhatAreCoroutines() = runBlocking {
    println("=== 1. What Are Coroutines ===")

    // Launching 100,000 coroutines — try this with threads and watch your system cry
    val time = measureTimeMillis {
        val jobs = List(100_000) {
            launch {
                delay(100) // suspend, does NOT block the thread
            }
        }
        jobs.forEach { it.join() }
    }
    println("Launched 100,000 coroutines in ${time}ms")
    println("(Try doing that with 100,000 threads!)\n")

    // Demonstrating suspend vs blocking
    println("Coroutine on thread: ${Thread.currentThread().name}")
    delay(10) // suspends — thread is free for other work
    println("Resumed on thread: ${Thread.currentThread().name}")
}

// =====================================================
// 2. COROUTINE BUILDERS
// =====================================================

/**
 * Coroutine builders are the entry points for creating coroutines.
 * Each builder serves a different purpose:
 *
 * ┌───────────────┬──────────────┬───────────────────────────────────┐
 * │ Builder       │ Returns      │ Purpose                           │
 * ├───────────────┼──────────────┼───────────────────────────────────┤
 * │ launch { }    │ Job          │ Fire-and-forget, side effects     │
 * │ async { }     │ Deferred<T>  │ Returns a result, call await()    │
 * │ runBlocking{} │ T            │ Bridges blocking & coroutine world│
 * └───────────────┴──────────────┴───────────────────────────────────┘
 *
 * RULE OF THUMB:
 * - Need the result? Use async.
 * - Don't need the result? Use launch.
 * - At the very top level (main, tests)? Use runBlocking.
 * - In Android? Use viewModelScope.launch or lifecycleScope.launch.
 */

/**
 * launch — Fire and Forget
 *
 * Returns a Job (not a result). Use for side effects like
 * logging, updating UI, writing to DB, sending analytics.
 */
suspend fun demonstrateLaunch() {
    println("=== 2a. launch — Fire and Forget ===")

    coroutineScope {
        val job: Job = launch {
            println("  launch: Starting work on ${Thread.currentThread().name}")
            delay(200)
            println("  launch: Work complete!")
            // No return value — this is fire-and-forget
        }

        println("  Main coroutine continues immediately")
        job.join() // optionally wait for it
        println("  After job.join()\n")
    }
}

/**
 * async — Returns a Deferred<T>
 *
 * Use when you need a computed result. Deferred<T> extends Job,
 * so it has all Job capabilities plus await() to get the value.
 *
 * IMPORTANT: async starts eagerly by default. Use CoroutineStart.LAZY
 * if you want to defer execution until await() is called.
 */
suspend fun demonstrateAsync() {
    println("=== 2b. async — Returns Deferred<T> ===")

    coroutineScope {
        // Eager start (default)
        val deferred: Deferred<Int> = async {
            println("  async: Computing on ${Thread.currentThread().name}")
            delay(200)
            42 // return value
        }

        println("  Main coroutine continues while async computes")
        val result = deferred.await() // suspends until result is ready
        println("  Got result: $result")

        // Lazy start — doesn't execute until await() or start()
        val lazyDeferred = async(start = CoroutineStart.LAZY) {
            println("  lazy async: I only run when needed")
            99
        }
        println("  Lazy deferred created but NOT started yet")
        val lazyResult = lazyDeferred.await() // triggers execution
        println("  Lazy result: $lazyResult\n")
    }
}

/**
 * runBlocking — Bridges Blocking and Coroutine Worlds
 *
 * Blocks the current thread until all coroutines inside complete.
 * Use ONLY at the very top level: main(), tests, or framework callbacks.
 * NEVER use inside a coroutine — it defeats the purpose and can deadlock.
 */
fun demonstrateRunBlocking() {
    println("=== 2c. runBlocking ===")

    // This blocks the calling thread
    val result = runBlocking {
        delay(100)
        "Result from runBlocking"
    }
    println("  runBlocking returned: $result")
    println("  Thread was BLOCKED until completion\n")
}

// =====================================================
// 3. DISPATCHERS
// =====================================================

/**
 * Dispatchers determine WHICH THREAD(S) a coroutine runs on.
 *
 * ┌──────────────────────┬─────────────────────────────────────────────┐
 * │ Dispatcher           │ Use For                                     │
 * ├──────────────────────┼─────────────────────────────────────────────┤
 * │ Dispatchers.Main     │ UI updates (Android only)                   │
 * │                      │ Backed by: Android main/UI thread           │
 * ├──────────────────────┼─────────────────────────────────────────────┤
 * │ Dispatchers.IO       │ Network calls, file I/O, database ops       │
 * │                      │ Backed by: shared pool of 64+ threads       │
 * │                      │ Shares threads with Default when idle       │
 * ├──────────────────────┼─────────────────────────────────────────────┤
 * │ Dispatchers.Default  │ CPU-intensive: sorting, parsing, JSON       │
 * │                      │ Backed by: pool sized to CPU core count     │
 * ├──────────────────────┼─────────────────────────────────────────────┤
 * │ Dispatchers.Unconfin │ Starts in caller's thread, resumes in       │
 * │ ed                   │ whatever thread the suspension completed on  │
 * │                      │ WARNING: unpredictable, rarely useful        │
 * └──────────────────────┴─────────────────────────────────────────────┘
 *
 * withContext(dispatcher) — switches the dispatcher within a coroutine
 * without creating a new coroutine. This is the idiomatic way to
 * switch threads inside a suspend function.
 */
suspend fun demonstrateDispatchers() {
    println("=== 3. Dispatchers ===")

    coroutineScope {
        // Default dispatcher — CPU-bound work
        launch(Dispatchers.Default) {
            println("  Default: ${Thread.currentThread().name}")
        }

        // IO dispatcher — blocking I/O
        launch(Dispatchers.IO) {
            println("  IO: ${Thread.currentThread().name}")
        }

        // Unconfined — starts in caller thread
        launch(Dispatchers.Unconfined) {
            println("  Unconfined BEFORE delay: ${Thread.currentThread().name}")
            delay(10)
            println("  Unconfined AFTER delay: ${Thread.currentThread().name} (may differ!)")
        }
    }

    println()

    // withContext — switch dispatcher without new coroutine
    coroutineScope {
        println("  Before withContext: ${Thread.currentThread().name}")

        val data = withContext(Dispatchers.IO) {
            println("  Inside withContext(IO): ${Thread.currentThread().name}")
            // Simulate network call
            delay(100)
            "fetched data"
        }

        println("  After withContext: ${Thread.currentThread().name}, data=$data\n")
    }
}

// =====================================================
// 4. STRUCTURED CONCURRENCY
// =====================================================

/**
 * Structured concurrency is the principle that coroutines are organized
 * in a parent-child hierarchy. This guarantees:
 *
 *   1. INHERITANCE — Children inherit the parent's coroutine context
 *      (dispatcher, job, exception handler, etc.)
 *
 *   2. CANCELLATION — When a parent is cancelled, ALL children are cancelled.
 *
 *   3. COMPLETION — A parent coroutine WAITS for all children to complete
 *      before completing itself.
 *
 * SCOPE HIERARCHY:
 *
 *   ┌─────────── Parent Scope ────────────┐
 *   │                                      │
 *   │  ┌─ Child 1 ─┐  ┌─ Child 2 ─┐      │
 *   │  │            │  │            │      │
 *   │  │  launch {} │  │  async {}  │      │
 *   │  │            │  │            │      │
 *   │  └────────────┘  └────────────┘      │
 *   │                                      │
 *   │  Parent WAITS for both children.     │
 *   │  Parent cancelled → both cancelled.  │
 *   └──────────────────────────────────────┘
 *
 * THREE WAYS TO CREATE SCOPES:
 *
 * 1. coroutineScope { } — (lowercase 'c', function)
 *    Creates a sub-scope. Suspends until all children finish.
 *    If any child fails, all siblings are cancelled and the
 *    scope rethrows the exception.
 *
 * 2. CoroutineScope(context) — (uppercase 'C', interface/constructor)
 *    Creates a standalone scope with its own lifecycle.
 *    Used in ViewModels, Services, etc. You must cancel it manually.
 *
 * 3. GlobalScope — A scope with no parent, no lifecycle.
 *    Coroutines launched here live until the process dies or
 *    they complete. No structured concurrency. AVOID in production.
 *
 * WHY GlobalScope IS BAD:
 * - No automatic cancellation → memory leaks
 * - No parent-child relationship → unstructured
 * - Cannot be tested properly
 * - Equivalent to launching a fire-and-forget thread
 */
suspend fun demonstrateStructuredConcurrency() {
    println("=== 4. Structured Concurrency ===")

    // Demonstrating that parent waits for all children
    println("  --- Parent waits for children ---")
    val parentTime = measureTimeMillis {
        coroutineScope {
            launch {
                delay(200)
                println("  Child 1 done (200ms)")
            }
            launch {
                delay(300)
                println("  Child 2 done (300ms)")
            }
            // Parent coroutineScope will NOT complete until both children finish
        }
    }
    println("  Parent completed after ${parentTime}ms (waited for slowest child)")

    println()

    // Demonstrating cancellation propagation
    println("  --- Cancellation propagates to children ---")
    val parentJob = CoroutineScope(Dispatchers.Default).launch {
        launch {
            try {
                delay(5000)
                println("  Child A: should NOT print")
            } catch (e: CancellationException) {
                println("  Child A: cancelled!")
                throw e
            }
        }
        launch {
            try {
                delay(5000)
                println("  Child B: should NOT print")
            } catch (e: CancellationException) {
                println("  Child B: cancelled!")
                throw e
            }
        }
    }

    delay(100)
    println("  Cancelling parent...")
    parentJob.cancel()
    parentJob.join()
    println("  Both children were cancelled because parent was cancelled\n")

    // coroutineScope vs CoroutineScope
    println("  --- coroutineScope (function) ---")
    coroutineScope {
        launch {
            delay(50)
            println("  coroutineScope child: parent suspends until I'm done")
        }
    }
    println("  coroutineScope completed — all children finished\n")
}

// =====================================================
// 5. JOB LIFECYCLE
// =====================================================

/**
 * A Job represents the lifecycle of a coroutine.
 * Every coroutine created with launch or async has a Job.
 *
 * JOB STATE MACHINE:
 *
 *                        ┌────────────┐
 *            start()     │            │
 *   ┌──────────────────> │   Active   │ ──────────────┐
 *   │                    │            │               │
 *   │                    └────────────┘               │
 *   │                         │                       │
 * ┌─────────┐                 │ completes       cancel()
 * │   New   │                 │                       │
 * │ (Lazy)  │                 v                       v
 * └─────────┘          ┌────────────┐          ┌────────────┐
 *                      │ Completing │          │ Cancelling │
 *                      │            │          │            │
 *                      └────────────┘          └────────────┘
 *                            │                       │
 *                            v                       v
 *                      ┌────────────┐          ┌────────────┐
 *                      │ Completed  │          │ Cancelled  │
 *                      └────────────┘          └────────────┘
 *
 * STATE PROPERTIES:
 *
 * ┌──────────────┬──────────┬─────────────┬─────────────┐
 * │ State        │ isActive │ isCompleted  │ isCancelled │
 * ├──────────────┼──────────┼─────────────┼─────────────┤
 * │ New (lazy)   │  false   │    false     │    false    │
 * │ Active       │  true    │    false     │    false    │
 * │ Completing   │  true    │    false     │    false    │
 * │ Cancelling   │  false   │    false     │    true     │
 * │ Cancelled    │  false   │    true      │    true     │
 * │ Completed    │  false   │    true      │    false    │
 * └──────────────┴──────────┴─────────────┴─────────────┘
 *
 * KEY OPERATIONS:
 * - job.join()   — suspends until the job completes (does not throw)
 * - job.cancel() — requests cancellation (cooperative!)
 * - job.start()  — starts a lazy job
 */
suspend fun demonstrateJobLifecycle() {
    println("=== 5. Job Lifecycle ===")

    coroutineScope {
        // Regular (eager) job
        val job = launch {
            println("  Job: running (isActive=${coroutineContext[Job]?.isActive})")
            delay(200)
        }

        println("  After launch — isActive=${job.isActive}, isCompleted=${job.isCompleted}")
        job.join()
        println("  After join  — isActive=${job.isActive}, isCompleted=${job.isCompleted}")
        println()

        // Lazy job — New state
        val lazyJob = launch(start = CoroutineStart.LAZY) {
            println("  Lazy job: now running!")
            delay(100)
        }
        println("  Lazy job created — isActive=${lazyJob.isActive} (not started yet)")
        lazyJob.start()
        println("  Lazy job started — isActive=${lazyJob.isActive}")
        lazyJob.join()
        println("  Lazy job done  — isCompleted=${lazyJob.isCompleted}")
        println()

        // Cancel a job
        val cancelJob = launch {
            delay(5000) // long work
        }
        println("  Cancel job — isActive=${cancelJob.isActive}")
        cancelJob.cancel()
        cancelJob.join() // always join after cancel to wait for completion
        println("  Cancel job — isCancelled=${cancelJob.isCancelled}, isCompleted=${cancelJob.isCompleted}\n")
    }
}

// =====================================================
// 6. CANCELLATION
// =====================================================

/**
 * Cancellation in coroutines is COOPERATIVE.
 * Calling job.cancel() does NOT forcefully stop the coroutine.
 * The coroutine must CHECK for cancellation at suspension points.
 *
 * All kotlinx.coroutines suspend functions (delay, yield, withContext, etc.)
 * check for cancellation automatically. But CPU-intensive loops do NOT
 * suspend, so they won't see cancellation unless you check explicitly.
 *
 * THREE WAYS TO CHECK FOR CANCELLATION:
 *
 * 1. isActive — property on CoroutineScope
 *    Use in while/for loops: while (isActive) { ... }
 *
 * 2. ensureActive() — throws CancellationException if not active
 *    Place at start of each loop iteration
 *
 * 3. yield() — checks cancellation AND gives other coroutines a chance to run
 *    Good for CPU-heavy loops where you want fairness
 *
 * CancellationException:
 * - This is the mechanism for cancellation
 * - It is ALWAYS treated specially: never logged as error
 * - NEVER swallow it. Always rethrow if you catch it.
 * - Parent scope treats it as normal completion (not failure)
 *
 * withTimeout / withTimeoutOrNull:
 * - withTimeout(timeMillis) — throws TimeoutCancellationException if time runs out
 * - withTimeoutOrNull(timeMillis) — returns null instead of throwing
 *
 * NonCancellable:
 * - Use withContext(NonCancellable) { } in finally blocks
 *   when you need to do cleanup that involves suspend functions
 *   (normally suspend calls in a cancelled coroutine immediately throw)
 */
suspend fun demonstrateCancellation() {
    println("=== 6. Cancellation ===")

    // --- isActive check ---
    println("  --- isActive check in loop ---")
    coroutineScope {
        val job = launch(Dispatchers.Default) {
            var i = 0
            while (isActive) { // cooperative check
                i++
                if (i % 1_000_000 == 0) {
                    println("  Working... iteration $i")
                }
                if (i >= 3_000_000) break // safety for demo
            }
            println("  Loop ended. isActive=$isActive, iterations=$i")
        }
        delay(5)
        job.cancel()
        job.join()
    }
    println()

    // --- ensureActive ---
    println("  --- ensureActive() ---")
    coroutineScope {
        val job = launch(Dispatchers.Default) {
            try {
                repeat(Int.MAX_VALUE) { i ->
                    ensureActive() // throws CancellationException if cancelled
                    if (i % 1_000_000 == 0 && i > 0) {
                        println("  ensureActive loop: iteration $i")
                    }
                }
            } catch (e: CancellationException) {
                println("  ensureActive: caught CancellationException")
                throw e // ALWAYS rethrow!
            }
        }
        delay(5)
        job.cancel()
        job.join()
    }
    println()

    // --- yield ---
    println("  --- yield() ---")
    coroutineScope {
        val job = launch(Dispatchers.Default) {
            try {
                repeat(100) { i ->
                    yield() // checks cancellation + gives other coroutines a turn
                    if (i % 20 == 0) {
                        println("  yield loop: iteration $i")
                    }
                }
            } catch (e: CancellationException) {
                println("  yield: caught CancellationException")
                throw e
            }
        }
        delay(1)
        job.cancel()
        job.join()
    }
    println()

    // --- withTimeout ---
    println("  --- withTimeout / withTimeoutOrNull ---")
    try {
        withTimeout(100) {
            println("  withTimeout: starting long work")
            delay(500) // exceeds timeout
            println("  withTimeout: should NOT print")
        }
    } catch (e: TimeoutCancellationException) {
        println("  withTimeout: timed out! ${e.message}")
    }

    val result = withTimeoutOrNull(100) {
        delay(500)
        "completed"
    }
    println("  withTimeoutOrNull: result = $result (null means timed out)")
    println()

    // --- NonCancellable for cleanup ---
    println("  --- NonCancellable for cleanup ---")
    coroutineScope {
        val job = launch {
            try {
                println("  Starting work...")
                delay(5000)
            } finally {
                // In a cancelled coroutine, suspend calls throw immediately.
                // NonCancellable lets us run suspend functions in finally.
                withContext(NonCancellable) {
                    println("  Cleanup: saving state (using suspend in finally)")
                    delay(50) // this works because of NonCancellable
                    println("  Cleanup: done!")
                }
            }
        }
        delay(50)
        job.cancel()
        job.join()
    }
    println()
}

// =====================================================
// 7. SUSPEND FUNCTIONS
// =====================================================

/**
 * The `suspend` keyword tells the compiler:
 * "This function can pause and resume without blocking the thread."
 *
 * RULES:
 * - Suspend functions can ONLY be called from another suspend function
 *   or from a coroutine builder (launch, async, runBlocking)
 * - Marking a function `suspend` doesn't make it run on a background thread!
 *   You still need withContext(Dispatchers.IO) for blocking operations.
 * - Suspend is a compile-time concept: at runtime, an extra Continuation
 *   parameter is added by the compiler.
 *
 * WHAT THE COMPILER DOES:
 *
 *   // You write:
 *   suspend fun fetchUser(): User
 *
 *   // Compiler generates (simplified):
 *   fun fetchUser(continuation: Continuation<User>): Any?
 *   // Returns COROUTINE_SUSPENDED if it needs to pause
 *   // Returns the actual result if it completes immediately
 *
 * The state machine generated for each suspend function tracks which
 * suspension point the function is currently at, allowing it to resume
 * from exactly where it left off.
 *
 * BEST PRACTICE — Main Safety:
 * A well-written suspend function should be safe to call from any
 * dispatcher (including Main). The function itself should switch to
 * the appropriate dispatcher internally using withContext.
 *
 *   // GOOD — main-safe
 *   suspend fun fetchUser(): User = withContext(Dispatchers.IO) {
 *       api.getUser() // blocking call wrapped in IO
 *   }
 *
 *   // BAD — caller must know to use IO
 *   suspend fun fetchUser(): User {
 *       return api.getUser() // blocks whatever thread calls this!
 *   }
 */
suspend fun demonstrateSuspendFunctions() {
    println("=== 7. Suspend Functions ===")

    // Calling suspend functions sequentially
    val user = fetchUserFromNetwork()
    println("  Fetched user: $user")

    val profile = fetchProfileFromDb(user)
    println("  Fetched profile: $profile")

    // Main-safe suspend function example
    val processedData = processDataMainSafe("raw input")
    println("  Processed: $processedData\n")
}

/** Simulates a network call — main-safe because it uses withContext(IO) */
private suspend fun fetchUserFromNetwork(): String = withContext(Dispatchers.IO) {
    delay(100) // simulate network latency
    "User_42"
}

/** Simulates a database query — main-safe */
private suspend fun fetchProfileFromDb(userId: String): String = withContext(Dispatchers.IO) {
    delay(50) // simulate DB read
    "Profile(name=John, id=$userId)"
}

/** Simulates CPU-heavy work — main-safe because it uses withContext(Default) */
private suspend fun processDataMainSafe(input: String): String = withContext(Dispatchers.Default) {
    // Simulate heavy computation
    delay(50)
    input.uppercase() + "_PROCESSED"
}

// =====================================================
// 8. PRACTICAL PATTERNS
// =====================================================

/**
 * SEQUENTIAL vs CONCURRENT EXECUTION:
 *
 * Sequential: Total time = sum of all durations
 *   ──[Task A: 300ms]──[Task B: 200ms]──  = 500ms total
 *
 * Concurrent: Total time = max of all durations
 *   ──[Task A: 300ms]──────────
 *   ──[Task B: 200ms]────      = 300ms total (both run at once)
 *
 * Use sequential when tasks depend on each other (B needs A's result).
 * Use concurrent when tasks are independent (fetch user AND posts).
 */
suspend fun demonstratePracticalPatterns() {
    println("=== 8. Practical Patterns ===")

    // --- Sequential execution ---
    println("  --- Sequential execution ---")
    val sequentialTime = measureTimeMillis {
        val a = taskA()
        val b = taskB()
        println("  Sequential results: a=$a, b=$b")
    }
    println("  Sequential time: ${sequentialTime}ms (sum of both delays)\n")

    // --- Concurrent execution with async ---
    println("  --- Concurrent execution ---")
    coroutineScope {
        val concurrentTime = measureTimeMillis {
            val deferredA = async { taskA() }
            val deferredB = async { taskB() }

            // Both are running concurrently. await() just gets results.
            val a = deferredA.await()
            val b = deferredB.await()
            println("  Concurrent results: a=$a, b=$b")
        }
        println("  Concurrent time: ${concurrentTime}ms (max of both delays)\n")
    }

    // --- Parallel decomposition pattern ---
    println("  --- Parallel decomposition ---")
    val dashboardData = loadDashboard()
    println("  Dashboard: $dashboardData\n")

    // --- withContext for thread switching ---
    println("  --- withContext for thread switching ---")
    coroutineScope {
        println("  Start on: ${Thread.currentThread().name}")

        val fetchedData = withContext(Dispatchers.IO) {
            println("  Fetching on: ${Thread.currentThread().name}")
            delay(50)
            "network response"
        }

        // For Android, the next line would be back on Main thread
        println("  Back on: ${Thread.currentThread().name}, data=$fetchedData")

        val computed = withContext(Dispatchers.Default) {
            println("  Computing on: ${Thread.currentThread().name}")
            fetchedData.uppercase()
        }

        println("  Final result: $computed\n")
    }

    // --- ViewModel scope pattern (conceptual) ---
    println("  --- ViewModel scope pattern (conceptual) ---")
    println("  // In a ViewModel:")
    println("  // val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)")
    println("  // fun loadData() = viewModelScope.launch {")
    println("  //     val data = withContext(Dispatchers.IO) { repository.fetch() }")
    println("  //     _uiState.value = UiState.Success(data)")
    println("  // }")
    println("  // override fun onCleared() { viewModelScope.cancel() }")
    println("  // See CoroutineExceptionHandling.kt for error handling patterns\n")
}

/** Simulates a slow task — 300ms */
private suspend fun taskA(): String {
    delay(300)
    return "ResultA"
}

/** Simulates another slow task — 200ms */
private suspend fun taskB(): String {
    delay(200)
    return "ResultB"
}

/**
 * Parallel decomposition: launch multiple independent fetches concurrently,
 * then combine the results. Uses coroutineScope to ensure structured concurrency.
 */
private suspend fun loadDashboard(): String = coroutineScope {
    val userDeferred = async(Dispatchers.IO) {
        delay(150)
        "User:Alice"
    }
    val postsDeferred = async(Dispatchers.IO) {
        delay(100)
        "Posts:[1,2,3]"
    }
    val settingsDeferred = async(Dispatchers.IO) {
        delay(80)
        "Settings:dark_mode"
    }

    // All three run concurrently, total time ~150ms (not 330ms)
    val user = userDeferred.await()
    val posts = postsDeferred.await()
    val settings = settingsDeferred.await()

    "$user | $posts | $settings"
}

// =====================================================
// 9. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * COROUTINES BASICS CHEAT SHEET:
 *
 * ┌─────────────────────┬──────────────────────────────────────────────────┐
 * │ Concept             │ Key Point                                        │
 * ├─────────────────────┼──────────────────────────────────────────────────┤
 * │ Coroutine           │ Lightweight, suspendable computation             │
 * │ suspend             │ Function can pause without blocking thread       │
 * │ launch              │ Fire-and-forget, returns Job                     │
 * │ async/await         │ Returns Deferred<T>, use for results             │
 * │ runBlocking         │ Bridges blocking world, blocks thread            │
 * │ Dispatchers.Main    │ UI thread (Android)                              │
 * │ Dispatchers.IO      │ Network, disk, DB (64+ threads)                  │
 * │ Dispatchers.Default │ CPU work (core count threads)                    │
 * │ withContext          │ Switch dispatcher without new coroutine          │
 * │ coroutineScope      │ Sub-scope, waits for children, propagates errors │
 * │ CoroutineScope      │ Standalone scope (ViewModel, Service)            │
 * │ GlobalScope         │ Avoid! No lifecycle, leaks memory                │
 * │ Job                 │ Handle to a coroutine's lifecycle                 │
 * │ job.join()          │ Suspend until job completes                      │
 * │ job.cancel()        │ Request cooperative cancellation                 │
 * │ isActive            │ Check cancellation in loops                      │
 * │ ensureActive()      │ Throw if cancelled                               │
 * │ yield()             │ Check cancellation + fairness                     │
 * │ withTimeout         │ Throws on timeout                                │
 * │ withTimeoutOrNull   │ Returns null on timeout                          │
 * │ NonCancellable      │ Allow suspend in finally block of cancelled job  │
 * └─────────────────────┴──────────────────────────────────────────────────┘
 *
 * INTERVIEW QUESTIONS & ANSWERS:
 *
 * Q: "What is a coroutine?"
 * A: A coroutine is a lightweight, suspendable unit of work. Unlike threads,
 *    coroutines are not mapped 1:1 to OS threads — thousands can share a small
 *    thread pool. They can suspend execution without blocking the underlying
 *    thread, allowing efficient concurrent programming.
 *
 * Q: "What does the suspend keyword do?"
 * A: It marks a function as suspendable — it can pause and resume without
 *    blocking. The compiler transforms it into a state machine with a
 *    Continuation parameter. It can only be called from a coroutine or
 *    another suspend function.
 *
 * Q: "launch vs async — when do you use each?"
 * A: Use launch for fire-and-forget work (side effects, UI updates).
 *    Use async when you need a return value — it returns Deferred<T>
 *    and you call await() to get the result.
 *
 * Q: "What is structured concurrency?"
 * A: A design principle where coroutines form a parent-child tree.
 *    Parents wait for children, cancellation propagates downward,
 *    and failures propagate upward. This prevents leaks and ensures
 *    all work is accounted for.
 *
 * Q: "Why is GlobalScope bad?"
 * A: GlobalScope has no parent, so there is no structured concurrency.
 *    Coroutines launched in it live until they complete or the process
 *    dies — they won't be cancelled when a ViewModel or Activity is
 *    destroyed, leading to memory leaks and wasted work.
 *
 * Q: "How does cancellation work in coroutines?"
 * A: Cancellation is cooperative. Calling cancel() sets a flag but doesn't
 *    force stop. The coroutine must check via isActive, ensureActive(), or
 *    yield(). All standard kotlinx.coroutines suspend functions check
 *    automatically. CancellationException is the mechanism — never swallow it.
 *
 * Q: "What is the difference between Dispatchers.IO and Dispatchers.Default?"
 * A: Default is for CPU-intensive work (backed by core-count threads).
 *    IO is for blocking I/O operations (backed by 64+ threads). IO has
 *    more threads because blocking operations spend most time waiting,
 *    while CPU work actively uses the CPU.
 *
 * Q: "What does withContext do?"
 * A: It switches the coroutine's dispatcher without creating a new coroutine.
 *    It suspends, runs the block on the specified dispatcher, and resumes
 *    on the original dispatcher. It is the idiomatic way to switch threads
 *    inside a suspend function.
 *
 * Q: "How do you make a suspend function main-safe?"
 * A: Wrap the body with withContext(Dispatchers.IO) or withContext(Dispatchers.Default)
 *    as appropriate. The caller should never need to worry about which
 *    dispatcher to use — the function handles it internally.
 *
 * Q: "What happens under the hood when you mark a function suspend?"
 * A: The compiler adds a hidden Continuation parameter and transforms the
 *    function body into a state machine. Each suspension point becomes a
 *    state. The function returns COROUTINE_SUSPENDED when it suspends,
 *    and the Continuation resumes it from the correct state later.
 *
 * For exception handling interview questions, see CoroutineExceptionHandling.kt
 */

// =====================================================
// MAIN — Run All Demos
// =====================================================

fun main() = runBlocking {
    demonstrateWhatAreCoroutines()
    println()
    demonstrateLaunch()
    demonstrateAsync()
    demonstrateRunBlocking()
    demonstrateDispatchers()
    demonstrateStructuredConcurrency()
    demonstrateJobLifecycle()
    demonstrateCancellation()
    demonstrateSuspendFunctions()
    demonstratePracticalPatterns()

    println("=====================================================")
    println("All demos complete! Review the code and comments for")
    println("a comprehensive understanding of coroutine basics.")
    println("For exception handling, see CoroutineExceptionHandling.kt")
    println("=====================================================")
}
