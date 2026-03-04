package com.karas.trysome.learning.coroutines

/**
 * =====================================================================
 *  KOTLIN FLOW — COMPREHENSIVE GUIDE
 * =====================================================================
 *
 *  WHY THIS MATTERS:
 *  -----------------
 *  Flow is Kotlin's answer to reactive streams. It provides a way to
 *  handle asynchronous streams of data with backpressure support,
 *  built on top of coroutines. In Android, Flow has largely replaced
 *  RxJava and LiveData for reactive data pipelines. Every modern
 *  Android codebase uses Flow extensively — for network responses,
 *  database observation, UI state management, and event handling.
 *
 *  WHAT YOU'LL LEARN:
 *  ------------------
 *  1.  Cold Flows — the flow { } builder, lazy evaluation
 *  2.  Flow Operators (Intermediate) — map, filter, transform, zip,
 *      combine, flatMap variants, debounce, distinctUntilChanged
 *  3.  Terminal Operators — collect, first, toList, fold, reduce, launchIn
 *  4.  flowOn — changing upstream dispatcher
 *  5.  StateFlow — hot flow with current value (LiveData replacement)
 *  6.  SharedFlow — hot flow for events
 *  7.  StateFlow vs SharedFlow vs LiveData — comparison table
 *  8.  stateIn / shareIn — cold-to-hot conversion
 *  9.  Backpressure & Buffer — buffer, conflate, collectLatest
 *  10. Summary & Interview Tips
 *
 *  PREREQUISITES:
 *  - Understanding of coroutines (suspend functions, CoroutineScope)
 *  - Basic Kotlin knowledge
 */

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

// =====================================================================
//  SECTION 1: COLD FLOWS
// =====================================================================
//
//  A "cold" flow does NOT produce values until someone collects it.
//  Each collector triggers a fresh execution of the flow builder body.
//  Think of it like a recipe: nothing happens until you start cooking.
//
//  Key points:
//  - flow { } is the primary builder
//  - emit() sends a value downstream
//  - The block is a suspend function — you can call delay(), network
//    calls, database queries, etc. inside it
//  - Each collector gets its OWN independent execution
//
//  Diagram:
//
//    flow { emit(1); emit(2); emit(3) }
//         |
//         |   (nothing happens yet — flow is cold)
//         |
//    collector A calls .collect { }  -->  gets 1, 2, 3
//    collector B calls .collect { }  -->  gets 1, 2, 3  (fresh run)
//

/**
 * Demonstrates that a cold flow only runs when collected.
 * Each collector triggers the flow body independently.
 */
fun coldFlowDemo(): Flow<Int> = flow {
    println("  [Cold Flow] Flow body started — emitting values...")
    for (i in 1..3) {
        delay(100) // simulate async work
        emit(i)
        println("  [Cold Flow] Emitted: $i")
    }
}

suspend fun demoColdFlows() {
    println("--- Section 1: Cold Flows ---")

    val myFlow = coldFlowDemo()
    println("  Flow created, but nothing happened yet (cold!)")

    // First collector
    println("  Collector A starts:")
    myFlow.collect { value ->
        println("  Collector A received: $value")
    }

    // Second collector — gets its own fresh execution
    println("  Collector B starts:")
    myFlow.collect { value ->
        println("  Collector B received: $value")
    }
    println()
}

