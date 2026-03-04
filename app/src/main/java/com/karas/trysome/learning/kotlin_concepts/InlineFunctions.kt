package com.karas.trysome.learning.kotlin_concepts

import kotlin.system.measureTimeMillis

/**
 * =====================================================
 * INLINE FUNCTIONS IN KOTLIN — Complete Guide
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Inline functions are a powerful Kotlin feature that eliminates lambda allocation
 * overhead and enables features like reified type parameters. Understanding inline
 * is key for writing performant higher-order functions and custom DSLs.
 *
 * WHAT YOU'LL LEARN:
 * - What `inline` does and why it matters for lambdas
 * - `reified` type parameters — only possible with inline
 * - `noinline` — opting specific lambdas out of inlining
 * - `crossinline` — preventing non-local returns
 * - When to use and when NOT to use inline
 * - Real-world examples from stdlib and custom code
 *
 * COMPLEMENTS: NonLocalReturns.kt (covers return behavior in detail)
 *
 * HOW INLINE WORKS (conceptually):
 *
 *   // Source code:
 *   inline fun execute(block: () -> Unit) {
 *       println("Before")
 *       block()
 *       println("After")
 *   }
 *
 *   fun caller() {
 *       execute { println("Hello") }
 *   }
 *
 *   // After inlining (what compiler actually generates):
 *   fun caller() {
 *       println("Before")     // ← copied from execute()
 *       println("Hello")      // ← copied from lambda
 *       println("After")      // ← copied from execute()
 *   }
 *
 * The function body AND the lambda body are copied to the call site.
 * No Function object is created. No virtual call overhead.
 */

// =====================================================
// 1. BASIC INLINE — Avoiding Lambda Object Allocation
// =====================================================

/**
 * WITHOUT inline: each lambda creates an anonymous class instance (object allocation).
 * WITH inline: lambda code is copied to call site (zero allocation).
 *
 * This matters in hot paths (loops, frequently-called functions).
 */

// Non-inline version — creates Function0 object each call
fun executeNonInline(block: () -> Unit) {
    block()
}

// Inline version — lambda body is copied to call site
inline fun executeInline(block: () -> Unit) {
    block()
}

/**
 * What the compiler generates (simplified):
 *
 * Non-inline call:
 *   executeNonInline(new Function0() {
 *       public void invoke() {
 *           System.out.println("Hello");
 *       }
 *   });
 *
 * Inline call:
 *   System.out.println("Hello");  // Just the lambda body, directly
 */
fun demonstrateBasicInline() {
    println("--- Basic Inline ---")

    // Non-inline: allocates Function object
    executeNonInline { println("Non-inline call") }

    // Inline: no allocation, code is copied here
    executeInline { println("Inline call — no object created") }

    // Performance difference visible in tight loops
    val nonInlineTime = measureTimeMillis {
        repeat(1_000_000) {
            executeNonInline { it + 1 }
        }
    }

    val inlineTime = measureTimeMillis {
        repeat(1_000_000) {
            executeInline { it + 1 }
        }
    }

    println("Non-inline: ${nonInlineTime}ms, Inline: ${inlineTime}ms")
    println("(Inline is typically faster due to no object allocation)")
}

// =====================================================
// 2. INLINE WITH MULTIPLE LAMBDAS
// =====================================================

/**
 * When an inline function takes multiple lambdas,
 * ALL of them are inlined by default.
 */
inline fun measure(
    setup: () -> Unit,
    action: () -> Unit,
    teardown: () -> Unit
) {
    setup()
    val time = measureTimeMillis { action() }
    teardown()
    println("Action took ${time}ms")
}

fun demonstrateMultipleLambdas() {
    println("\n--- Multiple Lambdas ---")
    measure(
        setup = { println("Setting up...") },
        action = {
            Thread.sleep(50)
            println("Doing work...")
        },
        teardown = { println("Cleaning up...") }
    )
}

// =====================================================
// 3. REIFIED TYPE PARAMETERS — Only with inline
// =====================================================

/**
 * Problem: Due to type erasure, you can't access generic type info at runtime.
 * Solution: `reified` + `inline` preserves the actual type at the call site.
 *
 * WHY IT WORKS: Since the function body is copied to the call site,
 * the compiler knows the actual type and can substitute it directly.
 *
 * Without reified:
 *   fun <T> isType(value: Any): Boolean = value is T  // ❌ "Cannot check for erased type"
 *
 * With reified:
 *   inline fun <reified T> isType(value: Any): Boolean = value is T  // ✅ Works!
 */

// Type checking with reified
inline fun <reified T> isInstanceOf(value: Any): Boolean {
    return value is T  // ✅ Only possible with reified
}

// Getting class reference with reified
inline fun <reified T> printTypeName() {
    println("Type: ${T::class.simpleName}")  // ✅ Can access T::class
}

// Filtering by type with reified
inline fun <reified T> List<Any>.filterByType(): List<T> {
    return filterIsInstance<T>()  // Uses reified under the hood
}

