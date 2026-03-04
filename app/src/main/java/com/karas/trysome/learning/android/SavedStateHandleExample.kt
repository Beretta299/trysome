package com.karas.trysome.learning.android

import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

/**
 * =====================================================
 * SAVEDSTATEHANDLE — Surviving Process Death
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Android can kill your app's process at any time when it's in the background.
 * When the user returns, the system recreates the Activity but your ViewModel
 * is GONE — along with all its data. SavedStateHandle solves this.
 *
 * WHAT YOU'LL LEARN:
 * - What SavedStateHandle is and how it works
 * - SavedStateHandle.getLiveData() and getStateFlow()
 * - Comparison with onSaveInstanceState
 * - When to use which approach for state preservation
 *
 * PROCESS DEATH SCENARIO:
 *
 *   1. User opens your app -> Activity created -> ViewModel created
 *   2. User presses Home -> App goes to background
 *   3. System needs memory -> KILLS your app's process
 *   4. User returns to app -> Activity RECREATED -> ViewModel RECREATED
 *
 *   Without SavedStateHandle:  ViewModel data = LOST
 *   With SavedStateHandle:     ViewModel data = RESTORED
 *
 * HOW IT WORKS INTERNALLY:
 * - SavedStateHandle uses the Activity's SavedStateRegistry
 * - Data is serialized to a Bundle before process death
 * - On recreation, the Bundle is passed to the new ViewModel
 * - Supports the same types as Bundle (primitives, Parcelable, Serializable, etc.)
 */

// =====================================================
// 1. BASIC SAVEDSTATEHANDLE USAGE
// =====================================================

/**
 * ViewModel with SavedStateHandle — the modern way to survive process death.
 *
 * SavedStateHandle is automatically provided by the framework.
 * Just declare it as a constructor parameter.
 *
 * In your Activity/Fragment, use the default ViewModelProvider:
 *   val viewModel: SearchViewModel by viewModels()
 *
 * The framework automatically provides SavedStateHandle with any saved state.
 */
class SearchViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        // Key constants — prevent typos and enable easy refactoring
        private const val KEY_SEARCH_QUERY = "search_query"
        private const val KEY_SELECTED_TAB = "selected_tab"
        private const val KEY_SCROLL_POSITION = "scroll_position"
    }

    // --- Method 1: Direct get/set ---
    // Simple but doesn't provide reactivity

    fun getSearchQuery(): String? {
        return savedStateHandle.get<String>(KEY_SEARCH_QUERY)
        // Returns null if never set or if key doesn't exist
    }

    fun setSearchQuery(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
        // Automatically saved to Bundle for process death survival
    }

    // --- Method 2: getLiveData() ---
    // Returns a MutableLiveData that automatically persists

    val searchQueryLiveData: LiveData<String> =
        savedStateHandle.getLiveData(KEY_SEARCH_QUERY, "")
    // Default value "" used if no saved state exists
    // Any changes to this LiveData are automatically persisted!

    fun updateSearchQuery(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
        // This updates the LiveData AND persists the value
    }

    // --- Method 3: getStateFlow() ---
    // Returns a StateFlow — preferred for Compose and modern code

    val searchQueryFlow: StateFlow<String> =
        savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, "")
    // Same as getLiveData but returns StateFlow instead
    // Works great with Compose: val query by viewModel.searchQueryFlow.collectAsState()

    // --- Saving complex state ---

    val selectedTab: StateFlow<Int> =
        savedStateHandle.getStateFlow(KEY_SELECTED_TAB, 0)

    val scrollPosition: StateFlow<Int> =
        savedStateHandle.getStateFlow(KEY_SCROLL_POSITION, 0)

    fun selectTab(tabIndex: Int) {
        savedStateHandle[KEY_SELECTED_TAB] = tabIndex
    }

    fun saveScrollPosition(position: Int) {
        savedStateHandle[KEY_SCROLL_POSITION] = position
    }
}

// =====================================================
// 2. SUPPORTED DATA TYPES
// =====================================================

/**
 * SavedStateHandle supports the same types as Bundle:
 *
 * Primitives: Int, Long, Float, Double, Boolean, Byte, Char, Short
 * String
 * Parcelable and Serializable objects
 * Arrays of the above
 * ArrayList<String>, ArrayList<Parcelable>
 * Bundle
 * Binder (IBinder)
 * Size, SizeF
 *
 * Custom objects without Parcelable/Serializable — will crash at runtime!
 * Large data (strict 1MB Bundle limit shared across ALL saved state)
 *
 * BEST PRACTICE: Save minimal state — IDs, scroll positions, user input.
 * Don't save full API responses or large lists.
 */