// =====================================================================
//  SECTION 2: FLOW OPERATORS (INTERMEDIATE)
// =====================================================================
//
//  Intermediate operators transform the flow WITHOUT triggering
//  collection. They return a new Flow. They are lazy — they only
//  execute when a terminal operator (like collect) is called.
//
//  Common operators:
//  +---------------------------+------------------------------------+
//  | Operator                  | Purpose                            |
//  +---------------------------+------------------------------------+
//  | map { }                   | Transform each emission            |
//  | filter { }                | Keep only matching emissions       |
//  | transform { }             | Emit zero or more per input        |
//  | take(n)                   | Only first n emissions             |
//  | zip(other) { a, b -> }   | Pair emissions 1-to-1              |
//  | combine(other) { a, b -> }| Latest from each on any emission  |
//  | flatMapConcat { }         | Sequential flattening              |
//  | flatMapMerge { }          | Concurrent flattening              |
//  | flatMapLatest { }         | Cancel previous, run latest        |
//  | onEach { }                | Side effect per emission           |
//  | distinctUntilChanged()    | Skip consecutive duplicates        |
//  | debounce(timeMillis)      | Wait for pause before emitting     |
//  +---------------------------+------------------------------------+
//

/**
 * map — transforms each emitted value.
 * filter — keeps only values matching the predicate.
 */
suspend fun demoMapAndFilter() {
    println("  map + filter:")
    flowOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        .filter { it % 2 == 0 }          // keep even numbers
        .map { it * it }                   // square them
        .collect { println("    $it") }    // 4, 16, 36, 64, 100
}

/**
 * transform — more flexible than map. You can emit zero, one, or
 * multiple values for each input.
 */
suspend fun demoTransform() {
    println("  transform (emit multiple values per input):")
    flowOf("Alice", "Bob")
        .transform { name ->
            emit("Hello, $name!")
            emit("Goodbye, $name!")
        }
        .collect { println("    $it") }
}

/**
 * take — limits the number of emissions. The flow is cancelled
 * after the specified count.
 */
suspend fun demoTake() {
    println("  take(3) from infinite-like flow:")
    flow {
        var i = 0
        while (true) {
            emit(i++)
            delay(50)
        }
    }
        .take(3)
        .collect { println("    $it") } // 0, 1, 2
}

/**
 * zip — pairs emissions from two flows 1-to-1. Completes when
 * either flow completes. Each emission from flow A is paired
 * with exactly one emission from flow B.
 */
suspend fun demoZip() {
    println("  zip (1-to-1 pairing):")
    val names = flowOf("Alice", "Bob", "Charlie")
    val ages = flowOf(30, 25, 35)

    names.zip(ages) { name, age -> "$name is $age" }
        .collect { println("    $it") }
}

/**
 * combine — emits whenever EITHER flow emits, using the latest
 * value from both. Unlike zip, it does not wait for a 1-to-1 pair.
 *
 *  Timeline:
 *    Flow A:  --1-----------2-----------3-->
 *    Flow B:  ------"a"----------"b"------->
 *    combine: ------1a------2a---2b------3b->
 */
suspend fun demoCombine() {
    println("  combine (latest from each):")
    val numbers = flow {
        emit(1); delay(100)
        emit(2); delay(150)
        emit(3)
    }
    val letters = flow {
        delay(50)
        emit("a"); delay(200)
        emit("b")
    }

    numbers.combine(letters) { num, letter -> "$num$letter" }
        .collect { println("    $it") }
}

/**
 * flatMapConcat — for each emission, creates a new flow and
 * collects them SEQUENTIALLY (one after another).
 */
@OptIn(FlowPreview::class)
suspend fun demoFlatMapConcat() {
    println("  flatMapConcat (sequential):")
    flowOf(1, 2, 3)
        .flatMapConcat { value ->
            flow {
                emit("${value}a")
                delay(50)
                emit("${value}b")
            }
        }
        .collect { println("    $it") } // 1a, 1b, 2a, 2b, 3a, 3b
}

/**
 * flatMapMerge — like flatMapConcat but collects inner flows
 * CONCURRENTLY. Order is NOT guaranteed.
 */
@OptIn(FlowPreview::class)
suspend fun demoFlatMapMerge() {
    println("  flatMapMerge (concurrent):")
    flowOf(1, 2, 3)
        .flatMapMerge { value ->
            flow {
                delay((3 - value) * 50L) // different delays
                emit("${value}x")
            }
        }
        .collect { println("    $it") }
}

