@file:OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)

package com.karas.trysome.learning.coroutines

import kotlinx.coroutines.*
import kotlinx.coroutines.channels.*
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicInteger

/**
 * =====================================================
 * COROUTINES ADVANCED — Deep Dive & Interview Guide
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Senior Android interviews go beyond basics — they probe your understanding of
 * coroutine internals, CoroutineContext mechanics, Channels, Mutex, race conditions,
 * and the select expression. This file covers the most-asked advanced topics
 * that are NOT covered in the other coroutine files.
 *
 * WHAT YOU'LL LEARN:
 * - How coroutines actually work (CPS / state machine transformation)
 * - CoroutineContext: what it is, element combination, inheritance
 * - launch vs async error handling — side by side with the common misconception
 * - Child failure and sibling cancellation mechanics
 * - Cooperative cancellation patterns for CPU-bound work
 * - Why synchronized deadlocks coroutines; Mutex as the fix
 * - Race conditions: what they are and 4 prevention strategies
 * - Channels: types, buffering, producer-consumer pattern
 * - select expression: racing multiple suspending operations
 * - 15+ interview Q&A covering all of the above
 *
 * PREREQUISITES:
 * - CoroutinesBasics.kt (builders, dispatchers, structured concurrency)
 * - CoroutineExceptionHandling.kt (cascade cancellation, SupervisorJob, CEH)
 *
 * COMPLEMENTS:
 * - FlowGuide.kt (cold/hot flows, operators, StateFlow, SharedFlow)
 * - CoroutinesTesting.kt (runTest, TestDispatcher, virtual time)
 */

// =====================================================
// 1. COROUTINE DEFINITION DEEP DIVE
// =====================================================

/**
 * WHAT IS A COROUTINE?
 * A coroutine is a lightweight, suspendable computation. It is NOT a thread.
 * It's an instance of a computation that can suspend at certain points,
 * freeing the underlying thread, and resume later (possibly on a different thread).
 *
 * HOW IT WORKS INTERNALLY — CPS (Continuation-Passing Style):
 * The Kotlin compiler transforms every `suspend` function into a state machine.
 * Each suspension point becomes a "label" (state). The function is rewritten
 * to accept an extra parameter: `Continuation<T>`, which is the callback
 * used to resume execution.
 *
 *   SOURCE CODE:                       COMPILER OUTPUT (simplified):
 *   ──────────────────                 ──────────────────────────────
 *   suspend fun fetch() {              fun fetch(cont: Continuation) {
 *     val a = apiCall1()      ──►        when (cont.label) {
 *     val b = apiCall2(a)                  0 -> { cont.label = 1; apiCall1(cont) }
 *     return a + b                         1 -> { cont.label = 2; apiCall2(cont) }
 *   }                                      2 -> { return cont.result }
 *                                        }
 *                                      }
 *
 * KEY DIFFERENCES FROM THREADS:
 * ┌────────────────────┬──────────────────────┬─────────────────────────┐
 * │ Aspect             │ Thread               │ Coroutine               │
 * ├────────────────────┼──────────────────────┼─────────────────────────┤
 * │ Managed by         │ OS scheduler         │ Coroutine dispatcher    │
 * │ Stack              │ Own stack (~1 MB)    │ Stackless (heap object) │
 * │ Suspension         │ Blocks the thread    │ Frees the thread        │
 * │ Scheduling         │ Preemptive           │ Cooperative             │
 * │ Cost to create     │ Expensive (~1 ms)    │ Cheap (~few objects)    │
 * │ Limit              │ ~1000s per process   │ 100,000+ easily         │
 * └────────────────────┴──────────────────────┴─────────────────────────┘
 */
fun demonstrateCoroutineInternals() = runBlocking {
    println("--- Coroutine Internals: CPS / State Machine ---")

    // This suspend function has 2 suspension points (the delays).
    // The compiler turns it into a state machine with 3 states.
    suspend fun twoStepWork(): String {
        println("  State 0: starting work")
        delay(50)   // suspension point 1 → state 0 → state 1
        println("  State 1: first step done, resuming on ${Thread.currentThread().name}")
        delay(50)   // suspension point 2 → state 1 → state 2
        println("  State 2: second step done, resuming on ${Thread.currentThread().name}")
        return "completed"
    }

    val result = twoStepWork()
    println("  Result: $result")
    println("  Note: each 'delay' is a suspension point. The compiler generates a")
    println("  switch/when block with labels 0, 1, 2 — this IS the state machine.")
}

// =====================================================
// 2. COROUTINE CONTEXT
// =====================================================

