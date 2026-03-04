package com.karas.trysome.learning.coroutines

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*

/**
 * =====================================================
 * COROUTINES TESTING — Complete Guide
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Testing coroutines is a critical skill for Android development. Coroutines
 * introduce asynchrony, virtual time, and dispatcher-dependent behavior that
 * standard testing tools (JUnit alone) cannot handle. Without the right
 * approach, tests either hang, give false positives, or become flaky.
 * This topic comes up constantly in senior/lead Android interviews.
 *
 * WHAT YOU'LL LEARN:
 * - Why regular testing approaches break with coroutines
 * - runTest — the cornerstone of coroutine testing
 * - StandardTestDispatcher vs UnconfinedTestDispatcher
 * - Virtual time control: advanceTimeBy, advanceUntilIdle, runCurrent
 * - Testing StateFlow / SharedFlow emissions
 * - ViewModel testing patterns with injected dispatchers
 * - Common mistakes and how to avoid them
 * - Turbine library patterns (conceptual)
 *
 * TESTING INFRASTRUCTURE OVERVIEW:
 *
 *   ┌─────────────────────────────────────────────────┐
 *   │              kotlinx-coroutines-test             │
 *   ├─────────────────────────────────────────────────┤
 *   │  runTest { }         — test coroutine builder   │
 *   │  TestScope           — scope with virtual time  │
 *   │  TestDispatcher      — controls execution       │
 *   │  testScheduler       — virtual clock            │
 *   │  advanceTimeBy()     — move clock forward       │
 *   │  advanceUntilIdle()  — run everything pending   │
 *   │  runCurrent()        — run currently queued     │
 *   │  backgroundScope     — for background collectors│
 *   └─────────────────────────────────────────────────┘
 *
 * NOTE: This file lives in src/main/java as a learning reference.
 * All "test" code here is illustrative — showing the PATTERNS you
 * would use in real @Test methods in your test source set.
 */

// =====================================================
// 1. WHY COROUTINE TESTING IS DIFFERENT
// =====================================================

/**
 * Coroutines use virtual time and dispatchers, which means:
 *
 * PROBLEM 1 — delay() is not Thread.sleep()
 *   Regular Thread.sleep(1000) blocks the thread for 1 second.
 *   delay(1000) suspends the coroutine but does NOT block the thread.
 *   In tests, you don't want to wait real time — you want instant execution.
 *
 * PROBLEM 2 — Dispatchers determine WHERE code runs
 *   Production code uses Dispatchers.IO, Dispatchers.Main, etc.
 *   Tests need to control which dispatcher is used to make execution
 *   deterministic and predictable.
 *
 * PROBLEM 3 — Structured concurrency complicates assertions
 *   Coroutines may not have completed by the time your assertion runs.
 *   You need to explicitly advance virtual time or wait for idle.
 *
 * SOLUTION — kotlinx-coroutines-test library
 *   Provides test-specific coroutine builders, dispatchers, and a
 *   virtual clock. Tests run in microseconds instead of real time.
 *
 *   ┌──────────────────────┬──────────────────────────────┐
 *   │  Production Code     │  Test Code                   │
 *   ├──────────────────────┼──────────────────────────────┤
 *   │  runBlocking { }     │  runTest { }                 │
 *   │  delay(5000)         │  skipped (virtual time)      │
 *   │  Dispatchers.IO      │  StandardTestDispatcher      │
 *   │  Dispatchers.Main    │  setMain(testDispatcher)     │
 *   │  Thread.sleep()      │  advanceTimeBy()             │
 *   │  Real wall clock     │  Virtual test clock          │
 *   └──────────────────────┴──────────────────────────────┘
 */

/**
 * This function simulates a real production function that uses delay().
 * In a real test, calling this with runBlocking would wait 2 full seconds.
 * With runTest, the delay is skipped and it completes instantly.
 */
suspend fun fetchDataWithDelay(): String {
    delay(2000) // Simulates network call — 2 seconds in production
    return "Data loaded"
}

/**
 * Another production-like function: processes items with delays between them.
 */
suspend fun processItemsSequentially(items: List<String>): List<String> {
    val results = mutableListOf<String>()
    for (item in items) {
        delay(500) // Simulate processing time
        results.add("Processed: $item")
    }
    return results
}

// =====================================================
// 2. runTest — THE CORNERSTONE OF COROUTINE TESTING
// =====================================================

