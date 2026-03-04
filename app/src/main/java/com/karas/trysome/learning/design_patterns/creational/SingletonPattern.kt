package com.karas.trysome.learning.design_patterns.creational

/**
 * =====================================================
 * SINGLETON PATTERN
 * =====================================================
 *
 * PROBLEM: You need exactly ONE instance of a class, accessible globally.
 * Examples: database connection, shared preferences, analytics tracker.
 *
 * SOLUTION: Restrict instantiation to one object and provide global access.
 *
 * KOTLIN ADVANTAGE: The `object` keyword creates a thread-safe singleton
 * with lazy initialization automatically!
 */

// =====================================================
// 1. KOTLIN OBJECT — The simplest singleton
// =====================================================

/**
 * Kotlin's `object` declaration is a singleton.
 * - Thread-safe (uses class loading mechanism)
 * - Lazy initialized (created when first accessed)
 * - Cannot have constructors
 */
object AppConfig {
    var apiUrl: String = "https://api.example.com"
    var isDebug: Boolean = false
    var maxRetries: Int = 3

    fun configure(url: String, debug: Boolean) {
        apiUrl = url
        isDebug = debug
    }

    override fun toString(): String = "AppConfig(url=$apiUrl, debug=$isDebug)"
}

// =====================================================
// 2. COMPANION OBJECT SINGLETON — With parameters
// =====================================================

/**
 * When you need a singleton with constructor parameters,
 * use a companion object with a factory method.
 *
 * This is the pattern used by Room database.
 */
class DatabaseHelper private constructor(
    private val databaseName: String
) {
    companion object {
        @Volatile
        private var INSTANCE: DatabaseHelper? = null

        // Double-checked locking — thread-safe lazy initialization with parameters
        fun getInstance(databaseName: String): DatabaseHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DatabaseHelper(databaseName).also {
                    INSTANCE = it
                }
            }
        }
    }

    fun query(sql: String): String = "Result from $databaseName: $sql"
}

// =====================================================
// 3. KOTLIN LAZY SINGLETON — Alternative approach
// =====================================================

/**
 * Using Kotlin's lazy delegate for singleton with parameters.
 * Simpler than double-checked locking.
 */
class NetworkClient private constructor(val baseUrl: String) {
    companion object {
        // Note: This fixes the parameter at initialization time
        val instance: NetworkClient by lazy {
            NetworkClient("https://api.default.com")
        }
    }

    fun get(endpoint: String): String = "GET $baseUrl/$endpoint"
}

// =====================================================
// 4. ENUM SINGLETON — Most robust approach
// =====================================================

/**
 * Enum singletons are:
 * - Thread-safe
 * - Serialization-safe (no duplicate on deserialization)
 * - Reflection-safe (can't create second instance via reflection)
 *
 * Recommended by Josh Bloch (Effective Java).
 * Less common in Kotlin because `object` is simpler.
 */
enum class Logger {
    INSTANCE;

    private val logs = mutableListOf<String>()

    fun log(message: String) {
        logs.add("[${System.currentTimeMillis()}] $message")
        println("LOG: $message")
    }

    fun getLogs(): List<String> = logs.toList()
}

// =====================================================
// ANDROID USE CASE
// =====================================================

/**
 * Android examples of Singleton:
 *
 * 1. Room Database:
 *    @Database(entities = [User::class], version = 1)
 *    abstract class AppDatabase : RoomDatabase() {
 *        companion object {
 *            @Volatile private var INSTANCE: AppDatabase? = null
 *            fun getInstance(context: Context): AppDatabase {
 *                return INSTANCE ?: synchronized(this) {
 *                    Room.databaseBuilder(context, AppDatabase::class.java, "app.db")
 *                        .build().also { INSTANCE = it }
 *                }
 *            }
 *        }
 *    }
 *
 * 2. Retrofit:
 *    object RetrofitClient {
 *        val apiService: ApiService by lazy {
 *            Retrofit.Builder()
 *                .baseUrl("https://api.example.com")
 *                .addConverterFactory(GsonConverterFactory.create())
 *                .build()
 *                .create(ApiService::class.java)
 *        }
 *    }
 *
 * 3. With Hilt DI (preferred in modern Android):
 *    @Singleton @Provides fun provideDatabase(...): AppDatabase
 *    // Hilt manages singleton lifecycle — no manual implementation needed
 *
 * INTERVIEW TIP:
 * Q: "What are the drawbacks of Singleton?"
 * A: Hard to test (global state), hides dependencies, tight coupling.
 *    In modern Android, prefer Dependency Injection (Hilt/Dagger) which
 *    provides singleton scope without the pattern's downsides.
 */

fun main() {
    println("=== Kotlin object Singleton ===")
    AppConfig.configure("https://api.prod.com", false)
    println(AppConfig)

    println("\n=== Double-checked locking Singleton ===")
    val db1 = DatabaseHelper.getInstance("users.db")
    val db2 = DatabaseHelper.getInstance("users.db")
    println("Same instance: ${db1 === db2}")  // true
    println(db1.query("SELECT * FROM users"))

    println("\n=== Lazy Singleton ===")
    println(NetworkClient.instance.get("users"))

    println("\n=== Enum Singleton ===")
    Logger.INSTANCE.log("App started")
    Logger.INSTANCE.log("User logged in")
    println("Logs: ${Logger.INSTANCE.getLogs()}")
}
