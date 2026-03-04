package com.karas.trysome.learning.kotlin_concepts

/**
 * =====================================================
 * KOTLIN SCOPE FUNCTIONS — Complete Guide
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Scope functions (let, run, with, apply, also) are used everywhere in Kotlin.
 * They make code more concise and expressive. Knowing when to use each one
 * is a common interview topic and essential for idiomatic Kotlin.
 *
 * WHAT YOU'LL LEARN:
 * - All 5 scope functions and their differences
 * - Decision table: which one to use when
 * - Null-safety patterns with scope functions
 * - Common mistakes and anti-patterns
 *
 * DECISION TABLE:
 *
 * ┌──────────┬─────────────────┬──────────────────┬──────────────────────────┐
 * │ Function │ Object ref      │ Return value     │ Best for                 │
 * ├──────────┼─────────────────┼──────────────────┼──────────────────────────┤
 * │ let      │ it (lambda arg) │ Lambda result    │ Null checks, transforms  │
 * │ run      │ this (receiver) │ Lambda result    │ Config + compute result  │
 * │ with     │ this (receiver) │ Lambda result    │ Grouping calls on object │
 * │ apply    │ this (receiver) │ Context object   │ Object configuration     │
 * │ also     │ it (lambda arg) │ Context object   │ Side effects, logging    │
 * └──────────┴─────────────────┴──────────────────┴──────────────────────────┘
 *
 * KEY DISTINCTIONS:
 * - "it" vs "this": `it` = explicit name, `this` = implicit receiver
 * - Lambda result vs Context object: what gets returned
 *
 * MEMORY TRICK:
 * - Returns context object: apply, also (the "a" functions)
 * - Returns lambda result: let, run, with (the others)
 * - Uses "it": let, also (both have "l" in them... ok, just "let" does)
 * - Uses "this": run, with, apply (receiver-style)
 */

// =====================================================
// 1. LET — null-safe calls, scoping, transformation
// =====================================================

/**
 * `let` — executes a block with the object as `it`.
 * Returns the LAMBDA RESULT (not the object).
 *
 * SIGNATURE: public inline fun <T, R> T.let(block: (T) -> R): R
 *
 * USE WHEN:
 * - Null-safe operations: obj?.let { ... }
 * - Scoping: limit variable scope
 * - Transformation: convert object to something else
 */
fun demonstrateLet() {
    println("--- let ---")

    // USE CASE 1: Null-safe calls (most common usage)
    val name: String? = "Kotlin"
    val length = name?.let {
        println("Name is not null: $it")
        it.length  // This is the return value of let
    }
    println("Length: $length") // 5

    val nullName: String? = null
    val nullLength = nullName?.let {
        it.length  // This block never executes
    }
    println("Null length: $nullLength") // null

    // USE CASE 2: Scoping — limiting variable visibility
    val numbers = listOf(1, 2, 3, 4, 5)
    numbers.filter { it > 2 }.let { filtered ->
        // `filtered` only exists in this scope
        println("Filtered: $filtered")
        println("Count: ${filtered.size}")
    }

    // USE CASE 3: Transformation
    val formattedName = "  kotlin  ".let {
        it.trim().replaceFirstChar { c -> c.uppercase() }
    }
    println("Formatted: $formattedName") // "Kotlin"

    // USE CASE 4: Chaining with let (use sparingly)
    val result = "Hello"
        .let { it.uppercase() }
        .let { "$it WORLD" }
    println("Chained let: $result") // "HELLO WORLD"
}

// =====================================================
// 2. RUN — object config + compute result
// =====================================================

/**
 * `run` — executes a block with the object as `this` (receiver).
 * Returns the LAMBDA RESULT.
 *
 * SIGNATURE: public inline fun <T, R> T.run(block: T.() -> R): R
 * NON-EXTENSION: public inline fun <R> run(block: () -> R): R
 *
 * USE WHEN:
 * - Object configuration AND computing a result from it
 * - You need `this` context (can access properties/methods directly)
 * - Non-extension version: running a block of code that returns a result
 */
