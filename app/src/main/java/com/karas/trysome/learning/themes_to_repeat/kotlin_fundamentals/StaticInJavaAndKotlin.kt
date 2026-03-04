package com.karas.trysome.learning.themes_to_repeat.kotlin_fundamentals

/**
 * ============================================================
 *  STATIC IN JAVA vs KOTLIN
 * ============================================================
 *
 * Java has the `static` keyword. Kotlin does NOT.
 * Kotlin provides several alternatives, each for a different use case.
 *
 * ========================================
 *  JAVA STATIC — RECAP
 * ========================================
 *
 *   static means "belongs to the class, not to an instance."
 *   - Static fields: shared across all instances (one copy in memory)
 *   - Static methods: called on the class, no access to `this`
 *   - Static blocks: initialization code that runs when class is loaded
 *   - Static inner class: doesn't hold reference to outer class
 *
 *   // Java:
 *   public class MathUtils {
 *       public static final double PI = 3.14159;     // static constant
 *       private static int counter = 0;               // static mutable field
 *
 *       static {                                       // static initializer block
 *           System.out.println("Class loaded");
 *       }
 *
 *       public static int add(int a, int b) {         // static method
 *           return a + b;
 *       }
 *
 *       public static class Builder { }               // static inner class
 *   }
 *
 *   // Usage:
 *   MathUtils.PI;
 *   MathUtils.add(1, 2);
 *
 * ========================================
 *  KOTLIN EQUIVALENTS
 * ========================================
 *
 *   Java static             →  Kotlin alternative
 *   ──────────────────────────────────────────────
 *   static final constant   →  companion object { const val }
 *   static field             →  companion object { val/var }
 *   static method           →  companion object { fun }
 *   static utility class    →  top-level function / object
 *   static inner class      →  nested class (default in Kotlin)
 *   static initializer      →  init { } in companion object
 *
 * ========================================
 *  1. COMPANION OBJECT (most common replacement)
 * ========================================
 */

class UserManager {
    companion object {
        // Like static final:
        const val MAX_USERS = 100          // compile-time constant (primitives + String only)
        val DEFAULT_NAME = "Unknown"       // runtime constant (any type)

        // Like static mutable field:
        private var instanceCount = 0

        // Like static method:
        fun create(name: String): UserManager {
            instanceCount++
            return UserManager()
        }

        // Like static initializer block:
        init {
            println("UserManager companion initialized")
        }
    }

    // Instance members:
    var name: String = ""
}

// Usage (looks like Java static):
// UserManager.MAX_USERS
// UserManager.create("Alice")

/**
 * ========================================
 *  2. TOP-LEVEL FUNCTIONS & PROPERTIES
 * ========================================
 *
 * For utility methods that don't need class context.
 * Compiled to static methods in a generated class (FileNameKt).
 *
 * This is the PREFERRED Kotlin way for stateless utilities.
 * No need to wrap in a class like Java forces you to.
 */

// Top-level constant (compiled to: StaticInJavaAndKotlinKt.PI)
const val PI = 3.14159

// Top-level function (compiled to: static method in StaticInJavaAndKotlinKt)
fun add(a: Int, b: Int): Int = a + b

// Usage:
// add(1, 2)  — no class name needed in Kotlin
// From Java: StaticInJavaAndKotlinKt.add(1, 2)

/**
 * ========================================
 *  3. OBJECT DECLARATION (singleton)
 * ========================================
 *
 * For when you need a class with only static-like members.
 * Thread-safe singleton by default.
 * Compiled to a class with a static INSTANCE field.
 */

object MathUtils {
    const val E = 2.71828

    fun square(x: Double): Double = x * x

    fun factorial(n: Int): Long {
        var result = 1L
        for (i in 2..n) result *= i
        return result
    }
}

// Usage:
// MathUtils.square(5.0)
// MathUtils.E
// From Java: MathUtils.INSTANCE.square(5.0)

/**
 * ========================================
 *  4. @JvmStatic — JAVA INTEROP
 * ========================================
 *
 * By default, companion object methods are NOT truly static in bytecode.
 * They're instance methods on the Companion class.
 *
 * @JvmStatic generates a REAL static method for Java callers.
 *
 *   Without @JvmStatic (Java sees):  MyClass.Companion.myMethod()
 *   With @JvmStatic (Java sees):     MyClass.myMethod()
 */