/**
 * CoroutineContext is an indexed set of Element instances.
 * Think of it as a Map<Key, Element> with a special `+` operator.
 *
 * ELEMENTS IT CAN HOLD:
 * ┌─────────────────────┬────────────────────────────────────────┐
 * │ Element             │ Purpose                                │
 * ├─────────────────────┼────────────────────────────────────────┤
 * │ Job                 │ Lifecycle, cancellation, parent-child  │
 * │ CoroutineDispatcher │ Which thread(s) to run on              │
 * │ CoroutineName       │ Debug name (shows in thread dumps)     │
 * │ CoroutineException- │ Last-resort handler for uncaught       │
 * │   Handler           │   exceptions (root scope only)         │
 * └─────────────────────┴────────────────────────────────────────┘
 *
 * COMBINING CONTEXTS WITH `+`:
 *   val ctx = Dispatchers.IO + CoroutineName("fetch") + SupervisorJob()
 *
 * The `+` operator merges elements. If both sides have the same key,
 * the RIGHT side wins:
 *   Dispatchers.IO + Dispatchers.Main  →  result uses Dispatchers.Main
 *
 * CONTEXT INHERITANCE:
 *   Parent context  =  parent's context + child's explicit overrides
 *   BUT: child always gets a NEW Job (child of parent's Job)
 *
 *   parentScope (IO + Job_A + CoroutineName("parent"))
 *     └── launch(Dispatchers.Default) { ... }
 *           → child context = Default + Job_B(parent=Job_A) + CoroutineName("parent")
 *           (Dispatcher overridden, Job is new child, Name inherited)
 */
fun demonstrateCoroutineContext() = runBlocking {
    println("--- CoroutineContext Exploration ---")

    // 1. Inspecting current context elements
    println("  Current context: $coroutineContext")
    println("  Job: ${coroutineContext[Job]}")
    println("  Dispatcher: ${coroutineContext[CoroutineDispatcher]}")

    // 2. Combining contexts with +
    val customContext = Dispatchers.Default + CoroutineName("myCoroutine")
    launch(customContext) {
        println("  Inside custom context:")
        println("    Name: ${coroutineContext[CoroutineName]}")
        println("    Running on: ${Thread.currentThread().name}")
    }.join()

    // 3. Context inheritance — child inherits parent's name but overrides dispatcher
    val parentContext = Dispatchers.IO + CoroutineName("parent")
    val parentJob = CoroutineScope(parentContext).launch parentLaunch@{
        println("  Parent: name=${coroutineContext[CoroutineName]}, thread=${Thread.currentThread().name}")

        // Child inherits CoroutineName("parent") but overrides to Dispatchers.Default
        launch(Dispatchers.Default) {
            println("  Child: name=${coroutineContext[CoroutineName]}, thread=${Thread.currentThread().name}")
            println("  Child's Job parent is Parent's Job: ${coroutineContext[Job]?.parent == this@parentLaunch.coroutineContext[Job]}")
        }.join()
    }
    parentJob.join()

    // 4. Right-side wins on conflict
    val ctx1 = CoroutineName("first") + CoroutineName("second")
    println("  Right-side wins: ${ctx1[CoroutineName]}")  // "second"
}

// =====================================================
// 3. STARTING COROUTINES & ERROR HANDLING:
//    launch vs async — SIDE BY SIDE
// =====================================================

/**
 * ┌─────────────────┬───────────────────────────┬───────────────────────────┐
 * │                 │ launch                    │ async                     │
 * ├─────────────────┼───────────────────────────┼───────────────────────────┤
 * │ Returns         │ Job (no result)           │ Deferred<T> (has result)  │
 * │ Use case        │ Fire-and-forget           │ Compute & return value    │
 * │ Exception       │ Propagates UP to parent   │ Stored in Deferred, BUT   │
 * │                 │ immediately               │ ALSO propagates to parent │
 * │ When crashes    │ Scope is cancelled        │ Scope is cancelled too!   │
 * └─────────────────┴───────────────────────────┴───────────────────────────┘
 *
 * COMMON MISCONCEPTION:
 *   "async swallows exceptions until you call await()"
 *   WRONG! async still propagates the exception to its parent scope.
 *   The only difference: the exception is ALSO stored in the Deferred.
 *
 *   launch {                          async {
 *     throw Error("boom")              throw Error("boom")
 *   }                                 }
 *   // Parent cancelled                // Parent ALSO cancelled!
 *   // immediately                     // .await() would throw too,
 *                                      // but scope is already dead
 *
 * See CoroutineExceptionHandling.kt for SupervisorJob/CEH solutions.
 */