fun demonstrateRun() {
    println("\n--- run ---")

    // USE CASE 1: Config + compute (extension function form)
    val greeting = StringBuilder().run {
        append("Hello, ")    // `this` is the StringBuilder — no need for `it.append()`
        append("World!")
        toString()            // Return value — the built string
    }
    println("Run result: $greeting") // "Hello, World!"

    // USE CASE 2: Non-extension form — execute a code block
    val hexColor = run {
        val red = 255
        val green = 128
        val blue = 0
        String.format("#%02X%02X%02X", red, green, blue)
    }
    println("Color: $hexColor") // #FF8000

    // USE CASE 3: Null-safe run
    val str: String? = "Kotlin"
    val upperLength = str?.run {
        uppercase()  // `this` is the string
        length       // return value
    }
    println("Upper length: $upperLength") // 6
}

// =====================================================
// 3. WITH — grouping calls on an object
// =====================================================

/**
 * `with` — calls a block with the given object as `this`.
 * Returns the LAMBDA RESULT.
 * NOT an extension function — object is passed as argument.
 *
 * SIGNATURE: public inline fun <T, R> with(receiver: T, block: T.() -> R): R
 *
 * USE WHEN:
 * - Grouping multiple calls on the same object
 * - You DON'T need null safety (with doesn't support ?.)
 * - Readability: "with this object, do the following"
 */
fun demonstrateWith() {
    println("\n--- with ---")

    // USE CASE 1: Grouping calls
    val numbers = mutableListOf(1, 2, 3, 4, 5)
    val summary = with(numbers) {
        // All calls here are on `numbers` (this)
        add(6)
        remove(1)
        sort()
        "List has $size elements, first: ${first()}, last: ${last()}"
    }
    println("With result: $summary")

    // USE CASE 2: Working with an object's properties
    data class Config(val host: String, val port: Int, val secure: Boolean)

    val config = Config("api.example.com", 443, true)
    val url = with(config) {
        val protocol = if (secure) "https" else "http"
        "$protocol://$host:$port"
    }
    println("URL: $url") // https://api.example.com:443

    // NOTE: `with` does NOT support null safety
    // val nullable: String? = null
    // with(nullable) { ... }  // ← Nullable receiver, risky! Use run instead
}

// =====================================================
// 4. APPLY — object configuration (builder-style)
// =====================================================

/**
 * `apply` — executes a block with the object as `this`.
 * Returns the CONTEXT OBJECT itself (not the lambda result).
 *
 * SIGNATURE: public inline fun <T> T.apply(block: T.() -> Unit): T
 *
 * USE WHEN:
 * - Object configuration/initialization
 * - Builder-style code
 * - You want to keep a reference to the configured object
 *
 * THINK: "Apply these settings TO the object and give me the object back"
 */
fun demonstrateApply() {
    println("\n--- apply ---")

    // USE CASE 1: Object configuration (most common)
    data class User(var name: String = "", var age: Int = 0, var email: String = "")

    val user = User().apply {
        name = "John"         // `this` is the User — direct property access
        age = 30
        email = "john@example.com"
    }
    println("Configured user: $user")

    // USE CASE 2: Builder-style
    val message = StringBuilder().apply {
        appendLine("Dear User,")
        appendLine("Welcome to our platform.")
        appendLine("Best regards,")
        append("The Team")
    }
    println("Message:\n$message")

    // USE CASE 3: Chaining configurations
    val list = mutableListOf<String>().apply {
        add("First")
        add("Second")
    }.apply {
        add("Third")  // Can chain apply calls
    }
    println("Chained apply: $list")

    // USE CASE 4: Android-style View configuration (pseudo-code)
    // textView.apply {
    //     text = "Hello"
    //     textSize = 16f
    //     setTextColor(Color.BLACK)
    //     visibility = View.VISIBLE
    // }
}

// =====================================================
// 5. ALSO — side effects (logging, validation)
// =====================================================

/**
 * `also` — executes a block with the object as `it`.
 * Returns the CONTEXT OBJECT itself (not the lambda result).
 *
 * SIGNATURE: public inline fun <T> T.also(block: (T) -> Unit): T
 *
 * USE WHEN:
 * - Side effects: logging, validation, debugging
 * - "Also do this" — additional action that doesn't modify the object
 * - You need an explicit name for the object (it/custom name)
 *
 * THINK: "And ALSO do this with it"
 */
