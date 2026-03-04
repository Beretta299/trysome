package com.karas.trysome.learning.design_patterns.behavioral

/**
 * =====================================================
 * STRATEGY PATTERN
 * =====================================================
 *
 * PROBLEM: You need different algorithms/behaviors for the same operation,
 * and want to switch between them at runtime without if/else chains.
 *
 * SOLUTION: Define a family of algorithms, encapsulate each one, and make
 * them interchangeable. The client chooses which strategy to use.
 *
 * ANALOGY: Navigation app — you choose the route strategy
 * (fastest, shortest, avoid tolls) and the app calculates accordingly.
 *
 * ANDROID: Comparator, DiffUtil.ItemCallback, Interceptor chains in OkHttp
 */

// =====================================================
// 1. CLASSIC STRATEGY — Interface-based
// =====================================================

// Strategy interface
interface SortStrategy<T : Comparable<T>> {
    fun sort(items: MutableList<T>): List<T>
    val name: String
}

// Concrete strategies
class BubbleSort<T : Comparable<T>> : SortStrategy<T> {
    override val name = "Bubble Sort"
    override fun sort(items: MutableList<T>): List<T> {
        val list = items.toMutableList()
        for (i in list.indices) {
            for (j in 0 until list.size - i - 1) {
                if (list[j] > list[j + 1]) {
                    val temp = list[j]
                    list[j] = list[j + 1]
                    list[j + 1] = temp
                }
            }
        }
        return list
    }
}

class QuickSort<T : Comparable<T>> : SortStrategy<T> {
    override val name = "Quick Sort"
    override fun sort(items: MutableList<T>): List<T> = items.sorted()
}

// Context — uses a strategy
class Sorter<T : Comparable<T>>(private var strategy: SortStrategy<T>) {
    fun setStrategy(strategy: SortStrategy<T>) {
        this.strategy = strategy
    }

    fun sort(items: MutableList<T>): List<T> {
        println("Sorting with ${strategy.name}...")
        return strategy.sort(items)
    }
}

// =====================================================
// 2. KOTLIN STYLE — Using lambdas (function type as strategy)
// =====================================================

/**
 * In Kotlin, you often don't need a Strategy interface.
 * A function type (T) -> R IS the strategy.
 * This is simpler and more idiomatic.
 */

// Pricing strategies as functions
typealias PricingStrategy = (Double) -> Double

val regularPricing: PricingStrategy = { price -> price }
val memberPricing: PricingStrategy = { price -> price * 0.9 }  // 10% discount
val premiumPricing: PricingStrategy = { price -> price * 0.8 } // 20% discount
val clearancePricing: PricingStrategy = { price -> price * 0.5 } // 50% off

class ShoppingCart {
    private val items = mutableListOf<Pair<String, Double>>()
    private var pricing: PricingStrategy = regularPricing

    fun setPricing(strategy: PricingStrategy) {
        pricing = strategy
    }

    fun addItem(name: String, price: Double) {
        items.add(name to price)
    }

    fun calculateTotal(): Double =
        items.sumOf { (_, price) -> pricing(price) }

    fun printReceipt() {
        items.forEach { (name, price) ->
            println("  $name: $${"%.2f".format(price)} → $${"%.2f".format(pricing(price))}")
        }
        println("  Total: $${"%.2f".format(calculateTotal())}")
    }
}

// =====================================================
// 3. STRATEGY WITH SEALED CLASS — Type-safe strategies
// =====================================================

/**
 * Sealed classes provide exhaustive when expressions —
 * the compiler ensures you handle ALL strategies.
 */
sealed class CompressionStrategy {
    abstract fun compress(data: String): String

    data object Zip : CompressionStrategy() {
        override fun compress(data: String): String =
            "ZIP[${data.take(5)}...${data.length}bytes]"
    }

    data object Gzip : CompressionStrategy() {
        override fun compress(data: String): String =
            "GZIP[${data.take(5)}...${data.length}bytes]"
    }

