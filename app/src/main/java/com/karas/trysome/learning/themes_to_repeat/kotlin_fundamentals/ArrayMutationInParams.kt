package com.karas.trysome.learning.themes_to_repeat.kotlin_fundamentals

/**
 * ============================================================
 *  Q7: ARRAY/COLLECTION MUTATION IN FUNCTION PARAMETERS
 * ============================================================
 *
 * Key rule:
 *   In Kotlin, ALL function parameters are `val` (read-only).
 *   You CANNOT reassign the parameter itself.
 *   You CAN mutate the CONTENTS of the object it points to.
 *
 * This is the same as Java's `final` —
 *   final means you can't reassign the reference,
 *   but you can still modify the object it points to.
 *
 * The original code WON'T COMPILE because of: arr = arrayOf(1, 2, 3)
 *
 * If we remove the reassignment, it prints 100.
 *
 * Interview one-liner:
 *   "Won't compile — Kotlin function parameters are implicitly val and can't be
 *    reassigned. But you can mutate the contents of the object the parameter
 *    references, because the reference itself stays the same."
 */

// This WON'T compile:
// fun modifyArray(arr: Array<Int>) {
//     arr[0] = 100            // OK — mutating contents
//     arr = arrayOf(1, 2, 3)  // COMPILE ERROR — reassigning val parameter
// }

// This WILL compile:
fun modifyArrayFixed(arr: Array<Int>) {
    arr[0] = 100  // OK — mutating the contents of the same array object
}

fun arrayMutationExample() {
    val numbers = arrayOf(10, 20, 30)
    modifyArrayFixed(numbers)
    println(numbers[0])  // prints 100

    // Key distinction:
    // numbers[0] = 100  — OK (mutating contents)
    // numbers = arrayOf(...)  — COMPILE ERROR (reassigning val)
}
