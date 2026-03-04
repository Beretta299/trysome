package com.karas.trysome.learning.clean_architecture.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.karas.trysome.learning.clean_architecture.analytics.AnalyticsTracker
import com.karas.trysome.learning.clean_architecture.domain.model.User
import com.karas.trysome.learning.clean_architecture.domain.usecase.GetUserUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * =====================================================
 * PRESENTATION LAYER — ViewModel
 * =====================================================
 *
 * The ViewModel is the bridge between UI (Compose/XML) and Domain (Use Cases).
 *
 * Responsibilities:
 * - Call Use Cases to get/modify data
 * - Map domain models to UI state
 * - Manage UI state (loading, success, error)
 * - Handle user interactions (button clicks, text input)
 * - Survive configuration changes
 *
 * RULES:
 * - ViewModel depends on DOMAIN layer (Use Cases, Models) — NOT on Data layer
 * - ViewModel should NOT reference Android Views, Context, or Activity
 * - Expose UI state via StateFlow (preferred) or LiveData
 * - Use viewModelScope for coroutines
 *
 * ANALYTICS IN VIEWMODEL:
 * ViewModel tracks UI/PRESENTATION events — things the user does on screen:
 * - "screen_viewed" — user navigated to this screen
 * - "load_user_clicked" — user tapped the load button
 * - "retry_clicked" — user tapped retry after an error
 *
 * These are NOT business events (those belong in the UseCase).
 * AnalyticsTracker interface is from Domain layer, so this is legal:
 *   Presentation ViewModel → Domain AnalyticsTracker interface
 *   (Presentation depends on Domain — allowed by dependency rule)
 *
 * WHO TRACKS WHAT:
 * ┌─────────────┬──────────────────────────────────────────────┐
 * │ Layer       │ What it tracks                               │
 * ├─────────────┼──────────────────────────────────────────────┤
 * │ Presentation│ UI events: screen views, button clicks,      │
 * │ (ViewModel) │ navigation, user interactions                 │
 * ├─────────────┼──────────────────────────────────────────────┤
 * │ Domain      │ Business events: item viewed, order placed,   │
 * │ (UseCase)   │ user fetched, validation errors               │
 * ├─────────────┼──────────────────────────────────────────────┤
 * │ Data        │ Nothing! Data layer IMPLEMENTS the tracker,   │
 * │             │ it doesn't CALL it. It only knows HOW to send │
 * │             │ events to Firebase/Amplitude, not WHAT to send.│
 * └─────────────┴──────────────────────────────────────────────┘
 *
 * In a real app with Hilt:
 * @HiltViewModel
 * class UserViewModel @Inject constructor(
 *     private val getUserUseCase: GetUserUseCase,
 *     private val analyticsTracker: AnalyticsTracker
 * ) : ViewModel()
 */

// UI State — sealed interface for type-safe state management
sealed interface UserUiState {
    data object Loading : UserUiState
    data class Success(val user: User) : UserUiState
    data class Error(val message: String) : UserUiState
    data object Empty : UserUiState
}