/**
 * flatMapLatest — cancels the previous inner flow when a new
 * emission arrives. Perfect for search-as-you-type.
 */
@OptIn(ExperimentalCoroutinesApi::class)
suspend fun demoFlatMapLatest() {
    println("  flatMapLatest (cancels previous):")
    flowOf("a", "ab", "abc")
        .onEach { delay(100) } // simulate typing delay
        .flatMapLatest { query ->
            flow {
                delay(200) // simulate network call
                emit("Results for '$query'")
            }
        }
        .collect { println("    $it") } // only "Results for 'abc'" (others cancelled)
}

/**
 * onEach — performs a side-effect for each emission without
 * transforming it. Useful for logging.
 */
suspend fun demoOnEach() {
    println("  onEach (side effects):")
    flowOf(10, 20, 30)
        .onEach { println("    [log] about to process: $it") }
        .map { it + 1 }
        .collect { println("    final: $it") }
}

/**
 * distinctUntilChanged — filters out consecutive duplicate values.
 * Only emits when the value changes.
 */
suspend fun demoDistinctUntilChanged() {
    println("  distinctUntilChanged:")
    flowOf(1, 1, 2, 2, 2, 3, 1, 1)
        .distinctUntilChanged()
        .collect { println("    $it") } // 1, 2, 3, 1
}

/**
 * debounce — waits for a pause in emissions before passing the
 * latest value downstream. Essential for search-as-you-type.
 *
 *  Timeline (debounce 200ms):
 *    Emissions: -a--ab--abc--------abcd----->
 *                                  ^200ms    ^200ms
 *    Output:    -------------------abc-------abcd-->
 */
@OptIn(FlowPreview::class)
suspend fun demoDebounce() {
    println("  debounce (wait for pause):")
    flow {
        emit("a");    delay(50)
        emit("ab");   delay(50)
        emit("abc");  delay(300) // pause > 200ms => "abc" emitted
        emit("abcd"); delay(300) // pause > 200ms => "abcd" emitted
    }
        .debounce(200)
        .collect { println("    $it") }
}

suspend fun demoFlowOperators() {
    println("--- Section 2: Flow Operators (Intermediate) ---")
    demoMapAndFilter()
    demoTransform()
    demoTake()
    demoZip()
    demoCombine()
    demoFlatMapConcat()
    demoFlatMapMerge()
    demoFlatMapLatest()
    demoOnEach()
    demoDistinctUntilChanged()
    demoDebounce()
    println()
}

// =====================================================================
//  SECTION 3: TERMINAL OPERATORS
// =====================================================================
//
//  Terminal operators actually START the collection of the flow.
//  They are suspend functions (except launchIn which returns a Job).
//
//  +-------------------+--------------------------------------------+
//  | Operator          | Returns                                    |
//  +-------------------+--------------------------------------------+
//  | collect { }       | Unit — processes each value                |
//  | first()           | T — first emission, then cancels           |
//  | firstOrNull()     | T? — first emission or null if empty       |
//  | toList()          | List<T> — all emissions as a list          |
//  | toSet()           | Set<T> — all emissions as a set            |
//  | fold(init) { }    | R — accumulate with initial value          |
//  | reduce { }        | T — accumulate without initial value       |
//  | launchIn(scope)   | Job — launches collection in scope         |
//  +-------------------+--------------------------------------------+
//