/**
 * runTest is the replacement for runBlocking in test code.
 *
 * KEY DIFFERENCES from runBlocking:
 * - Automatically skips delay() calls (virtual time)
 * - Provides a TestScope with time control APIs
 * - Fails if coroutines are leaked (not completed by end of test)
 * - Uses StandardTestDispatcher by default
 *
 * HOW IT WORKS:
 *
 *   runTest {
 *       // 'this' is TestScope
 *       // All delays are auto-skipped
 *       // Virtual time advances automatically
 *       val result = fetchDataWithDelay()  // Returns instantly!
 *       // Assert result...
 *   }
 *
 * TestScope provides:
 *   - testScheduler — controls virtual time
 *   - backgroundScope — for long-running collectors
 *   - advanceTimeBy(), advanceUntilIdle(), runCurrent()
 *
 * IMPORTANT: runTest will auto-advance idle time at the end, so
 * coroutines launched in the test scope will complete before the
 * block returns. But coroutines in backgroundScope are cancelled
 * automatically when runTest finishes.
 */

/**
 * Demonstrates the basic runTest pattern.
 * In a real test class, each of these would be an @Test method.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateRunTest() {
    println("--- runTest: Basic Usage ---")

    // PATTERN: Basic runTest usage
    // In a real test: @Test fun `fetchData returns expected result`() = runTest { ... }
    runTest {
        // delay(2000) inside fetchDataWithDelay is SKIPPED — runs instantly
        val result = fetchDataWithDelay()
        println("Result: $result") // "Data loaded"
        println("Virtual time elapsed: ${testScheduler.currentTime}ms") // 2000ms virtual

        // The wall clock time is near zero, but virtual time is 2000ms
        // This is the magic of runTest — it advances the virtual clock
        // without actually waiting.
    }

    println()

    // PATTERN: runTest with sequential delays
    runTest {
        val items = listOf("A", "B", "C")
        val results = processItemsSequentially(items)
        println("Processed ${results.size} items in ${testScheduler.currentTime}ms virtual time")
        // Virtual time: 1500ms (3 items x 500ms each), wall time: ~0ms
    }
}

// =====================================================
// 3. TestDispatcher — StandardTest vs Unconfined
// =====================================================

/**
 * There are TWO test dispatchers, and choosing the right one matters:
 *
 * ┌───────────────────────────┬──────────────────────────────────────┐
 * │  StandardTestDispatcher   │  UnconfinedTestDispatcher            │
 * ├───────────────────────────┼──────────────────────────────────────┤
 * │  Coroutines are QUEUED    │  Coroutines run EAGERLY              │
 * │  Must advance manually    │  Execute immediately (like runBlock) │
 * │  More control over timing │  Simpler but less control            │
 * │  Default in runTest       │  Must be passed explicitly           │
 * │  Good for time-dependent  │  Good for simple sequential tests    │
 * │  Best for most tests      │  Best for quick state assertions     │
 * └───────────────────────────┴──────────────────────────────────────┘
 *
 * STANDARD TEST DISPATCHER (default):
 *   Coroutines are queued and only execute when you call:
 *   - advanceUntilIdle() — run everything
 *   - advanceTimeBy(ms) — advance clock
 *   - runCurrent() — run only what's queued right now
 *   This gives you FULL CONTROL over execution order and timing.
 *
 * UNCONFINED TEST DISPATCHER:
 *   Coroutines execute eagerly at the point of launch, similar to
 *   how runBlocking works. Less control but simpler for basic tests.
 *   Useful when you don't care about timing and just want the result.
 */