// Real-world: JSON parsing helper (conceptual)
// inline fun <reified T> Gson.fromJson(json: String): T {
//     return fromJson(json, T::class.java)  // No need to pass Class<T>
// }

fun demonstrateReified() {
    println("\n--- Reified Type Parameters ---")

    // Type checking
    println("42 is String: ${isInstanceOf<String>(42)}")       // false
    println("42 is Int: ${isInstanceOf<Int>(42)}")             // true
    println("\"hi\" is String: ${isInstanceOf<String>("hi")}") // true

    // Class reference
    printTypeName<String>()  // "Type: String"
    printTypeName<Int>()     // "Type: Int"

    // Filtering by type
    val mixed: List<Any> = listOf(1, "hello", 2.0, "world", 3, true)
    val strings: List<String> = mixed.filterByType()
    val ints: List<Int> = mixed.filterByType()
    println("Strings: $strings") // [hello, world]
    println("Ints: $ints")       // [1, 3]
}

// =====================================================
// 4. NOINLINE — Opting out of inlining for a lambda
// =====================================================

/**
 * `noinline` prevents a specific lambda parameter from being inlined.
 *
 * WHY NEEDED:
 * - Inlined lambdas cannot be stored in variables or passed to non-inline functions
 * - If you need to store a lambda, mark it noinline
 * - noinline lambdas ARE allocated as objects (like normal lambdas)
 *
 * TRADE-OFF: noinline lambda loses the performance benefit of inlining
 */

// Only `action` is inlined; `callback` can be stored
inline fun performWithCallback(
    action: () -> Unit,
    noinline callback: () -> Unit  // Not inlined — can be stored/passed
) {
    action()  // Inlined at call site
    storeCallback(callback)  // ✅ OK: callback is an object, can be passed
}

// Can't accept an inlined lambda — only regular function objects
fun storeCallback(callback: () -> Unit) {
    // Could store in a list, variable, etc.
    println("Callback stored")
    callback()
}

fun demonstrateNoinlineInline() {
    println("\n--- noinline ---")

    performWithCallback(
        action = { println("Inlined action") },
        callback = { println("Noinline callback (stored as object)") }
    )

    // WHY can't inlined lambdas be stored?
    // Because they don't exist as objects — they're code that gets copied.
    // You can't store "copied code" in a variable. You need an actual object.
}

// =====================================================
// 5. CROSSINLINE — Prevent non-local returns
// =====================================================

/**
 * `crossinline` marks a lambda that IS inlined but CANNOT use non-local returns.
 *
 * WHY NEEDED:
 * When your inline function passes the lambda to a different execution context
 * (another lambda, a Runnable, a callback), non-local returns would be dangerous
 * or impossible. `crossinline` prevents them.
 *
 * RULE: Use crossinline when the lambda is called from a different context
 * than the inline function itself.
 *
 * See NonLocalReturns.kt for detailed return behavior.
 */

// Without crossinline, this wouldn't compile because `action`
// is used inside a non-inlined context (the Runnable lambda)
inline fun runOnNewThread(crossinline action: () -> Unit) {
    val runnable = Runnable {
        action()  // Called from Runnable context, not directly
    }
    Thread(runnable).start()
}

// Another example: crossinline in a builder pattern
inline fun buildString(crossinline init: StringBuilder.() -> Unit): String {
    val sb = StringBuilder()
    // init is used inside apply's lambda — different context
    sb.apply { init() }
    return sb.toString()
}

fun demonstrateCrossinlineInline() {
    println("\n--- crossinline ---")

    runOnNewThread {
        println("Running on thread: ${Thread.currentThread().name}")
        // return  // ❌ COMPILE ERROR: non-local return not allowed with crossinline
        // return@runOnNewThread  // ✅ Labeled return is fine
    }

    Thread.sleep(100)  // Wait for thread

    val text = buildString {
        append("Hello ")
        append("from crossinline!")
    }
    println("Built string: $text")
}

// =====================================================
// 6. WHEN TO USE / WHEN NOT TO USE INLINE
// =====================================================

/**
 * WHEN TO USE inline:
 *
 * ✅ Function takes lambda parameters (avoids object allocation)
 * ✅ Need reified type parameters
 * ✅ Performance-critical paths with lambda parameters
 * ✅ Short utility functions (measureTimeMillis, synchronized, etc.)
 * ✅ DSL builders where you want non-local returns to work
 *
 * WHEN NOT TO USE inline:
 *
 * ❌ Function has NO lambda parameters (no benefit, just code bloat)
 * ❌ Large function body (copied at every call site → bigger APK)
 * ❌ Recursive functions (can't inline recursive calls)
 * ❌ Function is called from many places AND has large body
 *
 * CODE SIZE TRADE-OFF:
 * Each call site gets a COPY of the function body + lambda body.
 * Small functions → insignificant size increase
 * Large functions → potentially significant APK size increase
 *
 * ┌────────────────────────────────┬─────────────────┐
 * │ Scenario                       │ Use inline?      │
 * ├────────────────────────────────┼─────────────────┤
 * │ Takes lambda, small body       │ ✅ Yes           │
 * │ Takes lambda, large body       │ ⚠️ Maybe (perf) │
 * │ No lambda, no reified          │ ❌ No            │
 * │ Needs reified type parameter   │ ✅ Yes (required)│
 * │ Recursive function             │ ❌ No            │
 * │ Called from very few places     │ ✅ Yes           │
 * └────────────────────────────────┴─────────────────┘
 */