fun demonstrateLaunchVsAsyncErrors() = runBlocking {
    println("--- launch vs async Error Handling ---")

    // LAUNCH: exception propagates immediately
    println("\n  1) launch — exception propagates immediately:")
    try {
        coroutineScope {
            launch {
                delay(50)
                throw RuntimeException("launch failed!")
            }
            launch {
                delay(200)
                println("  This sibling will be CANCELLED before printing")
            }
        }
    } catch (e: RuntimeException) {
        println("  Caught from launch: ${e.message}")
        println("  Both children and the scope are cancelled.")
    }

    // ASYNC: exception ALSO propagates to parent (common misconception!)
    println("\n  2) async — exception propagates to parent TOO:")
    try {
        coroutineScope {
            val deferred = async {
                delay(50)
                throw RuntimeException("async failed!")
            }
            launch {
                delay(200)
                println("  This sibling is ALSO cancelled (async crashed the scope)")
            }
            // We never even call deferred.await() — scope is already cancelled!
        }
    } catch (e: RuntimeException) {
        println("  Caught from async: ${e.message}")
        println("  Scope cancelled even without calling .await()!")
    }

    // ASYNC with supervisorScope: exception contained, thrown at await()
    println("\n  3) async + supervisorScope — exception deferred to .await():")
    supervisorScope {
        val deferred = async {
            delay(50)
            throw RuntimeException("async in supervisor failed!")
        }
        launch {
            delay(100)
            println("  Sibling is NOT cancelled (supervisor isolates failures)")
        }
        try {
            deferred.await()
        } catch (e: RuntimeException) {
            println("  Caught at .await(): ${e.message}")
        }
    }
}

// =====================================================
// 4. CHILD FAILURE & SIBLING CANCELLATION
// =====================================================

/**
 * DEFAULT BEHAVIOR (structured concurrency with regular Job):
 *
 *   Parent Scope (Job)
 *     ├── Child A (launch) ──► throws exception
 *     ├── Child B (launch) ──► CANCELLED by parent
 *     └── Child C (launch) ──► CANCELLED by parent
 *
 *   A fails → Parent receives exception → Parent cancels B & C → Parent fails
 *
 * WITH SupervisorJob (see CoroutineExceptionHandling.kt for full details):
 *
 *   Parent Scope (SupervisorJob)
 *     ├── Child A (launch) ──► throws exception (fails alone)
 *     ├── Child B (launch) ──► continues running ✓
 *     └── Child C (launch) ──► continues running ✓
 */
fun demonstrateChildFailureSiblings() = runBlocking {
    println("--- Child Failure & Sibling Cancellation ---")

    // Default: one child failure cancels all siblings
    println("\n  1) Regular Job — one failure cancels all:")
    try {
        coroutineScope {
            launch {
                println("    Child A: starting")
                delay(100)
                println("    Child A: throwing exception!")
                throw RuntimeException("Child A crashed")
            }
            launch {
                println("    Child B: starting")
                delay(200)
                // This line never executes — B is cancelled when A fails
                println("    Child B: finished (you won't see this)")
            }
            launch {
                println("    Child C: starting")
                delay(200)
                println("    Child C: finished (you won't see this)")
            }
        }
    } catch (e: RuntimeException) {
        println("    Scope failed: ${e.message}")
        println("    Children B and C were cancelled by the parent.\n")
    }

    // SupervisorJob: siblings survive
    println("  2) supervisorScope — siblings survive:")
    supervisorScope {
        launch {
            println("    Child A: starting")
            delay(100)
            println("    Child A: throwing exception!")
            throw RuntimeException("Child A crashed")
        }
        launch {
            println("    Child B: starting")
            delay(200)
            println("    Child B: finished! (survived because supervisor)")
        }
    }
    // Cross-ref: see CoroutineExceptionHandling.kt for SupervisorJob patterns
}

// =====================================================
// 5. CANCELLATION & COOPERATIVE TASKS
// =====================================================

/**
 * CANCELLATION IS COOPERATIVE:
 *   job.cancel() merely sets a flag (isActive = false).
 *   The coroutine must CHECK this flag to actually stop.
 *
 * ALL kotlinx.coroutines suspend functions (delay, yield, withContext)
 * check for cancellation automatically. But CPU-bound loops do NOT.
 *
 * THREE PATTERNS FOR COOPERATIVE CANCELLATION:
 *
 *   1. isActive check      — manual check in a loop
 *   2. ensureActive()      — throws CancellationException if cancelled
 *   3. yield()             — checks cancellation AND yields to other coroutines
 *
 * CANCELLATION TIMELINE:
 *   ──[running]──►cancel()──[cancelling]──►finally{}──[cancelled]
 *                     │
 *                     └─ isActive = false
 *                        isCancelled = true
 *                        suspend calls throw CancellationException
 */
