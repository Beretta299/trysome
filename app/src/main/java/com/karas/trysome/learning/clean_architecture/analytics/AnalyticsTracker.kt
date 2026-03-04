package com.karas.trysome.learning.clean_architecture.analytics

/**
 * =====================================================
 * ANALYTICS — Clean Integration
 * =====================================================
 *
 * THE PROBLEM:
 * Analytics touches every layer — you track UI events, business events, and data events.
 * How do you add analytics without violating the dependency rule?
 *
 * THE SOLUTION:
 * Apply Dependency Inversion to analytics too!
 *
 * 1. Define analytics INTERFACE in the Domain layer
 *    (since business events are defined there)
 *
 * 2. IMPLEMENT the interface in the Data layer
 *    (actual Firebase/Amplitude/Mixpanel calls)
 *
 * 3. CALL analytics from Presentation layer
 *    (user interactions) and Domain layer (business events)
 *
 * DEPENDENCY FLOW:
 *   Presentation → AnalyticsTracker (interface, in Domain) ← Data (implementation)
 */

// =====================================================
// 1. ANALYTICS INTERFACE — Lives in Domain layer
// =====================================================

/**
 * This interface belongs in the DOMAIN layer because:
 * - Business events are domain concepts (order_placed, user_upgraded)
 * - Domain use cases might need to track events
 * - It has no Android/framework dependencies
 */
interface AnalyticsTracker {
    fun trackEvent(name: String, properties: Map<String, String> = emptyMap())
    fun trackScreen(screenName: String)
    fun setUserProperty(key: String, value: String)
    fun setUserId(userId: String?)
}

// Predefined event names (also in domain — they're business concepts)
object AnalyticsEvents {
    const val USER_LOGGED_IN = "user_logged_in"
    const val USER_LOGGED_OUT = "user_logged_out"
    const val ITEM_VIEWED = "item_viewed"
    const val ITEM_PURCHASED = "item_purchased"
    const val SEARCH_PERFORMED = "search_performed"
    const val ERROR_OCCURRED = "error_occurred"
}

// =====================================================
// 2. ANALYTICS IMPLEMENTATION — Lives in Data layer
// =====================================================

/**
 * Concrete implementation that wraps the actual analytics SDK.
 * In a real app, this would call Firebase Analytics, Amplitude, etc.
 *
 * This class lives in the DATA layer because:
 * - It depends on a third-party SDK (Firebase)
 * - It's an implementation detail of how tracking works
 * - Domain layer shouldn't know about Firebase
 */
class FirebaseAnalyticsTracker : AnalyticsTracker {
    override fun trackEvent(name: String, properties: Map<String, String>) {
        // In real app: firebaseAnalytics.logEvent(name, bundleOf(*properties...))
        println("[Firebase] Event: $name, properties: $properties")
    }

    override fun trackScreen(screenName: String) {
        // In real app: firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, ...)
        println("[Firebase] Screen: $screenName")
    }

    override fun setUserProperty(key: String, value: String) {
        // In real app: firebaseAnalytics.setUserProperty(key, value)
        println("[Firebase] User property: $key = $value")
    }

    override fun setUserId(userId: String?) {
        // In real app: firebaseAnalytics.setUserId(userId)
        println("[Firebase] User ID: $userId")
    }
}

// You can easily swap implementations:
class AmplitudeAnalyticsTracker : AnalyticsTracker {
    override fun trackEvent(name: String, properties: Map<String, String>) {
        println("[Amplitude] Event: $name, properties: $properties")
    }

    override fun trackScreen(screenName: String) {
        println("[Amplitude] Screen: $screenName")
    }

    override fun setUserProperty(key: String, value: String) {
        println("[Amplitude] User property: $key = $value")
    }

    override fun setUserId(userId: String?) {
        println("[Amplitude] User ID: $userId")
    }
}

// Composite tracker — sends to multiple analytics services
class CompositeAnalyticsTracker(
    private val trackers: List<AnalyticsTracker>
) : AnalyticsTracker {
    override fun trackEvent(name: String, properties: Map<String, String>) {
        trackers.forEach { it.trackEvent(name, properties) }
    }

    override fun trackScreen(screenName: String) {
        trackers.forEach { it.trackScreen(screenName) }
    }

    override fun setUserProperty(key: String, value: String) {
        trackers.forEach { it.setUserProperty(key, value) }
    }

    override fun setUserId(userId: String?) {
        trackers.forEach { it.setUserId(userId) }
    }
}