/**
 * Demonstrates StandardTestDispatcher behavior.
 * Coroutines don't run until you explicitly advance time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateStandardTestDispatcher() {
    println("--- StandardTestDispatcher ---")

    runTest {
        // StandardTestDispatcher is the default in runTest
        var value = "initial"

        // launch queues the coroutine but does NOT run it yet
        launch {
            value = "updated"
        }

        // At this point, the launched coroutine has NOT run!
        println("Before advance: value = $value") // "initial"

        // Now explicitly run the queued coroutine
        advanceUntilIdle()

        println("After advance: value = $value") // "updated"
    }

    println()
}

/**
 * Demonstrates UnconfinedTestDispatcher behavior.
 * Coroutines run eagerly — no need to advance.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateUnconfinedTestDispatcher() {
    println("--- UnconfinedTestDispatcher ---")

    runTest(UnconfinedTestDispatcher()) {
        var value = "initial"

        // With UnconfinedTestDispatcher, this runs IMMEDIATELY
        launch {
            value = "updated"
        }

        // The coroutine already ran!
        println("Value (no advance needed): $value") // "updated"
    }

    println()
}

/**
 * Side-by-side comparison showing the behavioral difference.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateDispatcherComparison() {
    println("--- Dispatcher Comparison ---")

    // StandardTestDispatcher: order is controlled
    runTest {
        val events = mutableListOf<String>()

        launch { events.add("coroutine") }
        events.add("after-launch")

        // "coroutine" has NOT been added yet
        println("Standard before advance: $events") // [after-launch]

        advanceUntilIdle()
        println("Standard after advance: $events")  // [after-launch, coroutine]
    }

    // UnconfinedTestDispatcher: eager execution
    runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<String>()

        launch { events.add("coroutine") }
        events.add("after-launch")

        // "coroutine" was added eagerly at the point of launch!
        println("Unconfined: $events") // [coroutine, after-launch]
    }

    println()
}

// =====================================================
// 4. CONTROLLING VIRTUAL TIME
// =====================================================

/**
 * Virtual time is the killer feature of coroutine testing.
 * Instead of waiting real seconds, you advance a virtual clock.
 *
 * TIME CONTROL APIs:
 *
 *   ┌──────────────────────────┬────────────────────────────────────────┐
 *   │  API                     │  What It Does                          │
 *   ├──────────────────────────┼────────────────────────────────────────┤
 *   │  advanceUntilIdle()      │  Runs ALL pending coroutines to        │
 *   │                          │  completion, advancing time as needed  │
 *   ├──────────────────────────┼────────────────────────────────────────┤
 *   │  advanceTimeBy(millis)   │  Advances virtual clock by exact ms   │
 *   │                          │  Runs tasks scheduled before that time │
 *   ├──────────────────────────┼────────────────────────────────────────┤
 *   │  runCurrent()            │  Runs only tasks at current time       │
 *   │                          │  Does NOT advance the clock            │
 *   ├──────────────────────────┼────────────────────────────────────────┤
 *   │  testScheduler           │  The underlying TestCoroutineScheduler │
 *   │  .currentTime            │  Read the current virtual time (ms)   │
 *   └──────────────────────────┴────────────────────────────────────────┘
 *
 * TIMELINE EXAMPLE with advanceTimeBy:
 *
 *   Time 0ms       500ms      1000ms     1500ms     2000ms
 *     |──────────────|──────────────|──────────────|──────────────|
 *     launch A       A resumes     launch B       B resumes
 *     (delay 500)    runs code     (delay 500)    runs code
 *
 *   advanceTimeBy(500)  → runs A
 *   advanceTimeBy(500)  → nothing (B not yet launched in this example)
 *   advanceUntilIdle()  → runs everything remaining
 */

/**
 * Simulates a debounce use case — common in search implementations.
 * Only processes input if 300ms have passed without new input.
 */
class DebounceProcessor {
    private val _results = MutableStateFlow("")

    val results: StateFlow<String> = _results.asStateFlow()

    /**
     * Simulates debounced search: waits 300ms, then "searches".
     */
    suspend fun search(query: String) {
        delay(300) // Debounce period
        _results.value = "Results for: $query"
    }
}

