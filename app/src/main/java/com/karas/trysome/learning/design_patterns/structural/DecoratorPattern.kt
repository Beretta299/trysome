package com.karas.trysome.learning.design_patterns.structural

/**
 * =====================================================
 * DECORATOR PATTERN
 * =====================================================
 *
 * PROBLEM: You want to add behavior to objects dynamically,
 * without modifying their class or creating tons of subclasses.
 *
 * SOLUTION: Wrap the object in a decorator that implements the same interface
 * and adds new behavior before/after delegating to the wrapped object.
 *
 * ANALOGY: Like adding toppings to a pizza — each topping wraps the base
 * and adds its own cost/description, but the pizza interface stays the same.
 *
 * ANDROID: ContextWrapper decorates Context; Java I/O uses decorators extensively
 * (BufferedReader decorates Reader, GZIPInputStream decorates InputStream).
 */

// =====================================================
// 1. THE CONCEPT — Coffee shop example
// =====================================================

interface Coffee {
    fun cost(): Double
    fun description(): String
}

// Base coffee
class SimpleCoffee : Coffee {
    override fun cost(): Double = 2.00
    override fun description(): String = "Simple coffee"
}

// Decorator base — implements Coffee by delegating to wrapped instance
abstract class CoffeeDecorator(
    protected val coffee: Coffee
) : Coffee {
    override fun cost(): Double = coffee.cost()
    override fun description(): String = coffee.description()
}

// Concrete decorators — each adds behavior
class MilkDecorator(coffee: Coffee) : CoffeeDecorator(coffee) {
    override fun cost(): Double = super.cost() + 0.50
    override fun description(): String = "${super.description()}, milk"
}

class SugarDecorator(coffee: Coffee) : CoffeeDecorator(coffee) {
    override fun cost(): Double = super.cost() + 0.25
    override fun description(): String = "${super.description()}, sugar"
}

class WhipCreamDecorator(coffee: Coffee) : CoffeeDecorator(coffee) {
    override fun cost(): Double = super.cost() + 0.75
    override fun description(): String = "${super.description()}, whip cream"
}

// =====================================================
// 2. PRACTICAL EXAMPLE — Logging decorator for API calls
// =====================================================

interface ApiService {
    fun fetchUser(id: Int): String
    fun fetchPosts(userId: Int): List<String>
}

class RealApiService : ApiService {
    override fun fetchUser(id: Int): String = "User(id=$id, name=Alice)"
    override fun fetchPosts(userId: Int): List<String> = listOf("Post 1", "Post 2")
}

// Logging decorator — adds logging without modifying RealApiService
class LoggingApiService(
    private val delegate: ApiService
) : ApiService {
    override fun fetchUser(id: Int): String {
        println("[LOG] fetchUser($id) called")
        val result = delegate.fetchUser(id)
        println("[LOG] fetchUser($id) returned: $result")
        return result
    }

    override fun fetchPosts(userId: Int): List<String> {
        println("[LOG] fetchPosts($userId) called")
        val result = delegate.fetchPosts(userId)
        println("[LOG] fetchPosts($userId) returned ${result.size} posts")
        return result
    }
}

// Caching decorator — adds caching without modifying RealApiService
class CachingApiService(
    private val delegate: ApiService
) : ApiService {
    private val userCache = mutableMapOf<Int, String>()

    override fun fetchUser(id: Int): String {
        return userCache.getOrPut(id) {
            println("[CACHE] Cache miss for user $id, fetching...")
            delegate.fetchUser(id)
        }
    }

    override fun fetchPosts(userId: Int): List<String> {
        // Posts aren't cached in this example
        return delegate.fetchPosts(userId)
    }
}

// =====================================================
// 3. KOTLIN BY DELEGATION — Simplest decorator syntax
// =====================================================

/**
 * Kotlin's `by` keyword makes decorators trivially easy.
 * It auto-generates delegation code for all interface methods.
 * You only override what you want to change.
 */
class TimingApiService(
    private val delegate: ApiService
) : ApiService by delegate {  // ← `by delegate` auto-delegates all methods

    // Only override what we want to add timing to
    override fun fetchUser(id: Int): String {
        val start = System.nanoTime()
        val result = delegate.fetchUser(id)
        val elapsed = (System.nanoTime() - start) / 1_000_000
        println("[TIMING] fetchUser took ${elapsed}ms")
        return result
    }

    // fetchPosts is auto-delegated — no override needed
}

/**
 * ANDROID USE CASES:
 *
 * 1. ContextWrapper (Android SDK):
 *    ContextWrapper wraps a Context and delegates all calls.
 *    ContextThemeWrapper adds theme behavior on top.
 *    Activity extends ContextThemeWrapper — it's decorators all the way!
 *
 * 2. OkHttp Interceptors:
 *    Interceptors are decorators for the HTTP call chain.
 *    Each adds behavior (logging, auth, caching) and delegates to the next.
 *
 * 3. Java I/O Streams:
 *    val reader = BufferedReader(InputStreamReader(FileInputStream("file.txt")))
 *    // FileInputStream → InputStreamReader → BufferedReader (decorator chain)
 */

fun main() {
    println("=== Coffee Decorator ===")
    var coffee: Coffee = SimpleCoffee()
    println("${coffee.description()} = $${coffee.cost()}")

    coffee = MilkDecorator(coffee)
    println("${coffee.description()} = $${coffee.cost()}")

    coffee = SugarDecorator(coffee)
    println("${coffee.description()} = $${coffee.cost()}")

    coffee = WhipCreamDecorator(coffee)
    println("${coffee.description()} = $${coffee.cost()}")

    println("\n=== API Decorator Stack ===")
    val api: ApiService = LoggingApiService(
        CachingApiService(
            RealApiService()
        )
    )
    api.fetchUser(1)
    api.fetchUser(1)  // Second call hits cache
    api.fetchPosts(1)

    println("\n=== Kotlin by Delegation ===")
    val timedApi: ApiService = TimingApiService(RealApiService())
    timedApi.fetchUser(42)
    timedApi.fetchPosts(42)  // Auto-delegated, no timing
}
