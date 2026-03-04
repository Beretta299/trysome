package com.karas.trysome.learning.clean_architecture.analytics

import com.karas.trysome.learning.clean_architecture.data.datasource.FakeUserLocalDataSource
import com.karas.trysome.learning.clean_architecture.data.datasource.FakeUserRemoteDataSource
import com.karas.trysome.learning.clean_architecture.data.repository.UserRepositoryImpl
import com.karas.trysome.learning.clean_architecture.domain.usecase.GetUserUseCase
import com.karas.trysome.learning.clean_architecture.presentation.UserUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * =====================================================
 * ANALYTICS INTEGRATION — Putting it all together
 * =====================================================
 *
 * This file demonstrates how analytics integrates cleanly with
 * Clean Architecture, respecting the dependency rule at every layer.
 *
 * THE KEY INSIGHT:
 * Analytics is NOT just sprinkled everywhere randomly.
 * Each layer tracks its OWN concerns:
 *
 * ┌────────────────────────────────────────────────────────────────────┐
 * │                        ANALYTICS FLOW                              │
 * │                                                                    │
 * │  [User taps "Load User"]                                          │
 * │         │                                                          │
 * │         ▼                                                          │
 * │  ┌─────────────────────────────────────────────────────────────┐   │
 * │  │  PRESENTATION (ViewModel)                                   │   │
 * │  │  Tracks: "load_user_clicked", "screen_viewed",              │   │
 * │  │          "retry_clicked"                                    │   │
 * │  │  WHY: These are UI interactions — user behavior metrics     │   │
 * │  │  The ViewModel KNOWS the user tapped a button.              │   │
 * │  │  The UseCase does NOT know (and shouldn't care).            │   │
 * │  └──────────────────────┬──────────────────────────────────────┘   │
 * │                         │ calls UseCase                            │
 * │                         ▼                                          │
 * │  ┌─────────────────────────────────────────────────────────────┐   │
 * │  │  DOMAIN (UseCase)                                           │   │
 * │  │  Tracks: "item_viewed", "error_occurred"                    │   │
 * │  │  WHY: These are business outcomes — product metrics         │   │
 * │  │  The UseCase KNOWS a user was fetched or an error happened. │   │
 * │  │  The ViewModel just sees success/failure Result.            │   │
 * │  └──────────────────────┬──────────────────────────────────────┘   │
 * │                         │ calls Repository                         │
 * │                         ▼                                          │
 * │  ┌─────────────────────────────────────────────────────────────┐   │
 * │  │  DATA (Repository, DataSource)                              │   │
 * │  │  Tracks: NOTHING                                            │   │
 * │  │  WHY: Data layer IMPLEMENTS the AnalyticsTracker.           │   │
 * │  │  It knows HOW to send events (Firebase SDK calls),          │   │
 * │  │  not WHAT events to send. The "what" is decided above.      │   │
 * │  └─────────────────────────────────────────────────────────────┘   │
 * │                                                                    │
 * │  All layers depend on AnalyticsTracker INTERFACE (in Domain).      │
 * │  Only Data layer knows about FirebaseAnalytics SDK.                │
 * │  Dependency rule is never violated.                                │
 * └────────────────────────────────────────────────────────────────────┘
 *
 * DEPENDENCY FLOW:
 *   Presentation (calls) → AnalyticsTracker (interface, Domain) ← Data (implements)
 *   Domain (calls)       → AnalyticsTracker (interface, Domain)
 *
 * HILT DI WIRING (how it works in a real app):
 *
 *   @Module @InstallIn(SingletonComponent::class)
 *   object AnalyticsModule {
 *       @Provides @Singleton
 *       fun provideAnalyticsTracker(app: Application): AnalyticsTracker {
 *           // Data layer decides the implementation
 *           return CompositeAnalyticsTracker(listOf(
 *               FirebaseAnalyticsTracker(FirebaseAnalytics.getInstance(app)),
 *               AmplitudeAnalyticsTracker(Amplitude.getInstance(app))
 *           ))
 *       }
 *   }
 *
 *   // Then Hilt injects it automatically:
 *   @HiltViewModel
 *   class UserViewModel @Inject constructor(
 *       private val getUserUseCase: GetUserUseCase,     // has analytics inside
 *       private val analyticsTracker: AnalyticsTracker   // for UI events
 *   ) : ViewModel()
 */

/**
 * Simulates a ViewModel WITHOUT extending Android's ViewModel class.
 * This lets us run the demo without an Android runtime.
 *
 * In a real app, this would be the actual UserViewModel with viewModelScope.
 * Here we simulate the same flow manually to show the analytics integration.
 */
class DemoUserViewModel(
    private val getUserUseCase: GetUserUseCase,
    private val analyticsTracker: AnalyticsTracker
) {
    var currentState: UserUiState = UserUiState.Empty
        private set

    fun onScreenOpened() {
        // PRESENTATION event: user navigated to this screen
        analyticsTracker.trackScreen("UserScreen")
    }

    suspend fun loadUser(userId: String) {
        // PRESENTATION event: user tapped the button (UI interaction)
        analyticsTracker.trackEvent(
            "load_user_clicked",
            mapOf("user_id" to userId)
        )

        currentState = UserUiState.Loading
        println("[ViewModel] State -> Loading")

        // UseCase handles business logic AND tracks business events internally
        // ViewModel doesn't know or care what business events are tracked
        val result = getUserUseCase(userId)

        currentState = result.fold(
            onSuccess = { user ->
                println("[ViewModel] State -> Success(${user.name})")
                UserUiState.Success(user)
            },
            onFailure = { error ->
                println("[ViewModel] State -> Error(${error.message})")
                UserUiState.Error(error.message ?: "Unknown error")
            }
        )
    }

    suspend fun retryLoadUser(userId: String) {
        // PRESENTATION event: user tapped retry (different from initial load!)
        analyticsTracker.trackEvent(
            "retry_clicked",
            mapOf("user_id" to userId, "screen" to "UserScreen")
        )
        loadUser(userId)
    }
}

/**
 * Demonstration of the full Clean Architecture flow with analytics
 * wired through every layer.
 */
fun main() = runBlocking {
    println("=== Clean Architecture with Analytics Demo ===")
    println("Watch which layer tracks which events:\n")

    // =========================================================
    // SETUP (normally done by DI framework like Hilt)
    // =========================================================

    // Data layer: data sources
    val remoteDataSource = FakeUserRemoteDataSource()
    val localDataSource = FakeUserLocalDataSource()

    // Data layer: repository (no analytics — data layer doesn't track events)
    val userRepository = UserRepositoryImpl(remoteDataSource, localDataSource)

    // Data layer: analytics IMPLEMENTATION (knows HOW to send, not WHAT to send)
    val analytics: AnalyticsTracker = CompositeAnalyticsTracker(
        listOf(
            FirebaseAnalyticsTracker(),
            AmplitudeAnalyticsTracker()
        )
    )

    // Domain layer: use case receives analytics for BUSINESS event tracking
    val getUserUseCase = GetUserUseCase(userRepository, analytics)

    // Presentation layer: ViewModel receives analytics for UI event tracking
    val viewModel = DemoUserViewModel(getUserUseCase, analytics)

    // =========================================================
    // SCENARIO 1: User opens screen and loads a user successfully
    // =========================================================
    println("========== SCENARIO 1: Successful load ==========\n")

    // Step 1: User navigates to screen
    println(">> User opens UserScreen")
    viewModel.onScreenOpened()
    // Analytics: [Firebase] Screen: UserScreen        <- PRESENTATION tracks this
    // Analytics: [Amplitude] Screen: UserScreen       <- PRESENTATION tracks this

    println()

    // Step 2: User taps "Load User" button
    println(">> User taps 'Load User' for userId=1")
    viewModel.loadUser("1")
    // Analytics flow:
    // [Firebase]   "load_user_clicked" {user_id=1}    <- PRESENTATION tracks UI action
    // [Amplitude]  "load_user_clicked" {user_id=1}    <- PRESENTATION tracks UI action
    //   ... Repository fetches from remote, caches locally ...
    // [Firebase]   "item_viewed" {user_id=1, name=..} <- DOMAIN tracks business outcome
    // [Amplitude]  "item_viewed" {user_id=1, name=..} <- DOMAIN tracks business outcome

    println()

    // Step 3: Load same user again (cache hit — UseCase still tracks business event)
    println(">> User taps 'Load User' for userId=1 again (cache hit)")
    viewModel.loadUser("1")
    // Same analytics events fire, even from cache — the business event is the same

    // =========================================================
    // SCENARIO 2: User loads a non-existent user, then retries
    // =========================================================
    println("\n========== SCENARIO 2: Error + Retry ==========\n")

    // Step 1: Load non-existent user
    println(">> User taps 'Load User' for userId=999 (doesn't exist)")
    viewModel.loadUser("999")
    // Analytics flow:
    // [Firebase]   "load_user_clicked" {user_id=999}        <- PRESENTATION
    // [Firebase]   "error_occurred" {error=user_not_found}  <- DOMAIN
    //
    // Notice: ViewModel tracked the click, UseCase tracked the business error.
    // ViewModel doesn't duplicate the error tracking — that's UseCase's job.

    println()

    // Step 2: User taps Retry
    println(">> User taps 'Retry' for userId=999")
    viewModel.retryLoadUser("999")
    // Analytics flow:
    // [Firebase]   "retry_clicked" {user_id=999}            <- PRESENTATION (different event!)
    // [Firebase]   "load_user_clicked" {user_id=999}        <- PRESENTATION (from loadUser)
    // [Firebase]   "error_occurred" {error=user_not_found}  <- DOMAIN
    //
    // "retry_clicked" is separate from "load_user_clicked" because it tells us
    // the user experienced an error and tried again — important UX metric.

    // =========================================================
    // SUMMARY
    // =========================================================
    println("\n========== SUMMARY ==========")
    println()
    println("WHAT EACH LAYER TRACKED:")
    println()
    println("  Presentation (ViewModel):")
    println("    - trackScreen(\"UserScreen\")           -- screen navigation")
    println("    - trackEvent(\"load_user_clicked\")     -- button tap")
    println("    - trackEvent(\"retry_clicked\")         -- retry after error")
    println()
    println("  Domain (UseCase):")
    println("    - trackEvent(\"item_viewed\")           -- successful business outcome")
    println("    - trackEvent(\"error_occurred\")        -- business-level error")
    println()
    println("  Data (Repository, DataSource):")
    println("    - NOTHING tracked here                 -- only implements the tracker")
    println()
    println("KEY RULES:")
    println("  1. AnalyticsTracker INTERFACE lives in Domain (both layers can use it)")
    println("  2. AnalyticsTracker IMPLEMENTATION lives in Data (Firebase/Amplitude)")
    println("  3. ViewModel tracks WHAT the user did (UI events)")
    println("  4. UseCase tracks WHAT happened (business events)")
    println("  5. Data layer only knows HOW to send events, never WHAT to send")
    println("  6. Dependency rule is never violated!")
}