/**
 * Demonstrates precise time control for testing debounce behavior.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateVirtualTimeControl() {
    println("--- Virtual Time Control ---")

    // Example: Testing debounce with advanceTimeBy
    runTest {
        val processor = DebounceProcessor()

        // Launch a search — it will delay 300ms
        launch { processor.search("kotlin") }

        // At time 0, nothing has happened yet
        println("At 0ms: result = '${processor.results.value}'") // ""

        // Advance by 200ms — still within debounce window
        advanceTimeBy(200)
        println("At 200ms: result = '${processor.results.value}'") // ""

        // Advance by another 100ms — now 300ms total, debounce fires
        advanceTimeBy(100)
        runCurrent() // Run tasks scheduled exactly at 300ms
        println("At 300ms: result = '${processor.results.value}'") // "Results for: kotlin"
    }

    println()

    // Example: advanceUntilIdle vs advanceTimeBy
    runTest {
        val events = mutableListOf<String>()

        launch {
            delay(100)
            events.add("100ms")
            delay(200)
            events.add("300ms")
            delay(300)
            events.add("600ms")
        }

        advanceTimeBy(100)
        runCurrent()
        println("After 100ms: $events") // [100ms]

        advanceTimeBy(200)
        runCurrent()
        println("After 300ms: $events") // [100ms, 300ms]

        // Skip all remaining delays at once
        advanceUntilIdle()
        println("After idle: $events")  // [100ms, 300ms, 600ms]

        println("Total virtual time: ${testScheduler.currentTime}ms") // 600ms
    }

    println()

    // Example: runCurrent — only runs what's queued NOW
    runTest {
        val events = mutableListOf<String>()

        launch {
            events.add("immediate") // Queued at time 0
            delay(1000)
            events.add("after-delay") // Queued at time 1000
        }

        // runCurrent runs tasks at the CURRENT virtual time (0ms)
        runCurrent()
        println("After runCurrent: $events") // [immediate]

        // The "after-delay" task is scheduled for 1000ms, not yet
        advanceUntilIdle()
        println("After advanceUntilIdle: $events") // [immediate, after-delay]
    }
}

// =====================================================
// 5. TESTING StateFlow AND SharedFlow
// =====================================================

/**
 * StateFlow and SharedFlow are the primary reactive primitives in
 * modern Android architecture. Testing them requires careful handling
 * because:
 *
 * 1. StateFlow conflates values — if you update it twice before a
 *    collector processes, it only sees the latest value.
 * 2. SharedFlow can buffer or replay, depending on configuration.
 * 3. Flow collection is suspending — you need a coroutine to collect.
 * 4. Collectors run indefinitely — you must cancel them when done.
 *
 * PATTERN: Use backgroundScope for collectors
 *
 *   runTest {
 *       val collected = mutableListOf<State>()
 *
 *       // backgroundScope is automatically cancelled when runTest ends
 *       backgroundScope.launch {
 *           viewModel.state.collect { collected.add(it) }
 *       }
 *
 *       // Trigger state changes
 *       viewModel.doSomething()
 *       advanceUntilIdle()
 *
 *       // Assert collected states
 *       assert(collected.last() == expectedState)
 *   }
 *
 * TURBINE LIBRARY (app.cash.turbine):
 *   Turbine is a popular testing library that simplifies Flow testing.
 *   It is NOT added as a dependency here, but the API pattern is shown
 *   because interviewers often ask about it.
 *
 *   // Turbine pattern (conceptual):
 *   @Test fun `test flow emissions`() = runTest {
 *       flowOf(1, 2, 3).test {
 *           assertEquals(1, awaitItem())     // Get next emitted item
 *           assertEquals(2, awaitItem())
 *           assertEquals(3, awaitItem())
 *           awaitComplete()                  // Assert flow completed
 *       }
 *   }
 *
 *   KEY TURBINE APIs:
 *   ┌─────────────────────┬────────────────────────────────────────┐
 *   │  awaitItem()        │  Suspends until next item is emitted   │
 *   │  awaitComplete()    │  Suspends until flow completes         │
 *   │  awaitError()       │  Suspends until flow throws            │
 *   │  expectNoEvents()   │  Asserts nothing was emitted           │
 *   │  cancelAndIgnore..  │  Cancel collection, ignore remaining   │
 *   │  flow.test { }      │  Extension function — creates Turbine  │
 *   └─────────────────────┴────────────────────────────────────────┘
 */

/**
 * Simple counter that exposes state via StateFlow.
 * Demonstrates a pattern commonly seen in ViewModels.
 */
class CounterHolder {
    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    suspend fun incrementWithDelay() {
        delay(100) // Simulate some async work
        _count.value += 1
    }

    fun incrementImmediate() {
        _count.value += 1
    }
}

/**
 * Event bus using SharedFlow — a common pattern for one-time events.
 */
class EventBus {
    private val _events = MutableSharedFlow<String>() // No replay
    val events: SharedFlow<String> = _events.asSharedFlow()

    suspend fun sendEvent(event: String) {
        _events.emit(event)
    }
}

