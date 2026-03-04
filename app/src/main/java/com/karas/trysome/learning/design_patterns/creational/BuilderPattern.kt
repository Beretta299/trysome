package com.karas.trysome.learning.design_patterns.creational

/**
 * =====================================================
 * BUILDER PATTERN
 * =====================================================
 *
 * PROBLEM: Constructing complex objects with many optional parameters.
 * Telescoping constructors are unreadable; too many constructor overloads.
 *
 * SOLUTION: Separate construction from representation.
 * Build the object step by step with a fluent API.
 *
 * KOTLIN ADVANTAGE: Named arguments + default values often eliminate the
 * need for Builder. But Kotlin DSL builders provide even more power.
 */

// =====================================================
// 1. JAVA-STYLE BUILDER (for comparison)
// =====================================================

/**
 * Traditional Builder — still used in Android SDK (AlertDialog.Builder,
 * Notification.Builder, Retrofit.Builder).
 */
class HttpRequest private constructor(
    val url: String,
    val method: String,
    val headers: Map<String, String>,
    val body: String?,
    val timeout: Int,
    val retries: Int
) {
    class Builder(private val url: String) {
        private var method: String = "GET"
        private var headers: MutableMap<String, String> = mutableMapOf()
        private var body: String? = null
        private var timeout: Int = 30_000
        private var retries: Int = 0

        fun method(method: String) = apply { this.method = method }
        fun header(key: String, value: String) = apply { headers[key] = value }
        fun body(body: String) = apply { this.body = body }
        fun timeout(ms: Int) = apply { this.timeout = ms }
        fun retries(count: Int) = apply { this.retries = count }

        fun build(): HttpRequest {
            require(url.isNotBlank()) { "URL cannot be blank" }
            if (method == "POST" || method == "PUT") {
                require(body != null) { "$method requires a body" }
            }
            return HttpRequest(url, method, headers.toMap(), body, timeout, retries)
        }
    }

    override fun toString(): String =
        "$method $url (headers=$headers, body=$body, timeout=$timeout, retries=$retries)"
}

// =====================================================
// 2. KOTLIN NAMED ARGUMENTS — Replacing simple builders
// =====================================================

/**
 * In Kotlin, named arguments + default values often replace the Builder pattern.
 * This is simpler and provides compile-time safety.
 */
data class UserProfile(
    val name: String,
    val email: String,
    val age: Int = 0,
    val bio: String = "",
    val avatarUrl: String? = null,
    val isVerified: Boolean = false,
    val tags: List<String> = emptyList()
)

// No builder needed! Named arguments do the job:
// val profile = UserProfile(
//     name = "Alice",
//     email = "alice@example.com",
//     bio = "Kotlin developer",
//     isVerified = true
// )

// =====================================================
// 3. KOTLIN DSL BUILDER — The power approach
// =====================================================

/**
 * Kotlin DSL builders use lambdas with receivers to create
 * readable, declarative construction syntax.
 *
 * This is how Jetpack Compose, Ktor, and many Kotlin libraries work.
 */
class HtmlDocument {
    private val elements = mutableListOf<HtmlElement>()

    fun head(block: HtmlHead.() -> Unit) {
        val head = HtmlHead().apply(block)
        elements.add(head)
    }

    fun body(block: HtmlBody.() -> Unit) {
        val body = HtmlBody().apply(block)
        elements.add(body)
    }

    fun render(): String = elements.joinToString("\n") { it.render() }
}

interface HtmlElement {
    fun render(): String
}

class HtmlHead : HtmlElement {
    var title: String = ""
    override fun render() = "<head><title>$title</title></head>"
}

class HtmlBody : HtmlElement {
    private val children = mutableListOf<HtmlElement>()

    fun h1(text: String) {
        children.add(object : HtmlElement {
            override fun render() = "  <h1>$text</h1>"
        })
    }

    fun p(text: String) {
        children.add(object : HtmlElement {
            override fun render() = "  <p>$text</p>"
        })
    }

    fun ul(block: HtmlList.() -> Unit) {
        val list = HtmlList().apply(block)
        children.add(list)
    }

    override fun render(): String {
        val content = children.joinToString("\n") { it.render() }
        return "<body>\n$content\n</body>"
    }
}

class HtmlList : HtmlElement {
    private val items = mutableListOf<String>()

    fun li(text: String) { items.add(text) }

    override fun render(): String {
        val content = items.joinToString("\n") { "    <li>$it</li>" }
        return "  <ul>\n$content\n  </ul>"
    }
}

// DSL function — entry point
fun html(block: HtmlDocument.() -> Unit): HtmlDocument {
    return HtmlDocument().apply(block)
}

// =====================================================
// 4. PRACTICAL DSL: Network Request Builder
// =====================================================

class ApiRequest {
    var url: String = ""
    var method: String = "GET"
    private val _headers = mutableMapOf<String, String>()
    val headers: Map<String, String> get() = _headers
    var body: String? = null
    var timeoutMs: Int = 30_000

    fun headers(block: HeaderBuilder.() -> Unit) {
        HeaderBuilder(_headers).apply(block)
    }

    override fun toString(): String =
        "$method $url | headers=$headers | body=$body | timeout=$timeoutMs"
}

class HeaderBuilder(private val headers: MutableMap<String, String>) {
    infix fun String.to(value: String) {
        headers[this] = value
    }
}

fun apiRequest(block: ApiRequest.() -> Unit): ApiRequest {
    return ApiRequest().apply(block)
}

/**
 * ANDROID USE CASES:
 *
 * 1. AlertDialog.Builder:
 *    AlertDialog.Builder(context)
 *        .setTitle("Delete?")
 *        .setMessage("Are you sure?")
 *        .setPositiveButton("Yes") { _, _ -> delete() }
 *        .setNegativeButton("No", null)
 *        .show()
 *
 * 2. Notification.Builder:
 *    NotificationCompat.Builder(context, CHANNEL_ID)
 *        .setSmallIcon(R.drawable.ic_notification)
 *        .setContentTitle("New Message")
 *        .setContentText("You have a new message")
 *        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
 *        .build()
 *
 * 3. Retrofit.Builder:
 *    Retrofit.Builder()
 *        .baseUrl("https://api.example.com")
 *        .addConverterFactory(GsonConverterFactory.create())
 *        .client(okHttpClient)
 *        .build()
 */

fun main() {
    println("=== Java-style Builder ===")
    val request = HttpRequest.Builder("https://api.example.com/users")
        .method("POST")
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer token123")
        .body("""{"name": "Alice"}""")
        .timeout(5000)
        .retries(3)
        .build()
    println(request)

    println("\n=== Kotlin Named Arguments ===")
    val profile = UserProfile(
        name = "Alice",
        email = "alice@example.com",
        bio = "Kotlin developer",
        isVerified = true,
        tags = listOf("kotlin", "android")
    )
    println(profile)

    println("\n=== Kotlin DSL Builder ===")
    val document = html {
        head {
            title = "My Page"
        }
        body {
            h1("Welcome!")
            p("This is a DSL-built HTML document.")
            ul {
                li("Item 1")
                li("Item 2")
                li("Item 3")
            }
        }
    }
    println(document.render())

    println("\n=== Practical DSL: API Request ===")
    val apiReq = apiRequest {
        url = "https://api.example.com/users"
        method = "POST"
        headers {
            "Content-Type" to "application/json"
            "Authorization" to "Bearer token123"
        }
        body = """{"name": "Bob"}"""
        timeoutMs = 5000
    }
    println(apiReq)
}