fun demonstrateCooperativeCancellation() = runBlocking {
    println("--- Cooperative Cancellation ---")

    // BAD: Non-cooperative CPU-bound work ignores cancellation
    println("\n  1) Non-cooperative (ignores cancel):")
    val badJob = launch(Dispatchers.Default) {
        var i = 0
        val startTime = System.currentTimeMillis()
        while (i < 5) { // No cancellation check!
            if (System.currentTimeMillis() - startTime >= i * 100) {
                println("    Non-cooperative: step $i")
                i++
            }
        }
    }
    delay(250)
    println("    Cancelling non-cooperative job...")
    badJob.cancel()
    badJob.join()
    println("    Job finished — it kept running despite cancel!")

    // GOOD: Using isActive
    println("\n  2) Cooperative with isActive:")
    val goodJob1 = launch(Dispatchers.Default) {
        var i = 0
        while (isActive && i < 10) {  // Checks cancellation each iteration
            println("    isActive: step $i")
            i++
            delay(100)
        }
        println("    isActive: loop ended (isActive=$isActive)")
    }
    delay(250)
    goodJob1.cancelAndJoin()
    println("    Stopped cleanly with isActive")

    // GOOD: Using ensureActive()
    println("\n  3) Cooperative with ensureActive():")
    val goodJob2 = launch(Dispatchers.Default) {
        repeat(10) { i ->
            ensureActive()  // Throws CancellationException if cancelled
            println("    ensureActive: step $i")
            delay(100)
        }
    }
    delay(250)
    goodJob2.cancelAndJoin()
    println("    Stopped cleanly with ensureActive()")

    // withTimeout — automatic cancellation after deadline
    println("\n  4) withTimeout / withTimeoutOrNull:")
    val resultOrNull = withTimeoutOrNull(250) {
        repeat(10) { i ->
            println("    withTimeout: step $i")
            delay(100)
        }
        "done"
    }
    println("    withTimeoutOrNull result: $resultOrNull (null = timed out)")

    // NonCancellable — for cleanup in finally blocks
    println("\n  5) NonCancellable for cleanup:")
    val cleanupJob = launch {
        try {
            repeat(10) { i ->
                println("    Working: step $i")
                delay(100)
            }
        } finally {
            // We're in a cancelled coroutine — suspend calls would throw.
            // Use NonCancellable to allow cleanup suspend operations.
            withContext(NonCancellable) {
                println("    Cleanup: saving state (suspend calls work here)")
                delay(100)  // This works despite cancellation!
                println("    Cleanup: done")
            }
        }
    }
    delay(250)
    cleanupJob.cancelAndJoin()
    println("    Job cancelled, cleanup completed")
}

// =====================================================
// 6. WHY SYNCHRONIZED IS BAD IN COROUTINES
// =====================================================

/**
 * PROBLEM: synchronized blocks the THREAD, not the coroutine.
 * Coroutines share threads via dispatchers. If coroutine A holds a
 * synchronized lock on Thread-1, and coroutine B needs the same lock
 * on the SAME Thread-1 → DEADLOCK.
 *
 * SYNCHRONIZED DEADLOCK SCENARIO:
 *
 *   Thread-1 (from Dispatchers.Default):
 *   ┌─────────────────────────────────────────────┐
 *   │ Coroutine A: synchronized(lock) {           │
 *   │   delay(100)   // suspends, but lock held!  │
 *   │   ...                                        │
 *   │ }                                            │
 *   │                                              │
 *   │ Coroutine B dispatched here too:             │
 *   │   synchronized(lock) { // BLOCKS Thread-1!! │
 *   │     ...               // Thread can't run A │
 *   │   }                   // A can't resume     │
 *   └─────────────────────────────────────────────┘
 *   → Thread is blocked, A can't resume → DEADLOCK
 *
 * ALSO: synchronized cannot span suspension points.
 *   synchronized(lock) {
 *     val data = apiCall()    // suspends → may resume on DIFFERENT thread
 *     process(data)           // lock was on original thread, not this one!
 *   }
 *   // The lock is effectively useless across suspend calls.
 *
 * SOLUTION: Mutex from kotlinx.coroutines.sync
 *   - Suspends instead of blocking (frees the thread)
 *   - Safe across suspension points
 *   - Works correctly with coroutine dispatchers
 */