/**
 * Demonstrates testing StateFlow and SharedFlow patterns.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateFlowTesting() {
    println("--- Testing StateFlow ---")

    // PATTERN 1: Direct value assertion on StateFlow
    runTest {
        val counter = CounterHolder()

        // StateFlow has a .value property — simplest assertion
        println("Initial: ${counter.count.value}") // 0

        counter.incrementWithDelay()
        println("After increment: ${counter.count.value}") // 1

        counter.incrementWithDelay()
        println("After second increment: ${counter.count.value}") // 2
    }

    println()

    // PATTERN 2: Collecting StateFlow with backgroundScope
    runTest {
        val counter = CounterHolder()
        val collectedValues = mutableListOf<Int>()

        // backgroundScope launches a collector that is automatically
        // cancelled when runTest completes — no manual cleanup needed!
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            counter.count.collect { collectedValues.add(it) }
        }

        counter.incrementImmediate()
        counter.incrementImmediate()
        counter.incrementImmediate()

        println("Collected values: $collectedValues") // [0, 1, 2, 3]
        // Note: includes initial value 0 because StateFlow replays the latest
    }

    println()

    // PATTERN 3: Testing SharedFlow (no replay)
    runTest {
        val eventBus = EventBus()
        val receivedEvents = mutableListOf<String>()

        // Must start collecting BEFORE events are sent (no replay)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            eventBus.events.collect { receivedEvents.add(it) }
        }

        eventBus.sendEvent("login")
        eventBus.sendEvent("navigate_home")

        println("Received events: $receivedEvents") // [login, navigate_home]
    }

    println()

    // PATTERN 4: What Turbine would look like (conceptual)
    // In a real test with Turbine added as a dependency:
    //
    //   @Test
    //   fun `counter emits correct sequence`() = runTest {
    //       val counter = CounterHolder()
    //       counter.count.test {
    //           assertEquals(0, awaitItem())       // Initial state
    //           counter.incrementImmediate()
    //           assertEquals(1, awaitItem())       // After increment
    //           counter.incrementImmediate()
    //           assertEquals(2, awaitItem())       // After second increment
    //           cancelAndIgnoreRemainingEvents()
    //       }
    //   }
    //
    // Turbine advantages:
    // - No manual backgroundScope/launch boilerplate
    // - Automatically fails if unexpected items are emitted
    // - Timeout built in — test fails fast if emission never comes
    // - awaitItem() is explicit — you test each emission in order

    println("(Turbine patterns shown in comments above)")
}

// =====================================================
// 6. TESTING ViewModel PATTERN
// =====================================================

/**
 * This section demonstrates the full pattern for testing a ViewModel.
 * The key insight is DEPENDENCY INJECTION of the dispatcher:
 *
 *   ViewModel(
 *       useCase = ...,
 *       dispatcher = Dispatchers.IO       // Production
 *       dispatcher = StandardTestDispatcher // Test
 *   )
 *
 * By injecting the dispatcher, you can:
 * - Control coroutine execution in tests
 * - Avoid Dispatchers.Main crash (no Android runtime in unit tests)
 * - Use virtual time for precise assertions
 *
 * ARCHITECTURE:
 *
 *   ┌──────────────┐      ┌──────────────┐      ┌──────────────┐
 *   │   ViewModel  │─────>│   UseCase    │─────>│  Repository  │
 *   │ (StateFlow)  │      │ (suspend fn) │      │  (data src)  │
 *   └──────────────┘      └──────────────┘      └──────────────┘
 *         │                      │
 *    Inject dispatcher      Fake in tests
 *    Inject use case
 */

/**
 * A simple UseCase interface for demonstration.
 */
interface GetUserDataUseCase {
    suspend fun execute(): UserData
}

data class UserData(val name: String, val email: String)

/**
 * Fake implementation of the use case for testing.
 * Returns predetermined data without hitting any real data source.
 */
class FakeGetUserDataUseCase(
    private val result: UserData = UserData("John", "john@test.com"),
    private val delayMs: Long = 0
) : GetUserDataUseCase {
    var executeCallCount = 0
        private set

    override suspend fun execute(): UserData {
        executeCallCount++
        if (delayMs > 0) delay(delayMs)
        return result
    }
}

/**
 * UI state sealed class — typical pattern for ViewModel state.
 */
sealed class UserUiState {
    data object Loading : UserUiState()
    data class Success(val user: UserData) : UserUiState()
    data class Error(val message: String) : UserUiState()
}

/**
 * A ViewModel-like class that demonstrates the testable pattern.
 *
 * KEY DESIGN DECISIONS for testability:
 * 1. UseCase is injected (can be faked)
 * 2. CoroutineDispatcher is injected (can use TestDispatcher)
 * 3. CoroutineScope is injected (can use TestScope)
 * 4. State is exposed via StateFlow (easy to observe)
 *
 * NOTE: In a real Android ViewModel, you would use viewModelScope.
 * Here we inject the scope explicitly for testability without Android framework.
 */
