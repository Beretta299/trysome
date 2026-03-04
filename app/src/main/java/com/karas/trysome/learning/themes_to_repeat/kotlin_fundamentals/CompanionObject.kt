package com.karas.trysome.learning.themes_to_repeat.kotlin_fundamentals

/**
 * ============================================================
 *  Q1: COMPANION OBJECT
 * ============================================================
 *
 * What it is:
 *   A singleton object tied to a class (not to an instance).
 *   Kotlin's replacement for Java's `static`, but it's a REAL object.
 *
 * Key points:
 *   1. It's an actual object instance — you can hold a reference to it
 *   2. It can implement interfaces (Java static can't)
 *   3. It can have a name (default is "Companion")
 *   4. Under the hood — compiler generates an inner static class
 *   5. Methods are NOT truly static in bytecode unless @JvmStatic is added
 *
 * Common use cases:
 *   - Factory methods: User.create(), Fragment.newInstance()
 *   - Constants: companion object { const val MAX_RETRIES = 3 }
 *   - Serialization: companion object : KSerializer<T>
 *
 * vs top-level functions:
 *   - companion object has access to private members
 *   - companion object can implement interfaces
 *   - companion object supports polymorphism
 *   - top-level functions are not tied to a class
 *
 * Interview one-liner:
 *   "A companion object is a singleton object scoped to a class. It's Kotlin's
 *    replacement for Java's static, but unlike static it's a real object — it can
 *    implement interfaces, be passed as a reference, and have state."
 */

// --- Example: basic companion object ---
class MyClass {
    companion object {
        fun create(): MyClass = MyClass()
    }
}

// Called like Java static:
// MyClass.create()
// But it's an object — you can hold a reference:
// val factory = MyClass.Companion

// --- Example: implementing interface ---
interface Factory<T> {
    fun create(): T
}

class User private constructor(val name: String) {
    companion object : Factory<User> {
        override fun create(): User = User("Default")
    }
}

// --- Example: named companion ---
class Logger {
    companion object Instance {
        fun log(msg: String) { println(msg) }
    }
}
// Logger.Instance.log("hello") or just Logger.log("hello")