fun demonstrateAlso() {
    println("\n--- also ---")

    // USE CASE 1: Logging / debugging
    val numbers = mutableListOf(1, 2, 3)
        .also { println("Initial list: $it") }
        .also { it.add(4) }
        .also { println("After adding 4: $it") }
    println("Final: $numbers")

    // USE CASE 2: Validation
    fun createUser(name: String): String {
        return name
            .also { require(it.isNotBlank()) { "Name must not be blank" } }
            .also { require(it.length >= 2) { "Name must be at least 2 chars" } }
            .trim()
    }
    println("Created user: ${createUser("  John  ")}")

    // USE CASE 3: Swapping variables (fun trick)
    var a = 1
    var b = 2
    a = b.also { b = a }
    println("After swap: a=$a, b=$b") // a=2, b=1
}

// =====================================================
// 6. COMPARISON — Side by Side
// =====================================================

/**
 * All five functions doing the "same thing" for comparison:
 */
fun demonstrateComparison() {
    println("\n--- Comparison ---")

    data class Person(var name: String = "", var age: Int = 0)

    // let — transform to something else, object is `it`
    val letResult = Person("Alice", 25).let {
        "${it.name} is ${it.age} years old"  // Returns String
    }
    println("let: $letResult")

    // run — transform to something else, object is `this`
    val runResult = Person("Bob", 30).run {
        "$name is $age years old"  // Returns String, no `it.` needed
    }
    println("run: $runResult")

    // with — same as run but different syntax
    val withResult = with(Person("Charlie", 35)) {
        "$name is $age years old"
    }
    println("with: $withResult")

    // apply — configure and return the object itself
    val applyResult = Person().apply {
        name = "Diana"
        age = 28
    }
    println("apply: $applyResult") // Returns Person

    // also — side effect and return the object itself
    val alsoResult = Person("Eve", 22).also {
        println("  also side effect: logging ${it.name}")
    }
    println("also: $alsoResult") // Returns Person
}

// =====================================================
// 7. CHAINING SCOPE FUNCTIONS
// =====================================================

/**
 * Scope functions can be chained, but be careful not to overdo it.
 * Good chaining is readable; bad chaining is a puzzle.
 */
fun demonstrateChaining() {
    println("\n--- Chaining ---")

    // GOOD chaining — each step has clear purpose
    data class Request(var url: String = "", var headers: MutableMap<String, String> = mutableMapOf())

    val request = Request()
        .apply {
            url = "https://api.example.com/users"  // Configuration
            headers["Content-Type"] = "application/json"
        }
        .also {
            println("Sending request to: ${it.url}")  // Side effect (logging)
        }
    println("Request ready: $request")

    // GOOD: let for null-safe transformation chain
    val name: String? = "kotlin"
    val display = name
        ?.let { it.trim() }
        ?.let { it.replaceFirstChar { c -> c.uppercase() } }
        ?: "Unknown"
    println("Display name: $display")
}

// =====================================================
// 8. COMMON MISTAKES & ANTI-PATTERNS
// =====================================================

/**
 * MISTAKE 1: Nesting scope functions (readability nightmare)
 *
 * BAD:
 * person?.let { p ->
 *     p.address?.let { addr ->
 *         addr.city?.let { city ->
 *             println(city)
 *         }
 *     }
 * }
 *
 * GOOD:
 * val city = person?.address?.city
 * city?.let { println(it) }
 *
 *
 * MISTAKE 2: Using apply when you need a result
 *
 * BAD:
 * val length = "Hello".apply { length }  // Returns "Hello", not 5!
 *
 * GOOD:
 * val length = "Hello".let { it.length } // Returns 5
 * val length = "Hello".run { length }     // Returns 5
 *
 *
 * MISTAKE 3: Unnecessary scope functions
 *
 * BAD:
 * val name = "Kotlin".let { it }  // Pointless let
 *
 * BAD:
 * list.also { }.also { }.also { }  // Empty side effects
 *
 *
 * MISTAKE 4: Confusing `this` shadowing
 *
 * BAD:
 * view.apply {
 *     textView.apply {
 *         // What does `this` refer to here? textView!
 *         // Outer view's `this` is shadowed
 *     }
 * }
 *
 * GOOD: Use `also` or `let` for nested cases to keep explicit names
 * view.apply {
 *     textView.also { tv ->
 *         tv.text = "Hello"
 *         // `this` still refers to view here
 *     }
 * }
 */

