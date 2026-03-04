package com.karas.trysome.learning.kotlin_concepts

/**
 * =====================================================
 * NON-LOCAL RETURNS IN KOTLIN
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Non-local returns are a unique Kotlin feature that can cause subtle bugs
 * if misunderstood. They're a common interview topic and understanding them
 * helps you write correct code with lambdas and higher-order functions.
 *
 * WHAT YOU'LL LEARN:
 * - What non-local returns are and when they happen
 * - How `return` behaves differently in lambdas vs inline functions
 * - `crossinline` — preventing non-local returns
 * - Labeled returns (`return@forEach`, `return@label`)
 * - Practical gotchas and best practices
 *
 * KEY RULE:
 * A bare `return` inside a lambda returns from the ENCLOSING FUNCTION,
 * but ONLY if the lambda is passed to an INLINE function.
 * This is called a "non-local return" because it returns from somewhere
 * other than the lambda itself.
 */

// =====================================================
// 1. REGULAR RETURN — returns from the nearest fun
// =====================================================

/**
 * In a regular function, `return` exits that function. Simple.
 */
fun regularReturn(): String {
    return "Hello"  // Returns from regularReturn()
    // Code here is unreachable
}

// =====================================================
// 2. RETURN IN INLINE FUNCTIONS — Non-local return
// =====================================================

/**
 * When a lambda is passed to an INLINE function, a bare `return` inside
 * the lambda returns from the ENCLOSING function (not just the lambda).
 *
 * This works because inline functions are "copy-pasted" into the call site
 * at compile time, so the `return` becomes a regular return in the outer function.
 */
fun demonstrateNonLocalReturn() {
    // forEach is an INLINE function
    // A bare `return` inside its lambda returns from demonstrateNonLocalReturn()!
    listOf(1, 2, 3, 4, 5).forEach { number ->
        if (number == 3) {
            println("Found 3, returning from ENTIRE function!")
            return  // ← NON-LOCAL RETURN: exits demonstrateNonLocalReturn()
        }
        println("Processing: $number")
    }
    // This line is NEVER reached because return exits the whole function
    println("This will NOT be printed")
}

/**
 * Compare with a regular loop — the behavior is identical because
 * the inline function's lambda is "inlined" into the loop.
 */
fun equivalentLoop() {
    for (number in listOf(1, 2, 3, 4, 5)) {
        if (number == 3) {
            return  // Returns from equivalentLoop() — same behavior
        }
        println("Processing: $number")
    }
    println("This will NOT be printed")
}

// =====================================================
// 3. LABELED RETURNS — return from lambda only
// =====================================================

/**
 * Labeled returns exit only the lambda, not the enclosing function.
 * Syntax: return@functionName (or return@customLabel)
 *
 * This is like `continue` in a loop — skip the rest of this iteration.
 */
fun demonstrateLabeledReturn() {
    println("--- Using return@forEach (like continue) ---")
    listOf(1, 2, 3, 4, 5).forEach { number ->
        if (number == 3) {
            println("Skipping 3")
            return@forEach  // ← LABELED RETURN: exits only the lambda, continues iteration
        }
        println("Processing: $number")
    }
    // This IS reached because return@forEach only exits the lambda
    println("This WILL be printed (function continues)")
}

/**
 * You can also define custom labels.
 */
fun demonstrateCustomLabel() {
    println("--- Using custom label ---")
    listOf(1, 2, 3, 4, 5).forEach myLabel@{ number ->
        if (number == 3) {
            return@myLabel  // Same as return@forEach, but with custom label
        }
        println("Processing: $number")
    }
    println("Custom label: function continues")
}

// =====================================================
// 4. NON-INLINE FUNCTIONS — no non-local returns allowed
// =====================================================

/**
 * For NON-inline higher-order functions, you CANNOT use bare `return`
 * inside the lambda. Only labeled returns are allowed.
 *
 * Why? Non-inline lambdas are compiled as separate objects (anonymous classes).
 * They could be stored, passed around, or called later — at which point
 * the enclosing function may have already returned.
 */

// This is a NON-inline function
fun processItems(items: List<Int>, action: (Int) -> Unit) {
    for (item in items) {
        action(item)
    }
}

fun demonstrateNonInlineRestriction() {
    processItems(listOf(1, 2, 3)) { number ->
        if (number == 2) {
            // return  // ❌ COMPILE ERROR: "return is not allowed here"
            // Cannot use bare return because processItems is NOT inline
            return@processItems  // ✅ Labeled return is OK
        }
        println("Non-inline processing: $number")
    }
    println("Non-inline: function continues")
}

// =====================================================
// 5. CROSSINLINE — Preventing non-local returns in inline functions
// =====================================================

/**
 * `crossinline` tells the compiler: "This lambda will be inlined,
 * but non-local returns are NOT allowed."
 *
 * USE WHEN: Your inline function passes the lambda to another context
 * (like a different thread or object) where non-local return wouldn't make sense.
 */

// Without crossinline, the lambda could non-local return from the calling function
inline fun executeInThread(crossinline action: () -> Unit) {
    // action is passed to a Runnable — it might execute after the caller returns
    // Non-local return here would be nonsensical/dangerous
    val runnable = Runnable {
        action()  // Without crossinline, this would fail to compile
    }
    Thread(runnable).start()
}