// Example: Saving individual fields for non-Parcelable state
class FilterViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val KEY_FILTER_CATEGORY = "filter_category"
        private const val KEY_FILTER_MIN_PRICE = "filter_min_price"
        private const val KEY_FILTER_MAX_PRICE = "filter_max_price"
    }

    val category: StateFlow<String> =
        savedStateHandle.getStateFlow(KEY_FILTER_CATEGORY, "All")

    val minPrice: StateFlow<Int> =
        savedStateHandle.getStateFlow(KEY_FILTER_MIN_PRICE, 0)

    val maxPrice: StateFlow<Int> =
        savedStateHandle.getStateFlow(KEY_FILTER_MAX_PRICE, 1000)

    fun updateFilter(category: String, minPrice: Int, maxPrice: Int) {
        savedStateHandle[KEY_FILTER_CATEGORY] = category
        savedStateHandle[KEY_FILTER_MIN_PRICE] = minPrice
        savedStateHandle[KEY_FILTER_MAX_PRICE] = maxPrice
    }
}

// =====================================================
// 3. SAVEDSTATEHANDLE vs ONSAVEINSTANCESTATE
// =====================================================

/**
 * COMPARISON:
 *
 * ┌──────────────────────┬─────────────────────────┬──────────────────────────┐
 * │                      │ onSaveInstanceState     │ SavedStateHandle         │
 * ├──────────────────────┼─────────────────────────┼──────────────────────────┤
 * │ Where                │ Activity/Fragment       │ ViewModel                │
 * │ Lifecycle awareness  │ Manual                  │ Automatic                │
 * │ Reactivity           │ No                      │ LiveData / StateFlow     │
 * │ Data types           │ Bundle types            │ Same Bundle types        │
 * │ Config changes       │ Survives                │ Survives                 │
 * │ Process death        │ Survives                │ Survives                 │
 * │ ViewModel scope      │ N/A (Activity scope)    │ Tied to ViewModel        │
 * │ Compose friendly     │ Not really              │ StateFlow works great    │
 * │ Size limit           │ 1MB (shared)            │ 1MB (shared, same pool)  │
 * │ When saved           │ onSaveInstanceState()   │ Automatic                │
 * │ Navigation args      │ Manual                  │ Auto-populated           │
 * └──────────────────────┴─────────────────────────┴──────────────────────────┘
 *
 * RECOMMENDATION:
 * Use SavedStateHandle for:
 * - Search queries, filter selections, scroll positions
 * - Selected tab, expanded/collapsed state
 * - Form input that user typed
 * - Any UI state that should survive process death
 *
 * Use onSaveInstanceState for:
 * - Legacy code that hasn't migrated to ViewModel
 * - State that truly belongs to the View layer (rare)
 */

// =====================================================
// 4. SAVEDSTATEHANDLE WITH NAVIGATION
// =====================================================

/**
 * When using Jetpack Navigation, SavedStateHandle is automatically
 * populated with navigation arguments!
 *
 * NavGraph destination:
 *   composable("detail/{userId}") { ... }
 *
 * ViewModel:
 *   class DetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
 *       val userId: String = savedStateHandle["userId"]!!
 *       // Automatically extracted from navigation arguments
 *   }
 *
 * This replaces the old pattern of passing arguments through Bundle manually.
 */
class DetailViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Navigation arguments are automatically available
    val userId: String = checkNotNull(savedStateHandle["userId"]) {
        "userId argument is required"
    }

    // You can also save additional state alongside navigation args
    val isExpanded: StateFlow<Boolean> =
        savedStateHandle.getStateFlow("is_expanded", false)

    fun toggleExpanded() {
        val current = savedStateHandle.get<Boolean>("is_expanded") ?: false
        savedStateHandle["is_expanded"] = !current
    }
}

// =====================================================
// 5. COMPLETE EXAMPLE — Form with SavedStateHandle
// =====================================================

/**
 * Real-world example: A form that survives process death.
 * User fills in name, email, message — all preserved automatically.
 */
class ContactFormViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val KEY_NAME = "form_name"
        private const val KEY_EMAIL = "form_email"
        private const val KEY_MESSAGE = "form_message"
        private const val KEY_AGREE_TERMS = "form_agree_terms"
    }

    // Each field automatically persists and restores
    val name: StateFlow<String> = savedStateHandle.getStateFlow(KEY_NAME, "")
    val email: StateFlow<String> = savedStateHandle.getStateFlow(KEY_EMAIL, "")
    val message: StateFlow<String> = savedStateHandle.getStateFlow(KEY_MESSAGE, "")
    val agreeToTerms: StateFlow<Boolean> = savedStateHandle.getStateFlow(KEY_AGREE_TERMS, false)

    fun updateName(value: String) { savedStateHandle[KEY_NAME] = value }
    fun updateEmail(value: String) { savedStateHandle[KEY_EMAIL] = value }
    fun updateMessage(value: String) { savedStateHandle[KEY_MESSAGE] = value }
    fun toggleAgreeToTerms() {
        savedStateHandle[KEY_AGREE_TERMS] = !(agreeToTerms.value)
    }

    fun clearForm() {
        savedStateHandle[KEY_NAME] = ""
        savedStateHandle[KEY_EMAIL] = ""
        savedStateHandle[KEY_MESSAGE] = ""
        savedStateHandle[KEY_AGREE_TERMS] = false
    }

    /**
     * Usage in Compose:
     *
     * @Composable
     * fun ContactFormScreen(viewModel: ContactFormViewModel = viewModel()) {
     *     val name by viewModel.name.collectAsState()
     *     val email by viewModel.email.collectAsState()
     *     val message by viewModel.message.collectAsState()
     *     val agreeToTerms by viewModel.agreeToTerms.collectAsState()
     *
     *     Column {
     *         TextField(value = name, onValueChange = viewModel::updateName)
     *         TextField(value = email, onValueChange = viewModel::updateEmail)
     *         TextField(value = message, onValueChange = viewModel::updateMessage)
     *         Checkbox(checked = agreeToTerms, onCheckedChange = { viewModel.toggleAgreeToTerms() })
     *         Button(onClick = { viewModel.clearForm() }) { Text("Clear") }
     *     }
     *
     *     // All fields survive:
     *     // - Screen rotation (config change)
     *     // - Process death (user switches apps, system kills process)
     *     // - Navigation back and forward
     * }
     */
}

// =====================================================
// 6. WHAT TO SAVE WHERE — Decision Guide
// =====================================================

/**
 * DECISION GUIDE — Where should state live?
 *
 * ┌─────────────────────────┬────────────────────┬───────────────┬──────────────┐
 * │ State Type              │ ViewModel field    │ SavedState    │ Database/API │
 * │                         │ (in-memory)        │ Handle        │ (persistent) │
 * ├─────────────────────────┼────────────────────┼───────────────┼──────────────┤
 * │ API response cache      │ Yes (re-fetch OK)  │ No            │ Yes (cache)  │
 * │ User's search query     │ Yes                │ Yes           │ No           │
 * │ Scroll position         │ Yes                │ Yes           │ No           │
 * │ Selected tab            │ Yes                │ Yes           │ No           │
 * │ Form input              │ Yes                │ Yes           │ No           │
 * │ User profile            │ Yes (cache)        │ No (too big?) │ Yes (source) │
 * │ App settings            │ No                 │ No            │ Yes (prefs)  │
 * │ Loading/error states    │ Yes (re-derive)    │ No            │ No           │
 * │ Navigation arguments    │ Yes (via SSH)      │ Yes (auto)    │ No           │
 * │ Dialog open/closed      │ Yes                │ Yes           │ No           │
 * └─────────────────────────┴────────────────────┴───────────────┴──────────────┘
 *
 * RULE OF THUMB:
 * - If losing it annoys the user -> SavedStateHandle
 * - If it can be re-fetched -> ViewModel field (re-fetch on recreation)
 * - If it must persist across app installs -> Database/SharedPreferences
 *
 * INTERVIEW TIPS:
 *
 * Q: "How does SavedStateHandle survive process death?"
 * A: It uses the Activity's SavedStateRegistry to serialize data to a Bundle.
 *    The Bundle is saved by the system before process death, and passed back
 *    when the Activity is recreated.
 *
 * Q: "What's the size limit?"
 * A: ~1MB total for ALL saved state in the transaction (shared between
 *    onSaveInstanceState, SavedStateHandle, and Fragment arguments).
 *    Only save minimal UI state, not full data sets.
 *
 * Q: "Does SavedStateHandle survive configuration changes?"
 * A: Yes, but it's not needed for that — ViewModel already survives config changes.
 *    SavedStateHandle specifically addresses PROCESS DEATH.
 */