// =====================================================
// 9. PRACTICAL PATTERNS
// =====================================================

/**
 * Pattern 1: Safe-call chain with let for null handling
 */
fun processUserName(input: String?): String {
    return input
        ?.let { it.trim() }
        ?.takeIf { it.isNotEmpty() }
        ?.let { it.replaceFirstChar { c -> c.uppercase() } }
        ?: "Anonymous"
}

/**
 * Pattern 2: apply for RecyclerView ViewHolder binding (Android)
 *
 * fun bind(item: User) {
 *     binding.apply {
 *         nameText.text = item.name
 *         emailText.text = item.email
 *         avatarImage.load(item.avatarUrl)
 *     }
 * }
 */

/**
 * Pattern 3: also for debug logging in chains
 */
fun processNumbers(numbers: List<Int>): List<Int> {
    return numbers
        .filter { it > 0 }
        .also { println("After filter: $it") }
        .map { it * 2 }
        .also { println("After map: $it") }
        .sorted()
}

// =====================================================
// 10. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * QUICK REFERENCE:
 *
 * ┌──────────┬───────┬─────────────────┬───────────────────────────────┐
 * │ Function │ Ref   │ Returns         │ Mnemonic                      │
 * ├──────────┼───────┼─────────────────┼───────────────────────────────┤
 * │ let      │ it    │ Lambda result   │ "Let me transform this"       │
 * │ run      │ this  │ Lambda result   │ "Run this config and give me" │
 * │ with     │ this  │ Lambda result   │ "With this, do that"          │
 * │ apply    │ this  │ Context object  │ "Apply settings, give object" │
 * │ also     │ it    │ Context object  │ "Also do this side effect"    │
 * └──────────┴───────┴─────────────────┴───────────────────────────────┘
 *
 * KEY INTERVIEW POINTS:
 *
 * Q: "What's the difference between let and run?"
 * A: Both return lambda result. `let` uses `it` (explicit parameter),
 *    `run` uses `this` (receiver). Use `let` for null-safety, `run` for
 *    calling multiple methods on an object.
 *
 * Q: "When would you use apply vs also?"
 * A: Both return the context object. `apply` uses `this` — great for
 *    object configuration (direct property access). `also` uses `it` —
 *    great for side effects (logging, validation) without shadowing `this`.
 *
 * Q: "Why not always use let?"
 * A: Readability. When you need to call many methods on an object,
 *    `run`/`apply` with `this` is cleaner than `it.method()` everywhere.
 *    Choose based on what reads most naturally.
 *
 * Q: "What's the difference between with and run?"
 * A: Functionally identical. `with` is a regular function: `with(obj) { }`.
 *    `run` is an extension: `obj.run { }`. `run` supports null-safety
 *    via `obj?.run { }`, `with` does not.
 *
 * Q: "Can scope functions cause non-local returns?"
 * A: Yes! All scope functions are inline. A bare `return` inside them
 *    returns from the ENCLOSING function. Use labeled returns:
 *    `return@let`, `return@apply`, etc.
 *    (See NonLocalReturns.kt for details)
 */

fun main() {
    println("=== Scope Functions ===\n")

    demonstrateLet()
    demonstrateRun()
    demonstrateWith()
    demonstrateApply()
    demonstrateAlso()
    demonstrateComparison()
    demonstrateChaining()

    println("\n--- Practical Patterns ---")
    println("processUserName(null): ${processUserName(null)}")
    println("processUserName(\"  john  \"): ${processUserName("  john  ")}")

    println("\nprocessNumbers:")
    val result = processNumbers(listOf(3, -1, 5, -2, 1, 4))
    println("Final result: $result")
}