suspend fun demoTerminalOperators() {
    println("--- Section 3: Terminal Operators ---")

    val numbersFlow = flowOf(1, 2, 3, 4, 5)

    // collect — the most common terminal operator
    println("  collect:")
    numbersFlow.collect { print("    $it ") }
    println()

    // first — returns the first emission, cancels the rest
    println("  first(): ${numbersFlow.first()}")

    // firstOrNull — returns null if the flow is empty
    val emptyResult = emptyFlow<Int>().firstOrNull()
    println("  firstOrNull() on empty: $emptyResult")

    // toList — collects all emissions into a List
    val list = numbersFlow.toList()
    println("  toList(): $list")

    // toSet — collects all emissions into a Set (removes duplicates)
    val set = flowOf(1, 2, 2, 3, 3, 3).toSet()
    println("  toSet(): $set")

    // fold — accumulates with an initial value
    val sum = numbersFlow.fold(0) { acc, value -> acc + value }
    println("  fold (sum): $sum")

    // reduce — accumulates without an initial value (first emission is the initial)
    val product = numbersFlow.reduce { acc, value -> acc * value }
    println("  reduce (product): $product")

    // launchIn — launches collection in a given CoroutineScope
    // Returns a Job, useful for lifecycle management
    println("  launchIn:")
    val scope = CoroutineScope(Dispatchers.Default + Job())
    val job = numbersFlow
        .onEach { println("    launchIn received: $it") }
        .launchIn(scope)
    job.join() // wait for completion in this demo
    scope.cancel()

    println()
}

// =====================================================================
//  SECTION 4: flowOn — CHANGING UPSTREAM DISPATCHER
// =====================================================================
//
//  flowOn changes the CoroutineDispatcher for UPSTREAM operations only.
//  It does NOT affect downstream operators or the collect call.
//
//  Diagram:
//
//    flow { emit(...) }         <-- runs on Dispatchers.IO (upstream)
//        .map { ... }           <-- runs on Dispatchers.IO (upstream)
//        .flowOn(Dispatchers.IO)
//        .filter { ... }        <-- runs on collector's dispatcher (downstream)
//        .collect { ... }       <-- runs on collector's dispatcher (downstream)
//
//  IMPORTANT:
//  - flowOn is the ONLY correct way to change the dispatcher for a flow.
//  - Do NOT use withContext inside flow { } — it will throw an exception!
//  - You can chain multiple flowOn calls; each affects the operators above it.
//

suspend fun demoFlowOn() {
    println("--- Section 4: flowOn ---")

    flow {
        println("  Emitting on thread: ${Thread.currentThread().name}")
        emit(1)
        emit(2)
    }
        .map { value ->
            println("  Mapping on thread: ${Thread.currentThread().name}")
            value * 10
        }
        .flowOn(Dispatchers.IO) // upstream runs on IO
        .filter { value ->
            println("  Filtering on thread: ${Thread.currentThread().name}")
            value > 5
        }
        .collect { value ->
            println("  Collecting on thread: ${Thread.currentThread().name}")
            println("  Final value: $value")
        }

    println()
}

// =====================================================================
//  SECTION 5: STATEFLOW
// =====================================================================
//
//  StateFlow is a HOT flow that:
//  - Always has a current value (accessed via .value)
//  - Only emits when the value actually changes (like distinctUntilChanged)
//  - Replays the latest value to new collectors
//  - Never completes (it lives as long as the scope)
//
//  Think of it as a reactive variable — like LiveData but coroutine-native.
//
//  MutableStateFlow:
//  - .value = newValue    (set directly)
//  - .update { old -> new }  (atomic read-modify-write)
//  - .emit(newValue)      (suspend, same as setting .value)
//
//  Usage in Android ViewModel:
//
//    class MyViewModel : ViewModel() {
//        private val _uiState = MutableStateFlow(UiState())
//        val uiState: StateFlow<UiState> = _uiState.asStateFlow()
//
//        fun onButtonClicked() {
//            _uiState.update { it.copy(loading = true) }
//        }
//    }
//
//  Usage in Activity/Fragment:
//
//    lifecycleScope.launch {
//        repeatOnLifecycle(Lifecycle.State.STARTED) {
//            viewModel.uiState.collect { state -> updateUi(state) }
//        }
//    }
//