class UserViewModel(
    private val getUserUseCase: GetUserUseCase,
    private val analyticsTracker: AnalyticsTracker
) : ViewModel() {

    // Private mutable state — only ViewModel can modify
    private val _uiState = MutableStateFlow<UserUiState>(UserUiState.Empty)

    // Public read-only state — UI observes this
    val uiState: StateFlow<UserUiState> = _uiState.asStateFlow()

    /**
     * Called when user navigates to this screen.
     * This is a PRESENTATION event — tracked in ViewModel, not UseCase.
     */
    fun onScreenOpened() {
        analyticsTracker.trackScreen("UserScreen")
    }

    /**
     * Load a user by ID.
     * Demonstrates the analytics split:
     * - ViewModel tracks the UI action ("load_user_clicked") — user tapped a button
     * - UseCase tracks the business outcome ("item_viewed" or "error_occurred") — what happened
     */
    fun loadUser(userId: String) {
        // Track UI event: user initiated the action (Presentation responsibility)
        analyticsTracker.trackEvent(
            "load_user_clicked",
            mapOf("user_id" to userId)
        )

        _uiState.value = UserUiState.Loading

        viewModelScope.launch {
            // UseCase handles business logic AND tracks business events internally
            // ViewModel doesn't need to know what business events are tracked
            val result = getUserUseCase(userId)

            _uiState.value = result.fold(
                onSuccess = { user ->
                    UserUiState.Success(user)
                },
                onFailure = { error ->
                    UserUiState.Error(error.message ?: "Unknown error")
                }
            )
        }
    }

    /**
     * Called when user taps Retry after an error.
     * Another PRESENTATION event — we track the retry action separately
     * from the initial load, because it tells us about user experience.
     */
    fun retryLoadUser(userId: String) {
        // Track UI event: user retried after failure (useful for UX metrics)
        analyticsTracker.trackEvent(
            "retry_clicked",
            mapOf("user_id" to userId, "screen" to "UserScreen")
        )

        // Reuse the same loading logic
        loadUser(userId)
    }
}

/**
 * USAGE IN COMPOSE:
 *
 * @Composable
 * fun UserScreen(viewModel: UserViewModel = hiltViewModel()) {
 *     val uiState by viewModel.uiState.collectAsState()
 *
 *     // Track screen view when the composable first appears
 *     LaunchedEffect(Unit) {
 *         viewModel.onScreenOpened()
 *     }
 *
 *     when (val state = uiState) {
 *         is UserUiState.Empty -> {
 *             Button(onClick = { viewModel.loadUser("1") }) {
 *                 Text("Load User")
 *             }
 *         }
 *         is UserUiState.Loading -> {
 *             CircularProgressIndicator()
 *         }
 *         is UserUiState.Success -> {
 *             Text("Name: ${state.user.name}")
 *             Text("Email: ${state.user.email}")
 *         }
 *         is UserUiState.Error -> {
 *             Text("Error: ${state.message}", color = Color.Red)
 *             Button(onClick = { viewModel.retryLoadUser("1") }) {
 *                 Text("Retry")
 *             }
 *         }
 *     }
 * }
 *
 * ANALYTICS FLOW FOR A SINGLE USER ACTION:
 *
 * User taps "Load User" button
 *     |
 *     v
 * [ViewModel] tracks "load_user_clicked"        <- UI event (Presentation)
 *     |
 *     v
 * [UseCase] calls repository.getUser()
 *     |
 *     v (success)
 * [UseCase] tracks "item_viewed"                 <- Business event (Domain)
 *     |
 *     v
 * [ViewModel] updates UI state to Success
 *
 * Both events go through the same AnalyticsTracker interface,
 * which is implemented by FirebaseAnalyticsTracker in the Data layer.
 * But the DECISION of what to track lives in different layers.
 *
 * WHY sealed interface FOR UI STATE?
 * - Exhaustive `when` — compiler ensures all states are handled
 * - Type-safe — each state carries only relevant data
 * - No impossible states — can't have loading=true AND error != null
 * - Clear state machine — easy to reason about transitions
 *
 * INTERVIEW TIP:
 * Q: "Why doesn't ViewModel depend on the Data layer directly?"
 * A: To maintain separation of concerns and testability.
 *    ViewModel only knows about Use Cases and domain models.
 *    This means you can swap the data implementation without
 *    touching any ViewModel code. It also makes ViewModels
 *    easy to unit test with fake use cases.
 *
 * Q: "Where do you put analytics tracking in Clean Architecture?"
 * A: The analytics INTERFACE lives in Domain (it's a business contract).
 *    The IMPLEMENTATION lives in Data (Firebase/Amplitude are details).
 *    UI events are tracked in Presentation (ViewModel).
 *    Business events are tracked in Domain (UseCase).
 *    Data layer only implements the tracker — it never decides what to track.
 */