// BAD: inline without lambda parameters — just bloats code
// inline fun add(a: Int, b: Int): Int = a + b  // Don't do this

// GOOD: inline with lambda parameter — avoids allocation
inline fun <T> withLock(lock: Any, action: () -> T): T {
    synchronized(lock) {
        return action()
    }
}

// =====================================================
// 7. REAL-WORLD EXAMPLES FROM KOTLIN STDLIB
// =====================================================

/**
 * Many stdlib functions are inline:
 *
 * - let, run, with, apply, also — scope functions
 * - map, filter, forEach, fold — collection operations
 * - measureTimeMillis, measureNanoTime — timing utilities
 * - synchronized — thread safety
 * - require, check — validation
 * - lazy — property delegation (partially)
 *
 * These are all small functions that take lambdas — perfect for inline.
 */

// Custom example: retry mechanism (inline for performance)
inline fun <T> retry(
    times: Int = 3,
    block: (attempt: Int) -> T
): T {
    var lastException: Exception? = null
    repeat(times) { attempt ->
        try {
            return block(attempt)
        } catch (e: Exception) {
            lastException = e
            println("Attempt ${attempt + 1} failed: ${e.message}")
        }
    }
    throw lastException ?: IllegalStateException("Retry failed")
}

// Custom DSL builder with inline
class HtmlBuilder {
    private val elements = mutableListOf<String>()

    fun tag(name: String, content: String) {
        elements.add("<$name>$content</$name>")
    }

    fun build(): String = elements.joinToString("\n")
}

inline fun html(init: HtmlBuilder.() -> Unit): String {
    return HtmlBuilder().apply(init).build()
}

fun demonstrateRealWorldExamples() {
    println("\n--- Real-World Examples ---")

    // retry
    var counter = 0
    val result = retry(times = 3) { attempt ->
        counter++
        if (counter < 3) throw RuntimeException("Not yet (attempt $attempt)")
        "Success on attempt $attempt"
    }
    println("Retry result: $result")

    // DSL builder
    val page = html {
        tag("h1", "Welcome")
        tag("p", "This is a paragraph")
        tag("footer", "Copyright 2024")
    }
    println("HTML:\n$page")

    // measureTimeMillis (stdlib inline)
    val elapsed = measureTimeMillis {
        Thread.sleep(50)
    }
    println("Elapsed: ${elapsed}ms")
}

// =====================================================
// 8. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * INLINE CHEAT SHEET:
 *
 * ┌─────────────┬───────────────────────────────────────────────────────┐
 * │ Keyword     │ What it does                                          │
 * ├─────────────┼───────────────────────────────────────────────────────┤
 * │ inline      │ Copies function + lambda bodies to call site          │
 * │ noinline    │ Exempts a specific lambda from inlining               │
 * │ crossinline │ Inlines lambda but forbids non-local returns          │
 * │ reified     │ Preserves type parameter info at runtime (needs inline)│
 * └─────────────┴───────────────────────────────────────────────────────┘
 *
 * KEY INTERVIEW POINTS:
 *
 * Q: "What does the inline keyword do?"
 * A: Copies the function body and its lambda arguments to the call site.
 *    This avoids creating Function objects for lambdas (no heap allocation).
 *
 * Q: "What is reified and why does it need inline?"
 * A: Reified preserves generic type information at runtime, bypassing type erasure.
 *    It needs inline because the actual type is substituted at the call site
 *    during compilation. Without inlining, the type info would be erased.
 *
 * Q: "What's the difference between noinline and crossinline?"
 * A: noinline: lambda is NOT inlined at all (compiled as regular object).
 *    crossinline: lambda IS inlined but cannot use non-local returns.
 *    Use noinline when you need to store/pass the lambda.
 *    Use crossinline when the lambda runs in a different context.
 *
 * Q: "When should you NOT use inline?"
 * A: When there are no lambda parameters (no benefit, just code duplication),
 *    for large function bodies (APK size bloat), and for recursive functions.
 *
 * Q: "What happens if you inline a large function called from many places?"
 * A: The function body is duplicated at every call site, increasing APK/binary size.
 *    The compiler may warn about this. For large functions, the allocation cost
 *    of a lambda object is negligible compared to the function's execution time.
 */

fun main() {
    println("=== Inline Functions ===\n")

    demonstrateBasicInline()
    demonstrateMultipleLambdas()
    demonstrateReified()
    demonstrateNoinlineInline()
    demonstrateCrossinlineInline()
    demonstrateRealWorldExamples()
}