suspend fun demoStateFlow() {
    println("--- Section 5: StateFlow ---")

    // Create a MutableStateFlow with an initial value
    val counter = MutableStateFlow(0)

    // Read current value
    println("  Initial value: ${counter.value}")

    // Collect in a separate coroutine
    val job = CoroutineScope(Dispatchers.Default).launch {
        counter.collect { value ->
            println("  Collector sees: $value")
        }
    }

    // Give the collector time to start
    delay(50)

    // Update the value — collector will be notified
    counter.value = 1
    delay(50)

    counter.value = 2
    delay(50)

    // .update {} is atomic — safe for concurrent access
    counter.update { currentValue -> currentValue + 10 }
    delay(50)

    println("  Final value: ${counter.value}")

    // Setting the same value does NOT trigger a new emission
    counter.value = 12 // same as current — no emission
    delay(50)

    job.cancel()
    println()
}

// =====================================================================
//  SECTION 6: SHAREDFLOW
// =====================================================================
//
//  SharedFlow is a HOT flow designed for EVENTS:
//  - Does NOT have a .value property (no current state)
//  - Can have replay (how many past emissions new subscribers get)
//  - Can have extraBufferCapacity for buffering
//  - Can have onBufferOverflow strategy
//  - Multiple collectors share the same emissions
//
//  MutableSharedFlow parameters:
//    MutableSharedFlow<T>(
//        replay = 0,               // 0 = no replay (events)
//        extraBufferCapacity = 0,   // additional buffer
//        onBufferOverflow = BufferOverflow.SUSPEND  // what to do when full
//    )
//
//  Use cases:
//  - Navigation events (navigate to screen X)
//  - Snackbar / toast messages
//  - One-shot events that should not be replayed on configuration change
//
//  Example in ViewModel:
//
//    class MyViewModel : ViewModel() {
//        private val _events = MutableSharedFlow<UiEvent>()
//        val events: SharedFlow<UiEvent> = _events.asSharedFlow()
//
//        fun onError(message: String) {
//            viewModelScope.launch {
//                _events.emit(UiEvent.ShowSnackbar(message))
//            }
//        }
//    }
//

suspend fun demoSharedFlow() {
    println("--- Section 6: SharedFlow ---")

    // replay = 1 means new collectors get the last emission immediately
    val events = MutableSharedFlow<String>(replay = 1)

    // Emit before any collector — will be replayed to first collector
    events.emit("Event A (replayed)")

    val job1 = CoroutineScope(Dispatchers.Default).launch {
        events.collect { println("  Collector 1: $it") }
    }
    delay(50)

    // Emit after collector 1 is active
    events.emit("Event B")
    delay(50)

    // Second collector joins — gets the replay (Event B)
    val job2 = CoroutineScope(Dispatchers.Default).launch {
        events.collect { println("  Collector 2: $it") }
    }
    delay(50)

    events.emit("Event C")
    delay(50)

    // SharedFlow with replay = 0 (true events, no replay)
    println("  SharedFlow with replay=0:")
    val fireAndForget = MutableSharedFlow<String>(replay = 0)
    val job3 = CoroutineScope(Dispatchers.Default).launch {
        fireAndForget.collect { println("  Listener: $it") }
    }
    delay(50)
    fireAndForget.emit("One-shot event!")
    delay(50)

    job1.cancel()
    job2.cancel()
    job3.cancel()
    println()
}