class UserViewModel(
    private val getUserData: GetUserDataUseCase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow<UserUiState>(UserUiState.Loading)
    val uiState: StateFlow<UserUiState> = _uiState.asStateFlow()

    fun loadUser() {
        scope.launch(dispatcher) {
            _uiState.value = UserUiState.Loading
            try {
                val user = getUserData.execute()
                _uiState.value = UserUiState.Success(user)
            } catch (e: Exception) {
                _uiState.value = UserUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}

/**
 * Demonstrates how to test the ViewModel with runTest.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateViewModelTesting() {
    println("--- ViewModel Testing Pattern ---")

    // PATTERN: Test ViewModel with StandardTestDispatcher
    runTest {
        val fakeUseCase = FakeGetUserDataUseCase(
            result = UserData("Alice", "alice@test.com"),
            delayMs = 1000
        )

        // Inject the test dispatcher and scope
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = UserViewModel(
            getUserData = fakeUseCase,
            dispatcher = testDispatcher,
            scope = this // TestScope from runTest
        )

        // Initial state
        println("Initial state: ${viewModel.uiState.value}") // Loading

        // Trigger load
        viewModel.loadUser()

        // With StandardTestDispatcher, the coroutine is queued, not running
        println("After loadUser (before advance): ${viewModel.uiState.value}") // Still Loading

        // Advance past the use case delay
        advanceUntilIdle()
        println("After advanceUntilIdle: ${viewModel.uiState.value}") // Success(...)

        // Verify the use case was called
        println("UseCase call count: ${fakeUseCase.executeCallCount}") // 1
    }

    println()

    // PATTERN: Test error case
    runTest {
        val failingUseCase = object : GetUserDataUseCase {
            override suspend fun execute(): UserData {
                throw RuntimeException("Network error")
            }
        }

        val testDispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = UserViewModel(
            getUserData = failingUseCase,
            dispatcher = testDispatcher,
            scope = this
        )

        viewModel.loadUser()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        println("Error state: $state") // Error(message="Network error")
    }

    println()

    // PATTERN: Test with UnconfinedTestDispatcher for simpler assertions
    runTest(UnconfinedTestDispatcher()) {
        val fakeUseCase = FakeGetUserDataUseCase(
            result = UserData("Bob", "bob@test.com")
        )

        val viewModel = UserViewModel(
            getUserData = fakeUseCase,
            dispatcher = UnconfinedTestDispatcher(testScheduler),
            scope = this
        )

        viewModel.loadUser()
        // No need to advance — runs eagerly
        println("Unconfined result: ${viewModel.uiState.value}") // Success(...)
    }
}

// =====================================================
// 7. COMMON TESTING MISTAKES
// =====================================================

/**
 * ┌──────────────────────────────────────────────────────────────┐
 * │                  COMMON TESTING MISTAKES                     │
 * ├──────────────────────────────────────────────────────────────┤
 * │  #1  Not advancing time → test hangs or asserts too early   │
 * │  #2  Wrong dispatcher → unexpected execution order          │
 * │  #3  Forgetting to cancel background collectors → leak      │
 * │  #4  Dispatchers.Main without setMain → crash               │
 * │  #5  Asserting before coroutine completes → false results   │
 * └──────────────────────────────────────────────────────────────┘
 */

/**
 * MISTAKE 1: Not advancing time.
 *
 * With StandardTestDispatcher, launched coroutines don't run until
 * you explicitly advance. Forgetting this means your assertions
 * check the INITIAL state, not the final state.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateMistake1_NotAdvancingTime() {
    println("--- Mistake 1: Not Advancing Time ---")

    runTest {
        var result = "not set"

        launch {
            delay(100)
            result = "done"
        }

        // BUG: Asserting immediately — coroutine hasn't run!
        println("Wrong assertion (too early): result = $result") // "not set"

        // FIX: Advance time first
        advanceUntilIdle()
        println("Correct assertion (after advance): result = $result") // "done"
    }

    println()
}

/**
 * MISTAKE 2: Using the wrong dispatcher.
 *
 * StandardTestDispatcher queues coroutines (need advance).
 * UnconfinedTestDispatcher runs eagerly (no advance needed).
 * Mixing these up leads to confusing test behavior.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateMistake2_WrongDispatcher() {
    println("--- Mistake 2: Wrong Dispatcher ---")

    // Developer expects eager execution but uses Standard (default)
    runTest {
        val events = mutableListOf<String>()

        launch {
            events.add("launched")
        }

        // With StandardTestDispatcher (default), this list is EMPTY
        println("Standard (may surprise you): $events") // []

        advanceUntilIdle()
        println("Standard (after advance): $events")    // [launched]
    }

    // If eager execution is needed, use Unconfined:
    runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<String>()

        launch {
            events.add("launched")
        }

        println("Unconfined (runs eagerly): $events") // [launched]
    }

    println()
}

/**
 * MISTAKE 3: Forgetting to cancel background collectors.
 *
 * If you launch a flow collector in the test scope (not backgroundScope),
 * it runs forever and runTest will fail with "leaked coroutines".
 *
 * FIX: Use backgroundScope — it's automatically cancelled when runTest ends.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateMistake3_ForgettingToCancel() {
    println("--- Mistake 3: Background Collector Lifecycle ---")

    runTest {
        val flow = MutableStateFlow(0)
        val collected = mutableListOf<Int>()

        // WRONG — this coroutine never completes, runTest would complain:
        //   launch { flow.collect { collected.add(it) } }

        // RIGHT — backgroundScope is cancelled automatically:
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            flow.collect { collected.add(it) }
        }

        flow.value = 1
        flow.value = 2
        flow.value = 3

        println("Collected (backgroundScope): $collected") // [0, 1, 2, 3]
        // When runTest ends, backgroundScope is cancelled — no leak!
    }

    println()
}

/**
 * MISTAKE 4: Dispatchers.Main without setMain.
 *
 * In Android unit tests (not instrumented), there is no Main looper.
 * Calling Dispatchers.Main throws: "Module with Main dispatcher is missing".
 *
 * FIX: Use Dispatchers.setMain() in @Before and Dispatchers.resetMain() in @After.
 *
 * PATTERN (shown as regular code, would be in test class):
 *
 *   class MyViewModelTest {
 *       private val testDispatcher = StandardTestDispatcher()
 *
 *       @Before
 *       fun setUp() {
 *           Dispatchers.setMain(testDispatcher)
 *       }
 *
 *       @After
 *       fun tearDown() {
 *           Dispatchers.resetMain()
 *       }
 *
 *       @Test
 *       fun myTest() = runTest {
 *           // Now Dispatchers.Main uses testDispatcher
 *           // viewModelScope.launch uses Main by default, so this works!
 *       }
 *   }
 *
 * ALTERNATIVE — JUnit Rule / Extension:
 *
 *   class MainDispatcherRule(
 *       val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
 *   ) : TestWatcher() {
 *       override fun starting(description: Description) {
 *           Dispatchers.setMain(dispatcher)
 *       }
 *       override fun finished(description: Description) {
 *           Dispatchers.resetMain()
 *       }
 *   }
 *
 *   class MyViewModelTest {
 *       @get:Rule
 *       val mainDispatcherRule = MainDispatcherRule()
 *       ...
 *   }
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateMistake4_DispatchersMain() {
    println("--- Mistake 4: Dispatchers.setMain Pattern ---")

    val testDispatcher = StandardTestDispatcher()

    // Set up: replace Dispatchers.Main with test dispatcher
    Dispatchers.setMain(testDispatcher)

    try {
        runTest(testDispatcher) {
            var result = "not set"

            // This now works in unit tests — Dispatchers.Main is the test dispatcher
            launch(Dispatchers.Main) {
                delay(500)
                result = "done on Main"
            }

            advanceUntilIdle()
            println("Result on 'Main': $result") // "done on Main"
        }
    } finally {
        // ALWAYS reset in finally/tearDown — otherwise it leaks into other tests
        Dispatchers.resetMain()
    }

    println()
}

/**
 * MISTAKE 5: Asserting before the coroutine completes.
 *
 * Even with UnconfinedTestDispatcher, if the coroutine has a delay()
 * in the middle, execution suspends at that point. You must still
 * handle the timing correctly.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun demonstrateMistake5_PrematureAssertion() {
    println("--- Mistake 5: Premature Assertion ---")

    runTest(UnconfinedTestDispatcher()) {
        var step = 0

        launch {
            step = 1         // Runs immediately (Unconfined)
            delay(1000)      // Suspends here!
            step = 2         // Does NOT run until time is advanced
        }

        // step is 1 — the launch ran eagerly until the first suspension point
        println("After launch (Unconfined): step = $step") // 1

        // Must still advance past the delay to get to step 2
        advanceUntilIdle()
        println("After advance: step = $step") // 2
    }

    println()
}

// =====================================================
// 8. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * ┌──────────────────────────────────────────────────────────────────────────┐
 * │                     COROUTINE TESTING CHEAT SHEET                       │
 * ├──────────────────────────────────────────────────────────────────────────┤
 * │                                                                         │
 * │  BUILDERS:                                                              │
 * │    runTest { }          → Main test builder, auto-skips delay()         │
 * │    runBlocking { }      → DON'T use in tests (waits real time)          │
 * │                                                                         │
 * │  DISPATCHERS:                                                           │
 * │    StandardTestDispatcher  → Queues coroutines, manual advance          │
 * │    UnconfinedTestDispatcher→ Runs coroutines eagerly                    │
 * │                                                                         │
 * │  TIME CONTROL:                                                          │
 * │    advanceUntilIdle()   → Run everything pending                        │
 * │    advanceTimeBy(ms)    → Advance clock by specific amount              │
 * │    runCurrent()         → Run only tasks at current virtual time        │
 * │    testScheduler.currentTime → Read current virtual time                │
 * │                                                                         │
 * │  FLOW TESTING:                                                          │
 * │    backgroundScope.launch { flow.collect { } }                          │
 * │    Turbine: flow.test { awaitItem(); awaitComplete() }                  │
 * │                                                                         │
 * │  DISPATCHERS.MAIN:                                                      │
 * │    Dispatchers.setMain(testDispatcher)  → in @Before                    │
 * │    Dispatchers.resetMain()              → in @After                     │
 * │                                                                         │
 * │  VIEWMODEL TESTING:                                                     │
 * │    Inject dispatcher + use case (fakes)                                 │
 * │    Use runTest + advanceUntilIdle()                                     │
 * │    Assert on stateFlow.value                                            │
 * │                                                                         │
 * └──────────────────────────────────────────────────────────────────────────┘
 *
 * INTERVIEW Q&A:
 *
 * Q: Why can't you use runBlocking for coroutine tests?
 * A: runBlocking waits real time for delay() calls. A test with delay(5000)
 *    takes 5 real seconds. runTest uses virtual time — the same test runs
 *    in milliseconds. runTest also detects leaked coroutines.
 *
 * Q: What's the difference between StandardTestDispatcher and UnconfinedTestDispatcher?
 * A: StandardTestDispatcher queues coroutines — they only execute when you
 *    call advanceUntilIdle() or advanceTimeBy(). This gives precise control
 *    over execution order and timing. UnconfinedTestDispatcher runs coroutines
 *    eagerly (immediately upon launch), similar to runBlocking behavior.
 *    Standard is the default and preferred for most tests.
 *
 * Q: How do you test a ViewModel that uses viewModelScope?
 * A: viewModelScope uses Dispatchers.Main, which doesn't exist in unit tests.
 *    Set up Dispatchers.setMain(testDispatcher) in @Before and resetMain()
 *    in @After. Then use runTest and advance time as needed. Better yet,
 *    inject the dispatcher into the ViewModel so tests control it directly.
 *
 * Q: How do you test Flow emissions?
 * A: Three approaches:
 *    1. For StateFlow: just check .value after each action.
 *    2. Collect into a list using backgroundScope.launch { flow.collect { } }.
 *    3. Use Turbine library: flow.test { awaitItem() } for precise per-item
 *       assertions with built-in timeouts and error detection.
 *
 * Q: What is advanceUntilIdle() vs advanceTimeBy()?
 * A: advanceUntilIdle() runs ALL pending coroutines to completion, advancing
 *    time as much as needed. advanceTimeBy(ms) advances the virtual clock by
 *    exactly that amount and runs only tasks scheduled within that window.
 *    Use advanceTimeBy when you need to test time-dependent behavior (debounce,
 *    timeout, periodic tasks). Use advanceUntilIdle when you just want
 *    everything to finish.
 *
 * Q: What is Turbine and why use it?
 * A: Turbine (app.cash.turbine) is a Flow testing library that provides
 *    a clean DSL: flow.test { awaitItem(), awaitComplete(), expectNoEvents() }.
 *    It eliminates boilerplate of manually launching collectors and manages
 *    timeouts. It fails fast if unexpected emissions occur.
 *
 * Q: What happens if you forget advanceUntilIdle() in a test?
 * A: With StandardTestDispatcher, your coroutines remain queued and never
 *    execute. Your assertions check the initial state, giving false-passing
 *    tests. This is one of the most common coroutine testing bugs.
 */

// =====================================================
// MAIN — Run All Demos
// =====================================================

fun main() = runBlocking {
    println("╔══════════════════════════════════════════╗")
    println("║    COROUTINES TESTING — Demonstrations   ║")
    println("╚══════════════════════════════════════════╝")
    println()

    // Section 2: runTest
    demonstrateRunTest()
    println("─".repeat(50))

    // Section 3: TestDispatchers
    demonstrateStandardTestDispatcher()
    demonstrateUnconfinedTestDispatcher()
    demonstrateDispatcherComparison()
    println("─".repeat(50))

    // Section 4: Virtual Time Control
    demonstrateVirtualTimeControl()
    println("─".repeat(50))

    // Section 5: Flow Testing
    demonstrateFlowTesting()
    println("─".repeat(50))

    // Section 6: ViewModel Testing
    demonstrateViewModelTesting()
    println("─".repeat(50))

    // Section 7: Common Mistakes
    demonstrateMistake1_NotAdvancingTime()
    demonstrateMistake2_WrongDispatcher()
    demonstrateMistake3_ForgettingToCancel()
    demonstrateMistake4_DispatchersMain()
    demonstrateMistake5_PrematureAssertion()

    println()
    println("╔══════════════════════════════════════════╗")
    println("║         All demonstrations complete      ║")
    println("╚══════════════════════════════════════════╝")
}