fun demonstrateMutexVsSynchronized() = runBlocking {
    println("--- Mutex vs synchronized ---")

    // Demonstrate Mutex for safe coroutine mutual exclusion
    val mutex = Mutex()
    var sharedCounter = 0

    println("\n  1) Mutex — safe coroutine locking:")
    val jobs = List(100) {
        launch(Dispatchers.Default) {
            repeat(100) {
                mutex.withLock {
                    sharedCounter++
                }
            }
        }
    }
    jobs.forEach { it.join() }
    println("    Counter with Mutex: $sharedCounter (expected: 10000)")

    // Reset for comparison
    sharedCounter = 0

    // Demonstrate why synchronized is problematic with coroutines
    println("\n  2) Why synchronized is bad (conceptual):")
    println("    - synchronized blocks the THREAD, not just the coroutine")
    println("    - Other coroutines on that thread can't run")
    println("    - Cannot safely use across suspension points")
    println("    - Can cause deadlocks when coroutines share thread pools")

    println("\n  3) Mutex properties:")
    println("    - mutex.withLock { } — suspends if locked (doesn't block thread)")
    println("    - Safe across suspension points")
    println("    - Non-reentrant (same coroutine calling withLock twice → deadlock!)")
    println("    - For reentrant needs, use single-thread confinement instead")
}

// =====================================================
// 7. RACE CONDITIONS & PREVENTION
// =====================================================

/**
 * RACE CONDITION: When multiple coroutines access shared mutable state
 * concurrently, and the outcome depends on the order of execution.
 *
 * CLASSIC EXAMPLE — Lost updates:
 *   var counter = 0
 *   launch { counter++ }   // Read 0, increment, write 1
 *   launch { counter++ }   // Read 0 (before first writes!), increment, write 1
 *   // Expected: 2, Actual: 1  ← LOST UPDATE
 *
 * PREVENTION STRATEGIES:
 * ┌─────────────────────────┬──────────────────────────────────────┐
 * │ Strategy                │ When to use                          │
 * ├─────────────────────────┼──────────────────────────────────────┤
 * │ 1. Mutex                │ Protect complex shared state         │
 * │ 2. AtomicInteger/etc    │ Simple counters, flags (lock-free)   │
 * │ 3. Thread confinement   │ All access on one thread/dispatcher  │
 * │ 4. Actor pattern        │ Encapsulate state behind a channel   │
 * └─────────────────────────┴──────────────────────────────────────┘
 */
fun demonstrateRaceConditions() = runBlocking {
    println("--- Race Conditions & Prevention ---")

    val iterations = 100
    val coroutines = 100

    // BROKEN: Race condition with plain variable
    println("\n  1) Race condition (broken):")
    var unsafeCounter = 0
    val unsafeJobs = List(coroutines) {
        launch(Dispatchers.Default) {
            repeat(iterations) {
                unsafeCounter++  // NOT thread-safe!
            }
        }
    }
    unsafeJobs.forEach { it.join() }
    println("    Unsafe counter: $unsafeCounter (expected: ${coroutines * iterations}, likely less)")

    // FIX 1: Mutex
    println("\n  2) Fix with Mutex:")
    var mutexCounter = 0
    val mutex = Mutex()
    val mutexJobs = List(coroutines) {
        launch(Dispatchers.Default) {
            repeat(iterations) {
                mutex.withLock { mutexCounter++ }
            }
        }
    }
    mutexJobs.forEach { it.join() }
    println("    Mutex counter: $mutexCounter (expected: ${coroutines * iterations})")

    // FIX 2: AtomicInteger (lock-free, best for simple counters)
    println("\n  3) Fix with AtomicInteger:")
    val atomicCounter = AtomicInteger(0)
    val atomicJobs = List(coroutines) {
        launch(Dispatchers.Default) {
            repeat(iterations) {
                atomicCounter.incrementAndGet()
            }
        }
    }
    atomicJobs.forEach { it.join() }
    println("    Atomic counter: ${atomicCounter.get()} (expected: ${coroutines * iterations})")

    // FIX 3: Thread confinement (all access on single thread)
    println("\n  4) Fix with thread confinement:")
    var confinedCounter = 0
    val singleThread = newSingleThreadContext("CounterThread")
    val confinedJobs = List(coroutines) {
        launch {
            repeat(iterations) {
                withContext(singleThread) {
                    confinedCounter++
                }
            }
        }
    }
    confinedJobs.forEach { it.join() }
    singleThread.close()
    println("    Confined counter: $confinedCounter (expected: ${coroutines * iterations})")

    // FIX 4: Actor pattern (encapsulate state behind a channel)
    println("\n  5) Fix with Actor pattern:")
    demonstrateActorPattern()
}

/**
 * ACTOR PATTERN: Encapsulate mutable state behind a Channel.
 * Only one coroutine processes messages — no shared mutable state.
 *
 *   ┌──────────┐  send()  ┌─────────────────────┐
 *   │Coroutine │ ────────►│     Channel          │
 *   │    A     │          │  (message queue)     │
 *   └──────────┘          └──────────┬───────────┘
 *   ┌──────────┐  send()             │ receive()
 *   │Coroutine │ ────────►           ▼
 *   │    B     │          ┌─────────────────────┐
 *   └──────────┘          │   Actor coroutine   │
 *                         │  (owns the state)   │
 *                         │  counter++           │
 *                         └─────────────────────┘
 */