// =====================================================================
//  SECTION 7: STATEFLOW vs SHAREDFLOW vs LIVEDATA
// =====================================================================
//
//  +---------------------+--------------+---------------+---------------+
//  | Feature             | StateFlow    | SharedFlow    | LiveData      |
//  +---------------------+--------------+---------------+---------------+
//  | Type                | Hot          | Hot           | Hot           |
//  | Has .value          | Yes          | No            | Yes (.value)  |
//  | Initial value       | Required     | Not required  | Optional      |
//  | Replay              | Always 1     | Configurable  | Always 1      |
//  | distinctUntilChanged| Built-in     | No            | No            |
//  | Lifecycle-aware     | No (manual)  | No (manual)   | Yes (auto)    |
//  | Null safety         | Configurable | Configurable  | Always T?     |
//  | Operators           | Full Flow    | Full Flow     | Limited       |
//  | Thread safety       | Yes          | Yes           | Main only*    |
//  | Android dependency  | No           | No            | Yes           |
//  | Best for            | UI state     | Events        | Simple UI     |
//  +---------------------+--------------+---------------+---------------+
//
//  * LiveData.postValue() works from background threads but delivers
//    on main. setValue() is main-thread only.
//
//  WHEN TO USE:
//  - StateFlow:  UI state (loading, data, error), settings, user input
//  - SharedFlow: One-shot events (navigation, snackbar, error toasts)
//  - LiveData:   Simple cases or legacy codebases (being replaced by
//                StateFlow + repeatOnLifecycle)
//

fun printComparisonTable() {
    println("--- Section 7: StateFlow vs SharedFlow vs LiveData ---")
    println("  See ASCII table in source code comments above.")
    println("  Key takeaway:")
    println("    - StateFlow = state (always has a value, skips duplicates)")
    println("    - SharedFlow = events (fire-and-forget, configurable replay)")
    println("    - LiveData = legacy / simple Android UI binding")
    println()
}

// =====================================================================
//  SECTION 8: stateIn / shareIn — COLD TO HOT CONVERSION
// =====================================================================
//
//  Sometimes you have a cold Flow (e.g., from Room database or
//  repository) but you want to expose it as a hot StateFlow or
//  SharedFlow. That is what stateIn() and shareIn() do.
//
//  stateIn — converts Flow<T> to StateFlow<T>:
//    flow.stateIn(
//        scope = viewModelScope,
//        started = SharingStarted.WhileSubscribed(5000),
//        initialValue = defaultState
//    )
//
//  shareIn — converts Flow<T> to SharedFlow<T>:
//    flow.shareIn(
//        scope = viewModelScope,
//        started = SharingStarted.WhileSubscribed(),
//        replay = 1
//    )
//
//  SharingStarted strategies:
//  +-----------------------------+------------------------------------------+
//  | Strategy                    | Behavior                                 |
//  +-----------------------------+------------------------------------------+
//  | Eagerly                     | Start immediately, never stop            |
//  | Lazily                      | Start on first subscriber, never stop    |
//  | WhileSubscribed(stopMs)     | Start on first subscriber, stop after    |
//  |                             | last subscriber leaves + stopMs delay    |
//  +-----------------------------+------------------------------------------+
//
//  WhileSubscribed(5000) is the most common for Android:
//  - Starts when the UI subscribes
//  - Stops 5 seconds after the UI goes away (survives rotation)
//  - Saves resources when app is in background
//

suspend fun demoStateInShareIn() {
    println("--- Section 8: stateIn / shareIn ---")

    val scope = CoroutineScope(Dispatchers.Default + Job())

    // Simulate a cold flow from a repository
    val coldFlow: Flow<Int> = flow {
        println("  [Cold source] Starting emission...")
        var counter = 0
        while (true) {
            emit(counter++)
            delay(200)
        }
    }

    // Convert to StateFlow using stateIn
    val stateFlow: StateFlow<Int> = coldFlow.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 1000),
        initialValue = -1
    )

    println("  StateFlow initial value: ${stateFlow.value}")

    // Collect for a short time
    val job = scope.launch {
        stateFlow.take(4).collect { value ->
            println("  stateIn collector: $value")
        }
    }
    job.join()

    // Convert to SharedFlow using shareIn
    val sharedFlow: SharedFlow<Int> = coldFlow.shareIn(
        scope = scope,
        started = SharingStarted.Lazily,
        replay = 1
    )

    val job2 = scope.launch {
        sharedFlow.take(3).collect { value ->
            println("  shareIn collector: $value")
        }
    }
    job2.join()

    scope.cancel()
    println()
}

