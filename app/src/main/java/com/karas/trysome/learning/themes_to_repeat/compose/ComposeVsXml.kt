package com.karas.trysome.learning.themes_to_repeat.compose

/**
 * ============================================================
 *  JETPACK COMPOSE vs XML (View System)
 * ============================================================
 *
 * Common interview question: "Why Compose? When would you still use XML?"
 *
 * Comparison:
 *   +--------------------+----------------------------+------------------------+
 *   |                    | Compose                    | XML (View System)      |
 *   +--------------------+----------------------------+------------------------+
 *   | UI definition      | Kotlin functions           | XML + Kotlin/Java      |
 *   | State management   | Declarative (state → UI)   | Imperative (find+set)  |
 *   | Preview            | @Preview annotation        | Layout editor          |
 *   | Reusability        | Composable functions       | Custom Views/Fragments |
 *   | Theming            | MaterialTheme              | styles.xml / themes    |
 *   | Animation          | animate*AsState, Transition| ObjectAnimator, MotionLayout |
 *   | Lists              | LazyColumn/LazyRow         | RecyclerView + Adapter |
 *   | Navigation         | NavHost + routes           | NavGraph + Fragments   |
 *   | Learning curve     | Kotlin-only                | XML + Kotlin + binding |
 *   | Interop            | AndroidView composable     | ComposeView in XML     |
 *   | Maturity           | Modern, evolving           | Battle-tested, stable  |
 *   +--------------------+----------------------------+------------------------+
 *
 * When to use Compose:
 *   - New projects (Google's recommended approach since 2023)
 *   - Dynamic UI with lots of state changes
 *   - Need rapid iteration and previews
 *   - Team knows Kotlin well
 *
 * When XML might still make sense:
 *   - Legacy project with massive XML codebase (migration cost)
 *   - Complex MotionLayout animations (Compose catching up)
 *   - WebView or MapView heavy screens (easier in XML)
 *   - Team not yet trained on Compose
 *
 * Interop — you don't have to choose one:
 *   - ComposeView: embed Compose in XML layout
 *   - AndroidView: embed XML View in Compose
 *   - Gradual migration is the recommended approach
 *
 * Interview one-liner:
 *   "Compose is declarative UI in pure Kotlin — state drives UI automatically.
 *    XML is imperative — you manually find views and set values. Compose is
 *    Google's recommended approach for new development, but interop allows
 *    gradual migration of existing XML apps."
 */

// ---- IMPERATIVE (XML) vs DECLARATIVE (Compose) ----

/*
// XML way (imperative):
// 1. Define layout in XML
// 2. Find view: val textView = findViewById<TextView>(R.id.name)
// 3. Set value: textView.text = user.name
// 4. When data changes: manually update textView.text again

// Compose way (declarative):
// 1. Define UI as function of state
// 2. When state changes — Compose handles the update automatically
@Composable
fun UserCard(user: User) {
    Text(user.name)  // always shows current user.name
}
*/

// ---- INTEROP: Compose inside XML ----

/*
// In XML layout:
// <androidx.compose.ui.platform.ComposeView
//     android:id="@+id/compose_view"
//     android:layout_width="match_parent"
//     android:layout_height="wrap_content" />

// In Activity/Fragment:
val composeView = findViewById<ComposeView>(R.id.compose_view)
composeView.setContent {
    MaterialTheme {
        MyComposable()
    }
}
*/

// ---- INTEROP: XML View inside Compose ----

/*
@Composable
fun MapScreen() {
    AndroidView(
        factory = { context ->
            MapView(context).apply {
                onCreate(null)
                getMapAsync { googleMap ->
                    // configure map
                }
            }
        },
        update = { mapView ->
            // called on recomposition
        }
    )
}
*/