fun demonstrateCrossinline() {
    executeInThread {
        println("Running in thread")
        // return  // ❌ COMPILE ERROR with crossinline: "non-local return not allowed"
        // Must use labeled return instead:
        // return@executeInThread  // ✅ OK
    }
    Thread.sleep(100)  // Wait for thread to execute
    println("Crossinline: function continues")
}

// =====================================================
// 6. NOINLINE — Opt out of inlining for specific lambdas
// =====================================================

/**
 * `noinline` prevents a specific lambda parameter from being inlined.
 * The lambda is compiled as a regular object (like non-inline functions).
 *
 * USE WHEN: You need to store the lambda or pass it to a non-inline function.
 */
inline fun inlineWithStorage(
    inlinedAction: () -> Unit,
    noinline storedAction: () -> Unit  // Will NOT be inlined
) {
    inlinedAction()  // Inlined — non-local return allowed
    // storedAction can be stored, passed around, etc.
    val reference = storedAction  // ✅ OK because noinline
    reference()
}

fun demonstrateNoinline() {
    inlineWithStorage(
        inlinedAction = {
            println("Inlined action executed")
            // return  // Would be non-local return (allowed)
        },
        storedAction = {
            println("Stored action executed")
            // return  // ❌ Not allowed — this is noinline
        }
    )
}

// =====================================================
// 7. PRACTICAL EXAMPLES & GOTCHAS
// =====================================================

/**
 * GOTCHA 1: return in run/let/apply vs forEach
 *
 * run, let, apply, also, with are ALL inline functions.
 * So bare `return` inside them is a NON-LOCAL return!
 */
fun gotcha1_runReturn(): String {
    val result = run {
        if (true) {
            return "Early exit"  // ← NON-LOCAL: returns from gotcha1_runReturn()!
            // Not from run{} block
        }
        "Normal result"
    }
    return result  // Never reached if return above executes
}

/**
 * GOTCHA 2: Anonymous function vs lambda
 *
 * Anonymous functions (fun() { }) have LOCAL returns.
 * Lambdas ({ }) have NON-LOCAL returns (when inline).
 *
 * This is a key difference!
 */
fun gotcha2_anonymousFunction() {
    // Lambda — non-local return (exits the whole function)
    println("--- Lambda ---")
    listOf(1, 2, 3).forEach {
        if (it == 2) return@forEach  // Must use label to avoid non-local return
        println("Lambda: $it")
    }

    // Anonymous function — LOCAL return (only exits the anonymous function)
    println("--- Anonymous function ---")
    listOf(1, 2, 3).forEach(fun(item) {
        if (item == 2) return  // ← LOCAL return: only exits this anonymous fun, NOT forEach caller
        println("Anonymous: $item")
    })
    println("After anonymous function forEach — this IS printed")
}

/**
 * GOTCHA 3: Non-local return in sequence/flow builders
 *
 * sequence { } and flow { } builders look like inline, but they use
 * restricted suspension — non-local returns are not allowed.
 */
fun gotcha3_sequenceBuilder() {
    val seq = sequence {
        yield(1)
        yield(2)
        // return  // ❌ Not allowed — would exit the sequence builder incorrectly
        yield(3)
    }
    println("Sequence: ${seq.toList()}")
}

// =====================================================
// 8. SUMMARY TABLE
// =====================================================

/**
 * RETURN BEHAVIOR SUMMARY:
 *
 * ┌─────────────────────────────┬──────────────────────────────────────┐
 * │ Context                     │ `return` behavior                    │
 * ├─────────────────────────────┼──────────────────────────────────────┤
 * │ Regular function            │ Returns from that function           │
 * │ Lambda in INLINE function   │ NON-LOCAL: returns from enclosing fn │
 * │ Lambda in NON-inline fn     │ Bare return NOT allowed              │
 * │ return@label                │ Returns from labeled lambda only     │
 * │ Anonymous function          │ LOCAL: returns from anonymous fn     │
 * │ crossinline lambda          │ Non-local return NOT allowed         │
 * │ noinline lambda             │ Non-local return NOT allowed         │
 * └─────────────────────────────┴──────────────────────────────────────┘
 *
 * BEST PRACTICES:
 * 1. Prefer labeled returns (return@forEach) for clarity
 * 2. Be careful with bare `return` inside run/let/apply — they're inline!
 * 3. Use anonymous functions when you want local return behavior
 * 4. Use crossinline when your inline function passes lambdas to other contexts
 */

fun main() {
    println("=== Non-local Return ===")
    demonstrateNonLocalReturn()

    println("\n=== Labeled Return ===")
    demonstrateLabeledReturn()

    println("\n=== Custom Label ===")
    demonstrateCustomLabel()

    println("\n=== Non-inline Restriction ===")
    demonstrateNonInlineRestriction()

    println("\n=== Crossinline ===")
    demonstrateCrossinline()

    println("\n=== Noinline ===")
    demonstrateNoinline()

    println("\n=== Gotcha 2: Anonymous Function ===")
    gotcha2_anonymousFunction()

    println("\n=== Gotcha 3: Sequence Builder ===")
    gotcha3_sequenceBuilder()
}
