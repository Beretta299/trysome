package com.karas.trysome.learning.themes_to_repeat.kotlin_fundamentals

/**
 * ============================================================
 *  Q5: THE !! (NON-NULL ASSERTION) OPERATOR
 * ============================================================
 *
 * What it does:
 *   Tells the compiler "I guarantee this is not null, skip the check."
 *   If the value IS null — throws KotlinNullPointerException at runtime.
 *
 * When is !! acceptable?
 *   - You're 100% sure it's not null but compiler can't infer it (rare)
 *   - After a platform call where you know the contract (sometimes)
 *   - Lazy shortcut to avoid proper null handling — NEVER
 *
 * What to use instead:
 *   - Safe call + let:   text?.let { println(it.length) }
 *   - Elvis operator:    val length = text?.length ?: 0
 *   - Smart cast:        if (text != null) { text.length }
 *
 * Interview one-liner:
 *   "It compiles because !! satisfies the type system at compile time, but
 *    crashes at runtime with NPE if the value is null. In production code,
 *    prefer safe calls (?.), elvis (?:), or smart casts."
 */

fun nonNullAssertionExample() {
    val text: String? = null

    // val length = text!!.length   // Compiles, CRASHES — KotlinNullPointerException

    // Safe alternatives:
    text?.let { println("Length: ${it.length}") }
    val length = text?.length ?: 0
    if (text != null) {
        println(text.length)  // smart cast to String
    }
}