// Message types for the counter actor
private sealed class CounterMsg
private object Increment : CounterMsg()
private class GetCount(val response: CompletableDeferred<Int>) : CounterMsg()

private fun CoroutineScope.counterActor() = produce<CounterMsg>(capacity = Channel.UNLIMITED) {
    // This won't work as intended with produce — we use a Channel + launch instead
}

private suspend fun demonstrateActorPattern() = coroutineScope {
    val channel = Channel<CounterMsg>(Channel.UNLIMITED)
    var counter = 0

    // Actor: single coroutine that owns the mutable state
    val actor = launch {
        for (msg in channel) {
            when (msg) {
                is Increment -> counter++
                is GetCount -> msg.response.complete(counter)
            }
        }
    }

    // Many coroutines send messages — no direct state access
    val jobs = List(100) {
        launch {
            repeat(100) {
                channel.send(Increment)
            }
        }
    }
    jobs.forEach { it.join() }

    // Read the final count
    val response = CompletableDeferred<Int>()
    channel.send(GetCount(response))
    println("    Actor counter: ${response.await()} (expected: 10000)")

    channel.close()
    actor.join()
}

// =====================================================
// 8. CHANNELS
// =====================================================

/**
 * CHANNELS: Communication primitive between coroutines.
 * Like a BlockingQueue, but suspending instead of blocking.
 *
 * CHANNEL TYPES:
 * ┌───────────────────┬────────┬──────────────────────────────────────────┐
 * │ Type              │ Buffer │ Behavior                                 │
 * ├───────────────────┼────────┼──────────────────────────────────────────┤
 * │ RENDEZVOUS (0)    │ 0      │ Sender suspends until receiver is ready  │
 * │ BUFFERED (64)     │ 64     │ Sender suspends when buffer is full      │
 * │ CONFLATED         │ 1*     │ Keeps only latest value, never suspends  │
 * │ UNLIMITED         │ ∞      │ Never suspends sender (OOM risk!)        │
 * └───────────────────┴────────┴──────────────────────────────────────────┘
 * * Conflated overwrites the single buffered element
 *
 * CHANNEL vs FLOW:
 * ┌─────────────────┬───────────────────────┬─────────────────────────┐
 * │ Aspect          │ Channel               │ Flow                    │
 * ├─────────────────┼───────────────────────┼─────────────────────────┤
 * │ Nature          │ Hot (eager)           │ Cold (lazy)             │
 * │ Consumers       │ Single (fan-out)      │ Multiple (each gets all)│
 * │ Backpressure    │ Suspend on full       │ Operators (buffer, etc) │
 * │ Use case        │ Coroutine-to-coroutine│ Reactive data streams   │
 * │ Lifecycle       │ Must close manually   │ Auto-completes          │
 * └─────────────────┴───────────────────────┴─────────────────────────┘
 */
fun demonstrateChannels() = runBlocking {
    println("--- Channels ---")

    // 1. Rendezvous channel (default, no buffer)
    println("\n  1) Rendezvous channel (capacity=0):")
    val rendezvous = Channel<Int>()
    launch {
        for (i in 1..3) {
            println("    Sending $i...")
            rendezvous.send(i)
            println("    Sent $i (receiver was ready)")
        }
        rendezvous.close()
    }
    launch {
        for (value in rendezvous) {
            println("    Received $value")
            delay(200) // Slow consumer — sender waits
        }
    }.join()

    // 2. Buffered channel
    println("\n  2) Buffered channel (capacity=2):")
    val buffered = Channel<Int>(capacity = 2)
    launch {
        for (i in 1..5) {
            println("    Sending $i...")
            buffered.send(i)
            println("    Sent $i (buffer had space or receiver was ready)")
        }
        buffered.close()
    }
    launch {
        delay(500) // Delayed consumer — first 2 go into buffer
        for (value in buffered) {
            println("    Received $value")
        }
    }.join()

    // 3. Conflated channel (keeps only latest)
    println("\n  3) Conflated channel (keeps latest only):")
    val conflated = Channel<Int>(Channel.CONFLATED)
    launch {
        for (i in 1..5) {
            conflated.send(i)
            println("    Sent $i")
        }
        conflated.close()
    }.join()
    // Only the latest value(s) survive
    for (value in conflated) {
        println("    Received $value (earlier values were overwritten)")
    }

    // 4. produce { } — structured channel builder
    println("\n  4) produce { } builder:")
    val numbers = produce {
        for (i in 1..5) {
            send(i * i)
            delay(100)
        }
    }
    numbers.consumeEach { println("    Received: $it") }
    println("    Channel auto-closed when produce block finishes")
}

