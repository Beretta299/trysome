package com.karas.trysome.learning.themes_to_repeat.kotlin_fundamentals

/**
 * ============================================================
 *  Q2: NULLABLE VS NON-NULL PARAMETERS
 * ============================================================
 *
 * Key rule:
 *   Kotlin's type system distinguishes String and String? at COMPILE TIME.
 *   Passing a nullable (String?) where non-null (String) is expected = COMPILE ERROR.
 *
 * The tricky part:
 *   Default parameter values only kick in when the argument is OMITTED entirely,
 *   NOT when you pass a wrong type.
 *
 * Interview one-liner:
 *   "Won't compile. Kotlin's type system distinguishes String and String? at
 *    compile time, so passing a nullable value to a non-null parameter is a
 *    type mismatch error."
 */

fun greetUser(name: String = "User") {
    println("Hello, $name!")
}

fun nullableVsNonNullExamples() {
    val name: String? = null

    // greetUser(name)          // COMPILE ERROR — type mismatch: String? vs String
    // greetUser(name!!)        // Compiles, CRASHES at runtime — NPE if null
    greetUser(name ?: "User")   // Safe — elvis provides fallback
    greetUser()                  // Works — uses default value "User"

    // Smart cast after null check
    if (name != null) {
        greetUser(name)  // Works — compiler smart-casts String? to String
    }
}