// =====================================================================
//  SECTION 9: BACKPRESSURE & BUFFER
// =====================================================================
//
//  Backpressure occurs when the producer emits faster than the
//  collector can process. Flow handles this by default via suspension:
//  emit() suspends until the collector is ready.
//
//  Strategies:
//
//  1. buffer() — run emitter and collector in separate coroutines
//     so they work concurrently. Does NOT drop values.
//
//     Without buffer:  emit(1) -> collect(1) -> emit(2) -> collect(2)
//     With buffer:     emit(1) -> emit(2) -> emit(3)
//                                 collect(1) -> collect(2) -> collect(3)
//
//  2. conflate() — when collector is slow, skip intermediate values
//     and always process the latest.
//
//     Emissions:  1, 2, 3, 4, 5
//     Collected:  1, ........, 5  (2,3,4 dropped if collector was busy)
//
//  3. collectLatest { } — cancel the previous collection block when
//     a new value arrives. The collector restarts from scratch.
//
//  Common real-world pattern (search-as-you-type):
//
//    searchQuery
//        .debounce(300)                  // wait for typing pause
//        .distinctUntilChanged()         // skip if same query
//        .flatMapLatest { query ->       // cancel previous search
//            repository.search(query)
//        }
//        .collect { results -> showResults(results) }
//

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
suspend fun demoBackpressureAndBuffer() {
    println("--- Section 9: Backpressure & Buffer ---")

    // --- buffer() ---
    println("  buffer() — concurrent emit and collect:")
    val startBuffer = System.currentTimeMillis()
    flow {
        for (i in 1..3) {
            delay(100) // emit every 100ms
            emit(i)
        }
    }
        .buffer() // separate coroutines for emit and collect
        .collect { value ->
            delay(200) // simulate slow processing
            println("    Buffered collect: $value")
        }
    val bufferTime = System.currentTimeMillis() - startBuffer
    println("    Buffer time: ~${bufferTime}ms (faster than sequential ~900ms)")

    // --- conflate() ---
    println("  conflate() — skip intermediate when slow:")
    flow {
        for (i in 1..5) {
            delay(50)
            emit(i)
            println("    Conflate emitted: $i")
        }
    }
        .conflate()
        .collect { value ->
            delay(150) // slow collector
            println("    Conflate collected: $value")
        }

    // --- collectLatest ---
    println("  collectLatest — cancel previous collection:")
    flow {
        emit("A"); delay(100)
        emit("B"); delay(100)
        emit("C")
    }
        .collectLatest { value ->
            println("    Started processing: $value")
            delay(200) // takes longer than emission interval
            println("    Finished processing: $value") // only C finishes
        }

    // --- Search-as-you-type pattern ---
    println("  Search-as-you-type pattern:")
    val searchQueries = flow {
        val queries = listOf("k", "ko", "kot", "kotl", "kotlin")
        for (query in queries) {
            delay(80) // simulated typing speed
            emit(query)
        }
    }

    searchQueries
        .debounce(150)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            flow {
                delay(100) // simulated network
                emit("Results for '$query'")
            }
        }
        .collect { println("    $it") }

    println()
}