    data object None : CompressionStrategy() {
        override fun compress(data: String): String = data
    }
}

fun processFile(data: String, strategy: CompressionStrategy): String {
    // `when` is exhaustive — if you add a new strategy, compiler forces you to handle it
    return when (strategy) {
        is CompressionStrategy.Zip -> "Zip compressed: ${strategy.compress(data)}"
        is CompressionStrategy.Gzip -> "Gzip compressed: ${strategy.compress(data)}"
        is CompressionStrategy.None -> "No compression: ${strategy.compress(data)}"
    }
}

// =====================================================
// 4. PRACTICAL — Text formatting strategies
// =====================================================

interface TextFormatter {
    fun format(text: String): String
}

class UpperCaseFormatter : TextFormatter {
    override fun format(text: String) = text.uppercase()
}

class LowerCaseFormatter : TextFormatter {
    override fun format(text: String) = text.lowercase()
}

class TitleCaseFormatter : TextFormatter {
    override fun format(text: String) = text.split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { it.uppercase() }
    }
}

class SnakeCaseFormatter : TextFormatter {
    override fun format(text: String) = text.replace(" ", "_").lowercase()
}

class TextEditor(private var formatter: TextFormatter = LowerCaseFormatter()) {
    fun setFormatter(newFormatter: TextFormatter) {
        formatter = newFormatter
    }

    fun publish(text: String): String = formatter.format(text)
}

/**
 * ANDROID USE CASES:
 *
 * 1. Comparator (sorting strategy):
 *    list.sortedWith(compareBy { it.name })     // Sort by name
 *    list.sortedWith(compareByDescending { it.date }) // Sort by date
 *
 * 2. DiffUtil.ItemCallback — comparison strategy for RecyclerView:
 *    class UserDiffCallback : DiffUtil.ItemCallback<User>() {
 *        override fun areItemsTheSame(old: User, new: User) = old.id == new.id
 *        override fun areContentsTheSame(old: User, new: User) = old == new
 *    }
 *
 * 3. OkHttp Interceptor — request/response strategy:
 *    val loggingInterceptor = HttpLoggingInterceptor()
 *    val authInterceptor = Interceptor { chain -> ... }
 *
 * INTERVIEW TIP:
 * Q: "Strategy vs State pattern?"
 * A: Strategy: client chooses the algorithm. The algorithm doesn't change by itself.
 *    State: the object itself changes behavior based on internal state transitions.
 *    Strategy is chosen externally; State transitions happen internally.
 */

fun main() {
    println("=== Classic Strategy ===")
    val sorter = Sorter<Int>(BubbleSort())
    println("Bubble: ${sorter.sort(mutableListOf(5, 3, 8, 1, 9))}")
    sorter.setStrategy(QuickSort())
    println("Quick: ${sorter.sort(mutableListOf(5, 3, 8, 1, 9))}")

    println("\n=== Lambda Strategy (Pricing) ===")
    val cart = ShoppingCart()
    cart.addItem("Laptop", 1000.0)
    cart.addItem("Mouse", 50.0)

    println("Regular pricing:")
    cart.setPricing(regularPricing)
    cart.printReceipt()

    println("\nPremium pricing:")
    cart.setPricing(premiumPricing)
    cart.printReceipt()

    println("\n=== Sealed Class Strategy ===")
    val data = "Hello, World! This is test data for compression."
    println(processFile(data, CompressionStrategy.Zip))
    println(processFile(data, CompressionStrategy.Gzip))
    println(processFile(data, CompressionStrategy.None))

    println("\n=== Text Editor Strategy ===")
    val editor = TextEditor()
    val text = "hello world from kotlin"
    editor.setFormatter(UpperCaseFormatter())
    println("Upper: ${editor.publish(text)}")
    editor.setFormatter(TitleCaseFormatter())
    println("Title: ${editor.publish(text)}")
    editor.setFormatter(SnakeCaseFormatter())
    println("Snake: ${editor.publish(text)}")
}
