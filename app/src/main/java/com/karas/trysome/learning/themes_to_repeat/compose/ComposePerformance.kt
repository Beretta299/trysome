package com.karas.trysome.learning.themes_to_repeat.compose

/**
 * ============================================================
 *  JETPACK COMPOSE — PERFORMANCE OPTIMIZATION
 * ============================================================
 *
 * Three phases of Compose rendering:
 *   1. Composition — WHAT to show (runs composable functions, builds UI tree)
 *   2. Layout — WHERE to place (measures and positions elements)
 *   3. Drawing — HOW to draw (renders pixels on screen)
 *
 * Performance goal: defer work to the latest possible phase.
 * Reading state in Drawing phase is better than in Composition phase.
 *
 * Interview one-liner:
 *   "Optimize Compose by: using keys in LazyColumn, ensuring class stability,
 *    deferring state reads to later phases with lambda-based modifiers,
 *    and using derivedStateOf to reduce unnecessary recompositions."
 */

// ---- LAZY COLUMN BEST PRACTICES ----

/*
// ALWAYS use key for stable identity:
LazyColumn {
    items(users, key = { it.id }) { user ->
        UserRow(user)
    }
}
// Without key: item recomposition on any list change
// With key: Compose tracks items across changes, animates correctly

// Use contentType for heterogeneous lists:
LazyColumn {
    items(feed, key = { it.id }, contentType = { it.type }) { item ->
        when (item) {
            is TextPost -> TextPostRow(item)
            is ImagePost -> ImagePostRow(item)
        }
    }
}
*/

// ---- STABILITY & SKIPPING ----

/*
// Compose skips recomposition if ALL parameters are stable and unchanged.

// STABLE — Compose can compare and skip:
data class User(val id: Int, val name: String)  // all vals, primitive types → stable

// UNSTABLE — Compose always recomposes:
data class UserWithList(val id: Int, val friends: List<String>)
// List is considered unstable by default (could be MutableList)

// Fix 1: Use @Immutable annotation
@Immutable
data class UserWithList(val id: Int, val friends: List<String>)

// Fix 2: Use kotlinx.collections.immutable
data class UserWithList(val id: Int, val friends: ImmutableList<String>)

// Fix 3: Use @Stable for class that notifies Compose of changes
@Stable
class CounterState {
    var count by mutableStateOf(0)
}
*/

// ---- DEFER STATE READS ----

/*
// BAD — reads scroll offset during Composition phase:
@Composable
fun Header(scrollState: ScrollState) {
    val offset = scrollState.value  // read in Composition → recomposes on every scroll pixel
    Box(modifier = Modifier.offset(y = (-offset).dp))
}

// GOOD — defer read to Layout phase using lambda modifier:
@Composable
fun Header(scrollState: ScrollState) {
    Box(modifier = Modifier.offset {
        IntOffset(0, -scrollState.value)  // read in Layout phase → no recomposition
    })
}

// GOOD — graphicsLayer for Drawing phase:
@Composable
fun AnimatedItem(alpha: () -> Float) {
    Box(modifier = Modifier.graphicsLayer {
        this.alpha = alpha()  // read in Drawing phase — cheapest
    })
}
*/

// ---- remember AND derivedStateOf ----

/*
// Expensive computation — remember it:
@Composable
fun SortedList(items: List<Item>) {
    val sortedItems = remember(items) {
        items.sortedBy { it.name }  // only re-sorts when items changes
    }
}

// Boolean derived from list — derivedStateOf:
@Composable
fun ItemScreen(items: List<Item>) {
    val showButton by remember {
        derivedStateOf { items.size > 10 }
    }
    // showButton only triggers recomposition when crossing the threshold
    // NOT on every item addition
}
*/

// ---- AVOID COMMON MISTAKES ----

/*
// BAD — creating objects in composition:
@Composable
fun Screen() {
    val paint = Paint()  // new object EVERY recomposition
    val formatter = DateFormatter()  // new object EVERY recomposition
}

// GOOD:
@Composable
fun Screen() {
    val paint = remember { Paint() }
    val formatter = remember { DateFormatter() }
}

// BAD — passing unstable lambda:
items.forEach { item ->
    ItemRow(onClick = { viewModel.select(item.id) })  // new lambda per recomposition
}

// GOOD — stable reference:
items.forEach { item ->
    val onClick = remember(item.id) { { viewModel.select(item.id) } }
    ItemRow(onClick = onClick)
}
*/

// ---- PROFILING TOOLS ----

/*
// 1. Layout Inspector — see recomposition counts live in Android Studio
//    Turn on: "Show Recomposition Counts" in Layout Inspector settings

// 2. Compose Compiler Reports — check stability of your classes:
//    build.gradle.kts:
//    composeCompiler {
//        reportsDestination = layout.buildDirectory.dir("compose_reports")
//    }
//    Run: ./gradlew assembleDebug
//    Check: build/compose_reports/ for stability info

// 3. Benchmarking with Macrobenchmark:
//    Measures real startup time, scroll performance, frame timing
*/