class ApiClient {
    companion object {
        @JvmStatic
        fun getInstance(): ApiClient = ApiClient()

        // Without @JvmStatic:
        fun getVersion(): String = "1.0.0"
    }
}

// Kotlin (same either way):
// ApiClient.getInstance()
// ApiClient.getVersion()

// Java (difference matters!):
// ApiClient.getInstance()           ← works because @JvmStatic
// ApiClient.Companion.getVersion()  ← must use Companion without @JvmStatic

/**
 * ========================================
 *  5. @JvmField — STATIC FIELD INTEROP
 * ========================================
 *
 * Exposes a companion object property as a real static field in bytecode.
 * Removes the getter/setter that Kotlin normally generates.
 */

class Config {
    companion object {
        @JvmField
        val TAG = "Config"   // Java sees: Config.TAG (direct field access)

        const val VERSION = 1  // const val is always a real static final
        // (but only works for primitives and String)
    }
}

/**
 * ========================================
 *  6. NESTED vs INNER CLASSES
 * ========================================
 *
 * Java:
 *   Inner class (default) — holds reference to outer instance
 *   static class — NO reference to outer instance
 *
 * Kotlin (REVERSED defaults!):
 *   Nested class (default) — NO reference to outer instance (= Java static)
 *   inner class — holds reference to outer instance (= Java non-static)
 *
 * This is a common interview gotcha!
 */

class Outer {
    val outerValue = "outer"

    // Nested class — like Java's static inner class
    // Does NOT hold reference to Outer → no memory leak risk
    class Nested {
        fun demo() {
            // Can't access outerValue here
            println("I'm nested (like Java static inner class)")
        }
    }

    // Inner class — like Java's (non-static) inner class
    // DOES hold reference to Outer → potential memory leak
    inner class Inner {
        fun demo() {
            // CAN access outerValue via this@Outer
            println("I can access: ${this@Outer.outerValue}")
        }
    }
}

// Usage:
// val nested = Outer.Nested()     // no Outer instance needed
// val inner = Outer().Inner()     // needs Outer instance

/**
 * ========================================
 *  7. const val vs val vs @JvmField
 * ========================================
 *
 *   +------------------+------------------+------------------+------------------+
 *   |                  | const val        | val              | @JvmField val    |
 *   +------------------+------------------+------------------+------------------+
 *   | Compile-time     | Yes (inlined)    | No               | No               |
 *   | Types allowed    | Primitives+String| Any              | Any              |
 *   | Getter generated | No (inlined)     | Yes              | No (direct field)|
 *   | Where allowed    | top-level,       | Anywhere         | companion, object|
 *   |                  | object, companion|                  |                  |
 *   | Java sees        | static final     | getX() method    | static field     |
 *   +------------------+------------------+------------------+------------------+
 *
 *   Use const val for true compile-time constants (primitives, String).
 *   Use val for runtime constants (computed values, complex types).
 *   Use @JvmField when Java code needs direct field access.
 */

/**
 * ========================================
 *  COMPLETE COMPARISON TABLE
 * ========================================
 *
 *   Java                          Kotlin
 *   ────                          ──────
 *   static final int X = 1;      companion object { const val X = 1 }
 *   static String s = "hi";      companion object { val s = "hi" }  // or @JvmField
 *   static void foo() {}         companion object { fun foo() {} }  // or top-level
 *   static { ... }               companion object { init { ... } }
 *   static class Nested {}       class Nested {}  // default is static!
 *   class Inner {}               inner class Inner {}  // need explicit 'inner'
 *   MyClass.foo()                MyClass.foo()  // same syntax in Kotlin
 *
 *   For Java interop: add @JvmStatic on methods, @JvmField on properties
 *
 * ========================================
 *  INTERVIEW ONE-LINER
 * ========================================
 *
 *   "Kotlin has no `static` keyword. The main replacements are: companion object
 *    for class-scoped static-like members, object declaration for singletons,
 *    and top-level functions for utilities. For Java interop, @JvmStatic generates
 *    real static methods and @JvmField generates real static fields. Also, Kotlin
 *    nested classes are static by default (opposite of Java)."
 */