// =====================================================================
//  SECTION 10: SUMMARY & INTERVIEW TIPS
// =====================================================================
//
//  FLOW CHEAT SHEET:
//  +--------------------------+------------------------------------------+
//  | Concept                  | Key Point                                |
//  +--------------------------+------------------------------------------+
//  | Cold Flow                | Executes on collect, per collector        |
//  | Hot Flow                 | Emits regardless of collectors            |
//  | StateFlow                | Hot, always has value, skips duplicates   |
//  | SharedFlow               | Hot, for events, configurable replay     |
//  | flowOn                   | Changes upstream dispatcher only         |
//  | buffer()                 | Concurrent emit/collect, no drops        |
//  | conflate()               | Drop intermediate when slow              |
//  | collectLatest            | Cancel previous collection block         |
//  | stateIn                  | Cold -> StateFlow (needs initial value)  |
//  | shareIn                  | Cold -> SharedFlow (configurable replay) |
//  | WhileSubscribed(5000)    | Best strategy for Android ViewModels     |
//  +--------------------------+------------------------------------------+
//
//  INTERVIEW QUESTIONS & ANSWERS:
//
//  Q: What is the difference between cold and hot flows?
//  A: Cold flows (flow { }) only start emitting when collected, and each
//     collector gets an independent execution. Hot flows (StateFlow,
//     SharedFlow) emit regardless of collectors and share emissions.
//
//  Q: How does flowOn work?
//  A: flowOn changes the dispatcher for all UPSTREAM operators. It does
//     NOT affect the collector or operators below it. Never use
//     withContext inside flow { } — use flowOn instead.
//
//  Q: StateFlow vs SharedFlow — when to use which?
//  A: StateFlow for state (UI state, loading indicators) — it always has
//     a value and skips duplicates. SharedFlow for events (navigation,
//     snackbar) — one-shot, configurable replay.
//
//  Q: What is backpressure and how does Flow handle it?
//  A: Backpressure is when the producer is faster than the consumer.
//     Flow handles it by suspending the emitter until the collector is
//     ready. You can customize with buffer(), conflate(), or collectLatest.
//
//  Q: How do you safely collect a flow in an Android Activity/Fragment?
//  A: Use repeatOnLifecycle(Lifecycle.State.STARTED) inside
//     lifecycleScope.launch { }. This automatically starts and stops
//     collection with the lifecycle, preventing leaks and wasted work.
//
//  Q: What is the search-as-you-type pattern?
//  A: debounce(300) -> distinctUntilChanged() -> flatMapLatest { search }.
//     debounce waits for a typing pause, distinctUntilChanged skips
//     duplicate queries, flatMapLatest cancels the previous search.
//
//  Q: Difference between flatMapConcat, flatMapMerge, and flatMapLatest?
//  A: flatMapConcat — sequential (waits for each inner flow to complete).
//     flatMapMerge — concurrent (collects all inner flows in parallel).
//     flatMapLatest — cancels previous inner flow on new emission.
//
//  Q: What does stateIn with WhileSubscribed(5000) do?
//  A: Converts a cold flow to StateFlow. Starts the upstream flow when
//     the first subscriber appears, stops 5 seconds after the last one
//     leaves. The 5-second window survives screen rotation so the flow
//     is not restarted unnecessarily.
//

fun printSummary() {
    println("--- Section 10: Summary & Interview Tips ---")
    println("  See comprehensive Q&A in source code comments above.")
    println("  Key patterns to remember:")
    println("    1. Cold flow = flow { }, lazy, per-collector execution")
    println("    2. StateFlow = state, SharedFlow = events")
    println("    3. flowOn = upstream only, never withContext in flow { }")
    println("    4. stateIn(WhileSubscribed(5000)) for Android ViewModels")
    println("    5. debounce + distinctUntilChanged + flatMapLatest = search")
    println("    6. buffer/conflate/collectLatest for backpressure")
    println()
}

// =====================================================================
//  MAIN — RUN ALL DEMOS
// =====================================================================

fun main() = runBlocking {
    println("============================================================")
    println("  KOTLIN FLOW — COMPREHENSIVE DEMO")
    println("============================================================")
    println()

    demoColdFlows()
    demoFlowOperators()
    demoTerminalOperators()
    demoFlowOn()
    demoStateFlow()
    demoSharedFlow()
    printComparisonTable()
    demoStateInShareIn()
    demoBackpressureAndBuffer()
    printSummary()

    println("============================================================")
    println("  ALL DEMOS COMPLETE")
    println("============================================================")
}
