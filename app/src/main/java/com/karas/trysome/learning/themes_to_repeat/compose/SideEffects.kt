package com.karas.trysome.learning.themes_to_repeat.compose

/**
 * ============================================================
 *  JETPACK COMPOSE — SIDE EFFECTS
 * ============================================================
 *
 * What is a side effect in Compose?
 *   Any change that's visible outside the scope of a composable function.
 *   Composables should be side-effect free for predictable recomposition.
 *   When you need side effects, use dedicated APIs.
 *
 * ========================================
 *  SIDE EFFECT APIs
 * ========================================
 *
 * LaunchedEffect(key) — launch coroutine, re-launch when key changes
 * DisposableEffect(key) — setup + cleanup, re-run when key changes
 * SideEffect — runs on every successful recomposition (no coroutine)
 * rememberCoroutineScope() — scope for launching from callbacks
 * produceState — convert external state to Compose State
 * snapshotFlow — convert Compose State to Flow
 * rememberUpdatedState — reference latest value in long-lived effect
 *
 * Interview one-liner:
 *   "Side effect APIs bridge Compose with imperative code. LaunchedEffect for
 *    coroutines tied to composition lifecycle, DisposableEffect for setup+cleanup,
 *    SideEffect for non-suspend code on every recomposition."
 */

// ---- LaunchedEffect — coroutine tied to composition ----

/*
@Composable
fun UserScreen(userId: Int) {
    // Launches when userId changes, cancels previous coroutine
    LaunchedEffect(userId) {
        viewModel.loadUser(userId)  // suspend function
    }

    // Launch once (Unit key = never re-launches):
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ShowSnackbar -> snackbarHostState.showSnackbar(event.message)
                is Navigate -> navController.navigate(event.route)
            }
        }
    }
}
*/

// ---- DisposableEffect — setup + cleanup ----

/*
@Composable
fun LocationTracker() {
    val context = LocalContext.current

    DisposableEffect(Unit) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE)
                as LocationManager
        val listener = LocationListener { location ->
            // handle location
        }

        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER, 1000L, 10f, listener
        )

        onDispose {
            // CLEANUP — called when composable leaves composition
            locationManager.removeUpdates(listener)
        }
    }
}

// Lifecycle observer with DisposableEffect:
@Composable
fun LifecycleAwareEffect(onStart: () -> Unit, onStop: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> onStart()
                Lifecycle.Event.ON_STOP -> onStop()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
*/

// ---- SideEffect — every successful recomposition ----

/*
@Composable
fun AnalyticsScreen(screenName: String) {
    // Runs on every successful recomposition — sync with non-Compose code
    SideEffect {
        analytics.setCurrentScreen(screenName)
    }
}
*/

// ---- rememberCoroutineScope — for callbacks ----

/*
@Composable
fun SnackbarScreen() {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Button(onClick = {
        // Can't use LaunchedEffect in onClick — use scope instead
        scope.launch {
            snackbarHostState.showSnackbar("Hello!")
        }
    }) {
        Text("Show Snackbar")
    }
}
*/

// ---- produceState — convert external source to State ----

/*
@Composable
fun NetworkImage(url: String): State<ImageResult> {
    return produceState<ImageResult>(initialValue = ImageResult.Loading, url) {
        val image = loadImage(url)  // suspend
        value = ImageResult.Success(image)
    }
}
*/

// ---- snapshotFlow — convert Compose State to Flow ----

/*
@Composable
fun ScrollTracker(listState: LazyListState) {
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index ->
                analytics.trackScroll(index)
            }
    }
}
*/

// ---- rememberUpdatedState — latest value in long-lived lambda ----

/*
@Composable
fun Timer(onTimeout: () -> Unit) {
    // Problem: if onTimeout lambda changes during the delay,
    // LaunchedEffect still has the old reference

    val currentOnTimeout by rememberUpdatedState(onTimeout)

    LaunchedEffect(Unit) {  // runs once
        delay(10_000)
        currentOnTimeout()  // always calls the LATEST onTimeout
    }
}
*/

// ---- WHEN TO USE WHICH ----

/*
 * +---------------------------+-------------------------------------------+
 * | Need                      | Use                                       |
 * +---------------------------+-------------------------------------------+
 * | One-time load / API call  | LaunchedEffect(key)                       |
 * | Observe Flow events       | LaunchedEffect(Unit) { flow.collect {} }  |
 * | Register/unregister       | DisposableEffect + onDispose              |
 * | Sync to analytics/logging | SideEffect                                |
 * | Launch from onClick       | rememberCoroutineScope                    |
 * | Convert callback to State | produceState                              |
 * | Convert State to Flow     | snapshotFlow                              |
 * | Capture latest callback   | rememberUpdatedState                      |
 * +---------------------------+-------------------------------------------+
 */