// =====================================================
// 9. SELECT EXPRESSION
// =====================================================

/**
 * SELECT: Race multiple suspending operations — first one wins.
 *
 *   select {
 *     channel1.onReceive { value -> "got from channel1: $value" }
 *     channel2.onReceive { value -> "got from channel2: $value" }
 *     deferred.onAwait { result -> "async finished: $result" }
 *   }
 *
 * USE CASES:
 *   - Timeout with fallback (race a task against a timer)
 *   - Racing multiple data sources (first response wins)
 *   - Selecting from multiple channels
 */
fun demonstrateSelectExpression() = runBlocking {
    println("--- select Expression ---")

    // 1. Racing two data sources — first wins
    println("\n  1) Racing two async operations:")
    val result = raceDataSources()
    println("    Winner: $result")

    // 2. Selecting from multiple channels
    println("\n  2) Selecting from multiple channels:")
    val channel1 = produce {
        delay(200)
        send("From channel 1")
    }
    val channel2 = produce {
        delay(100)
        send("From channel 2")
    }

    val winner = select {
        channel1.onReceive { it }
        channel2.onReceive { it }
    }
    println("    First channel: $winner")

    // Clean up remaining channel
    channel1.cancel()
    channel2.cancel()
}

private suspend fun raceDataSources(): String = coroutineScope {
    val fast = async {
        delay(100)
        "Fast source responded"
    }
    val slow = async {
        delay(500)
        "Slow source responded"
    }

    select {
        fast.onAwait { it }
        slow.onAwait { it }
    }.also {
        // Cancel the loser
        fast.cancel()
        slow.cancel()
    }
}

// =====================================================
// 10. COMPREHENSIVE INTERVIEW Q&A
// =====================================================

