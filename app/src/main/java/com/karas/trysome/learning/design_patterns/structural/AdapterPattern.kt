package com.karas.trysome.learning.design_patterns.structural

/**
 * =====================================================
 * ADAPTER PATTERN
 * =====================================================
 *
 * PROBLEM: You have two incompatible interfaces that need to work together.
 * You can't modify the existing code (third-party library, legacy system).
 *
 * SOLUTION: Create a wrapper (adapter) that translates one interface to another.
 * Think of a power adapter — US plug → EU socket.
 *
 * ANDROID CONNECTION: RecyclerView.Adapter is literally this pattern!
 * It adapts your data (List<Item>) to the RecyclerView's expected interface.
 */

// =====================================================
// 1. CLASS ADAPTER — The concept
// =====================================================

// Existing interface (the "socket" you have)
interface OldAnalytics {
    fun trackEvent(eventName: String, params: Map<String, Any>)
    fun setUserId(id: String)
}

// New interface your code expects (the "plug" you want to use)
interface NewAnalytics {
    fun logEvent(name: String, properties: Map<String, String>)
    fun identify(userId: String, traits: Map<String, String>)
}

// Third-party SDK that implements OldAnalytics
class FirebaseAnalyticsSDK : OldAnalytics {
    override fun trackEvent(eventName: String, params: Map<String, Any>) {
        println("Firebase: tracking '$eventName' with $params")
    }

    override fun setUserId(id: String) {
        println("Firebase: userId set to '$id'")
    }
}

// ADAPTER — wraps OldAnalytics to look like NewAnalytics
class AnalyticsAdapter(
    private val oldAnalytics: OldAnalytics
) : NewAnalytics {

    override fun logEvent(name: String, properties: Map<String, String>) {
        // Translate: Map<String, String> → Map<String, Any>
        val params: Map<String, Any> = properties
        oldAnalytics.trackEvent(name, params)
    }

    override fun identify(userId: String, traits: Map<String, String>) {
        oldAnalytics.setUserId(userId)
        // Log traits as an event since old SDK doesn't support traits directly
        if (traits.isNotEmpty()) {
            oldAnalytics.trackEvent("user_traits", traits)
        }
    }
}

// =====================================================
// 2. RECYCLER VIEW ADAPTER — Real Android example
// =====================================================

/**
 * Simplified RecyclerView.Adapter concept.
 *
 * The PROBLEM RecyclerView.Adapter solves:
 * - RecyclerView knows how to scroll, recycle, and layout views
 * - But it doesn't know about YOUR data (users, products, messages)
 * - The Adapter translates your data into something RecyclerView understands
 *
 * Your Data (List<User>) ←→ [Adapter] ←→ RecyclerView (Views)
 */

// Simulating RecyclerView's expected interface
abstract class SimpleAdapter<T> {
    protected val items = mutableListOf<T>()

    abstract fun onCreateViewHolder(): String
    abstract fun onBindViewHolder(position: Int): String

    fun getItemCount(): Int = items.size

    fun submitList(newItems: List<T>) {
        items.clear()
        items.addAll(newItems)
    }
}

// Your data model
data class User(val name: String, val email: String, val avatarUrl: String?)

// Your adapter — translates User data to "view" representation
class UserAdapter : SimpleAdapter<User>() {
    override fun onCreateViewHolder(): String = "UserViewHolder(inflated layout)"

    override fun onBindViewHolder(position: Int): String {
        val user = items[position]
        return "Bind: name=${user.name}, email=${user.email}, avatar=${user.avatarUrl ?: "default"}"
    }
}

// =====================================================
// 3. EXTENSION FUNCTION AS ADAPTER
// =====================================================

/**
 * Kotlin extension functions can serve as lightweight adapters,
 * converting one type to another without wrapper classes.
 */
data class ApiUser(val id: Int, val firstName: String, val lastName: String, val emailAddress: String)
data class DomainUser(val id: Int, val fullName: String, val email: String)

// Extension function adapter — converts API model to domain model
fun ApiUser.toDomainUser(): DomainUser = DomainUser(
    id = id,
    fullName = "$firstName $lastName",
    email = emailAddress
)

fun main() {
    println("=== Adapter Pattern ===")
    val firebase = FirebaseAnalyticsSDK()
    val analytics: NewAnalytics = AnalyticsAdapter(firebase)

    analytics.logEvent("button_click", mapOf("button_id" to "submit"))
    analytics.identify("user_123", mapOf("plan" to "premium"))

    println("\n=== RecyclerView-style Adapter ===")
    val adapter = UserAdapter()
    adapter.submitList(listOf(
        User("Alice", "alice@example.com", "https://avatar.com/alice"),
        User("Bob", "bob@example.com", null)
    ))
    println(adapter.onCreateViewHolder())
    for (i in 0 until adapter.getItemCount()) {
        println(adapter.onBindViewHolder(i))
    }

    println("\n=== Extension Function Adapter ===")
    val apiUser = ApiUser(1, "Alice", "Smith", "alice.smith@example.com")
    val domainUser = apiUser.toDomainUser()
    println("API: $apiUser")
    println("Domain: $domainUser")
}
