package com.karas.trysome.learning.themes_to_repeat.architecture

/**
 * ============================================================
 *  VIEWMODEL — How It Works Internally
 * ============================================================
 *
 * How ViewModel survives configuration changes:
 *   1. Activity implements ViewModelStoreOwner
 *   2. ViewModelStore = HashMap<String, ViewModel> — holds all ViewModels
 *   3. Before rotation: framework saves ViewModelStore in NonConfigurationInstances
 *      (held by ActivityThread's ActivityClientRecord — in memory, NOT serialized)
 *   4. After rotation: new Activity gets same ViewModelStore back
 *   5. ViewModelProvider checks store: exists → return cached, doesn't → create new
 *
 * What it survives and what it doesn't:
 *   +---------------------+--------------------+
 *   | Scenario            | ViewModel alive?   |
 *   +---------------------+--------------------+
 *   | Rotation            | Yes                |
 *   | Language change      | Yes                |
 *   | Dark mode toggle     | Yes                |
 *   | Back press (finish)  | No → onCleared()   |
 *   | Process death        | No — use SavedState |
 *   | finish() called      | No → onCleared()   |
 *   +---------------------+--------------------+
 *
 * Scoping:
 *   by viewModels()          — scoped to this Activity/Fragment
 *   by activityViewModels()  — scoped to Activity (shared between Fragments)
 *   by navGraphViewModels()  — scoped to navigation graph
 *   Hilt: @ViewModelScoped   — scoped to ViewModel lifecycle
 *
 * Interview one-liner:
 *   "ViewModel is stored in ViewModelStore — a HashMap held in memory by the
 *    framework via NonConfigurationInstances. It's NOT serialized. On rotation,
 *    the new Activity gets the same store back. Dies on finish() or process death."
 */