/**
 * ============================================================
 * TOP COROUTINE INTERVIEW QUESTIONS & ANSWERS
 * ============================================================
 *
 * ── FUNDAMENTALS ──────────────────────────────────────────
 *
 * Q1: Define a coroutine. How does it work?
 * A: A coroutine is a lightweight suspendable computation. The compiler
 *    transforms each suspend function into a state machine using CPS
 *    (Continuation-Passing Style). Each suspension point becomes a state.
 *    When suspended, it frees the thread; when resumed, the continuation
 *    callback moves it to the next state — possibly on a different thread.
 *
 * Q2: What is CoroutineContext? What elements does it hold?
 * A: CoroutineContext is an indexed set of elements carried by every coroutine.
 *    Key elements: Job (lifecycle/cancellation), CoroutineDispatcher (thread),
 *    CoroutineName (debug label), CoroutineExceptionHandler (uncaught errors).
 *    Combine with `+` operator; right side wins on key conflict.
 *
 * Q3: What's the difference between a coroutine and a thread?
 * A: Threads are OS-managed with their own stack (~1 MB), preemptively
 *    scheduled. Coroutines are stackless heap objects, cooperatively
 *    scheduled by dispatchers. You can run 100K coroutines on a few threads.
 *
 * ── BUILDERS & ERROR HANDLING ─────────────────────────────
 *
 * Q4: How do you start a coroutine? What are the main builders?
 * A: launch (fire-and-forget, returns Job), async (returns Deferred<T> with
 *    a result), runBlocking (bridges blocking and suspending worlds).
 *    coroutineScope and supervisorScope are scoping functions, not builders.
 *
 * Q5: Compare error handling in launch vs async.
 * A: Both propagate exceptions to their parent scope. The difference:
 *    launch propagates immediately. async stores the exception in Deferred
 *    AND propagates to parent. Common misconception: "async defers errors
 *    until await()" — wrong, it still cancels the scope.
 *
 * Q6: If a child coroutine fails inside a launch block, what happens to siblings?
 * A: With regular Job: parent cancels ALL other children (structured concurrency
 *    guarantees "all or nothing"). With SupervisorJob/supervisorScope: siblings
 *    continue running; only the failed child is cancelled.
 *
 * ── CANCELLATION ──────────────────────────────────────────
 *
 * Q7: How do you cancel a coroutine?
 * A: Call job.cancel(). This sets isActive=false and isCancelled=true.
 *    All suspending functions (delay, withContext) check this flag and
 *    throw CancellationException. Cancellation is cooperative.
 *
 * Q8: What must you do for long-running CPU tasks to respect cancellation?
 * A: CPU loops don't hit suspension points, so they ignore cancellation.
 *    Use one of: (1) check `isActive` in your loop, (2) call `ensureActive()`
 *    which throws CancellationException if cancelled, (3) call `yield()`
 *    which also gives other coroutines a chance to run.
 *
 * Q9: Should you catch CancellationException?
 * A: No! Always rethrow it. Catching it silently breaks structured concurrency.
 *    Pattern: catch(e: Exception) { if (e is CancellationException) throw e }
 *
 * ── CONCURRENCY SAFETY ───────────────────────────────────
 *
 * Q10: Why is synchronized not recommended in coroutines?
 * A: (1) synchronized blocks the THREAD — other coroutines on that thread
 *     can't run, potentially causing deadlock. (2) It cannot span suspension
 *     points — a coroutine may resume on a different thread, so the lock
 *     is on the wrong thread. Use Mutex instead.
 *
 * Q11: What is Mutex? How does it differ from synchronized?
 * A: Mutex is a coroutine-safe mutual exclusion primitive from
 *    kotlinx.coroutines.sync. It SUSPENDS (frees the thread) instead of
 *    blocking. Use `mutex.withLock { }`. Note: Mutex is non-reentrant.
 *
 * Q12: What is a race condition? How do you prevent it?
 * A: A race condition occurs when multiple coroutines access shared mutable
 *    state concurrently with at least one write, and the result depends on
 *    scheduling order. Prevention: (1) Mutex, (2) AtomicInteger for simple
 *    counters, (3) thread confinement, (4) actor pattern via channels.
 *
 * ── CHANNELS & SELECT ────────────────────────────────────
 *
 * Q13: What are Channels? How do they compare to Flow?
 * A: Channels are hot, eager communication primitives for coroutine-to-coroutine
 *    data transfer. They have a single consumer (fan-out). Flow is cold and
 *    lazy — each collector gets all elements independently. Use Channels for
 *    point-to-point messaging, Flow for reactive data streams.
 *
 * Q14: What Channel buffer types exist?
 * A: RENDEZVOUS (0 buffer — sender suspends until receiver ready),
 *    BUFFERED (64 default — suspends when full), CONFLATED (keeps only
 *    latest — sender never suspends), UNLIMITED (no backpressure — OOM risk).
 *
 * Q15: What is the select expression?
 * A: select races multiple suspending operations and takes the first result.
 *    `select { ch.onReceive {}; deferred.onAwait {} }` — first-wins semantics.
 *    Use cases: timeout with fallback, racing multiple data sources.
 *
 * ── ADVANCED / INTERNALS ─────────────────────────────────
 *
 * Q16: What happens under the hood when you call a suspend function?
 * A: The compiler generates a state machine. The function gets an extra
 *    Continuation<T> parameter. Each suspension point is a label/state.
 *    On suspend: state is saved in the Continuation, function returns
 *    COROUTINE_SUSPENDED. On resume: Continuation invokes the function
 *    again, which jumps to the saved label and continues.
 *
 * Q17: Dispatchers.IO vs Dispatchers.Default — what's the relationship?
 * A: They share the same thread pool! Default uses CPU-count threads for
 *    CPU work. IO adds up to 64 extra threads for blocking I/O. A thread
 *    doing IO work can switch to Default work without a context switch.
 *    (See CoroutinesBasics.kt for full dispatcher details.)
 *
 * Q18: coroutineScope vs supervisorScope?
 * A: coroutineScope: one child failure cancels all children and the scope.
 *    supervisorScope: child failures are independent; other children and
 *    the scope continue. Use supervisorScope for independent parallel tasks.
 *    (See CoroutineExceptionHandling.kt for detailed patterns.)
 *
 * Q19: When should you use GlobalScope?
 * A: Almost never. GlobalScope has no structured concurrency — its coroutines
 *    live as long as the process, ignore parent cancellation, and leak easily.
 *    Use it only for truly app-lifetime operations (rare). Prefer creating
 *    a CoroutineScope tied to a lifecycle (ViewModel, Activity, etc.).
 *
 * Q20: What is the actor pattern in coroutines?
 * A: Encapsulate mutable state behind a Channel. A single "actor" coroutine
 *    owns the state and processes messages from the channel sequentially.
 *    Other coroutines send messages instead of accessing state directly —
 *    this eliminates race conditions without explicit locking.
 */

// =====================================================
// MAIN — Run all demonstrations
// =====================================================

fun main() = runBlocking {
    demonstrateCoroutineInternals()
    println()
    demonstrateCoroutineContext()
    println()
    demonstrateLaunchVsAsyncErrors()
    println()
    demonstrateChildFailureSiblings()
    println()
    demonstrateCooperativeCancellation()
    println()
    demonstrateMutexVsSynchronized()
    println()
    demonstrateRaceConditions()
    println()
    demonstrateChannels()
    println()
    demonstrateSelectExpression()

    println()
    println("=====================================================")
    println("All advanced demos complete!")
    println("Review the interview Q&A section (Section 10) above")
    println("for 20 most-asked coroutine interview questions.")
    println("=====================================================")
}
