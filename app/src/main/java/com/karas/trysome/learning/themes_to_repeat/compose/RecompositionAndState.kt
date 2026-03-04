package com.karas.trysome.learning.themes_to_repeat.compose

/**
 * ============================================================
 *  JETPACK COMPOSE — RECOMPOSITION & STATE
 * ============================================================
 *
 * What is Recomposition?
 *   When state that a Composable reads changes, Compose re-executes ONLY
 *   the composables that read that state. NOT the entire screen.
 *   This is called "smart recomposition" — Compose skips unchanged parts.
 *
 * Key rules:
 *   1. Composables can run in any order
 *   2. Composables can run in parallel
 *   3. Recomposition skips as many composables as possible
 *   4. Recomposition is optimistic (can be cancelled and restarted)
 *   5. Composable functions might run very frequently (every frame)
 *
 * ========================================
 *  STATE IN COMPOSE
 * ========================================
 *
 * remember — survives recomposition, lost on configuration change:
 *   var count by remember { mutableStateOf(0) }
 *
 * rememberSaveable — survives recomposition AND configuration change:
 *   var query by rememberSaveable { mutableStateOf("") }
 *
 * ViewModel state — survives recomposition + config change, lost on process death:
 *   val uiState by viewModel.state.collectAsStateWithLifecycle()
 *
 * Interview one-liner:
 *   "Recomposition re-executes only composables that read changed state. Use
 *    remember for UI state that survives recomposition, rememberSaveable for
 *    state that survives config changes, and ViewModel for app state."
 */

// ---- RECOMPOSITION EXAMPLE ----

/*
@Composable
fun CounterScreen() {
    var count by remember { mutableStateOf(0) }

    Column {
        Text("Count: $count")           // recomposes when count changes
        Text("Static text")             // NEVER recomposes — reads no state
        Button(onClick = { count++ }) {
            Text("Increment")           // recomposes (inside Button that has onClick)
        }
    }
}
*/

// ---- AVOIDING UNNECESSARY RECOMPOSITION ----

/*
// BAD — lambda creates new object every recomposition:
@Composable
fun UserList(users: List<User>) {
    LazyColumn {
        items(users) { user ->
            UserRow(
                user = user,
                onClick = { navigateTo(user.id) }  // new lambda every recomposition
            )
        }
    }
}

// GOOD — remember the lambda or use method reference:
@Composable
fun UserList(users: List<User>, onUserClick: (Int) -> Unit) {
    LazyColumn {
        items(users, key = { it.id }) { user ->  // key helps Compose track items
            UserRow(
                user = user,
                onClick = remember(user.id) { { onUserClick(user.id) } }
            )
        }
    }
}

// GOOD — use stable/immutable types:
// Compose skips recomposition if all parameters are "stable" and unchanged
@Immutable  // or @Stable — tells Compose this won't change
data class User(val id: Int, val name: String)
*/

// ---- STATE HOISTING PATTERN ----

/*
// Stateless composable — receives state, emits events:
@Composable
fun SearchBar(
    query: String,                    // state flows DOWN
    onQueryChange: (String) -> Unit   // events flow UP
) {
    TextField(value = query, onValueChange = onQueryChange)
}

// Stateful parent — owns the state:
@Composable
fun SearchScreen(viewModel: SearchViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()

    SearchBar(
        query = query,
        onQueryChange = viewModel::setQuery
    )
}
*/

// ---- remember vs rememberSaveable ----

/*
// remember — lost on rotation:
var count by remember { mutableStateOf(0) }

// rememberSaveable — survives rotation (saved to Bundle):
var count by rememberSaveable { mutableStateOf(0) }

// rememberSaveable with custom saver (for complex objects):
val user by rememberSaveable(stateSaver = autoSaver()) {
    mutableStateOf(User("Alice", 25))
}
*/

// ---- derivedStateOf — computed state ----

/*
@Composable
fun ItemList(items: List<String>) {
    // BAD — recomputes on every recomposition:
    val isEmpty = items.isEmpty()

    // GOOD — only recomputes when result actually changes:
    val isEmpty by remember { derivedStateOf { items.isEmpty() } }
    // items goes from [A,B] to [A,B,C] → isEmpty stays false → no recomposition

    if (isEmpty) {
        Text("No items")
    }
}
*/

// ---- KEY CONCEPT: Stability ----

/*
// Compose decides to skip recomposition based on parameter stability:

// STABLE (Compose can skip if unchanged):
// - Primitives (Int, String, Boolean, Float)
// - Lambda references
// - @Stable / @Immutable annotated classes
// - data class with only stable properties

// UNSTABLE (Compose always recomposes):
// - MutableList, MutableMap (mutable collections)
// - Classes from external libraries (Compose doesn't know if they're stable)
// - var properties

// Check stability: use Compose Compiler reports
// In build.gradle:
// kotlinOptions {
//     freeCompilerArgs += listOf(
//         "-P", "plugin:androidx.compose.compiler.plugins.kotlin:reportsDestination=..."
//     )
// }
*/
