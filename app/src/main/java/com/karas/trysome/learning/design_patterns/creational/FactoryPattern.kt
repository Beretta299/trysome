package com.karas.trysome.learning.design_patterns.creational

/**
 * =====================================================
 * FACTORY PATTERN
 * =====================================================
 *
 * PROBLEM: You need to create objects without specifying the exact class.
 * The creation logic may be complex or vary based on conditions.
 *
 * SOLUTION: Define an interface for creation, let the factory decide which
 * concrete class to instantiate.
 *
 * KOTLIN ADVANTAGE: Sealed classes + companion factory = elegant, type-safe factories.
 */

// =====================================================
// 1. SIMPLE FACTORY — Using companion object
// =====================================================

/**
 * The simplest form: a static method that creates the right subclass
 * based on input parameters.
 */
sealed class Notification {
    abstract val title: String
    abstract val message: String
    abstract fun send()

    data class Email(
        override val title: String,
        override val message: String,
        val to: String
    ) : Notification() {
        override fun send() = println("📧 Sending email to $to: $title — $message")
    }

    data class Push(
        override val title: String,
        override val message: String,
        val deviceToken: String
    ) : Notification() {
        override fun send() = println("📱 Sending push to $deviceToken: $title — $message")
    }

    data class Sms(
        override val title: String,
        override val message: String,
        val phoneNumber: String
    ) : Notification() {
        override fun send() = println("💬 Sending SMS to $phoneNumber: $title — $message")
    }

    companion object {
        // Factory method — caller doesn't need to know about concrete classes
        fun create(
            type: String,
            title: String,
            message: String,
            destination: String
        ): Notification = when (type) {
            "email" -> Email(title, message, destination)
            "push" -> Push(title, message, destination)
            "sms" -> Sms(title, message, destination)
            else -> throw IllegalArgumentException("Unknown notification type: $type")
        }
    }
}

// =====================================================
// 2. FACTORY METHOD — Interface-based
// =====================================================

/**
 * Factory Method pattern: define an interface for creation,
 * let subclasses decide which class to create.
 */
interface ViewHolderFactory {
    fun createViewHolder(viewType: Int): ViewHolder
}

// Simple ViewHolder abstraction (mimicking RecyclerView)
abstract class ViewHolder(val viewType: String) {
    abstract fun bind(data: String)
}

class TextViewHolder : ViewHolder("text") {
    override fun bind(data: String) = println("TextViewHolder: $data")
}

class ImageViewHolder : ViewHolder("image") {
    override fun bind(data: String) = println("ImageViewHolder: [image] $data")
}

class HeaderViewHolder : ViewHolder("header") {
    override fun bind(data: String) = println("=== $data ===")
}

// Concrete factory
class ContentViewHolderFactory : ViewHolderFactory {
    companion object {
        const val TYPE_TEXT = 0
        const val TYPE_IMAGE = 1
        const val TYPE_HEADER = 2
    }

    override fun createViewHolder(viewType: Int): ViewHolder = when (viewType) {
        TYPE_TEXT -> TextViewHolder()
        TYPE_IMAGE -> ImageViewHolder()
        TYPE_HEADER -> HeaderViewHolder()
        else -> throw IllegalArgumentException("Unknown view type: $viewType")
    }
}

// =====================================================
// 3. ABSTRACT FACTORY — Family of related objects
// =====================================================

/**
 * Abstract Factory creates families of related objects.
 * Useful when you have multiple themes, platforms, or variants.
 */
interface Button {
    fun render(): String
}

interface TextField {
    fun render(): String
}

// Material Design family
class MaterialButton : Button {
    override fun render() = "Material Button (rounded, elevation)"
}

class MaterialTextField : TextField {
    override fun render() = "Material TextField (outlined, label animation)"
}

// iOS-style family
class CupertinoButton : Button {
    override fun render() = "Cupertino Button (flat, system blue)"
}

class CupertinoTextField : TextField {
    override fun render() = "Cupertino TextField (simple border, no animation)"
}

// Abstract Factory interface
interface UIFactory {
    fun createButton(): Button
    fun createTextField(): TextField
}

class MaterialUIFactory : UIFactory {
    override fun createButton(): Button = MaterialButton()
    override fun createTextField(): TextField = MaterialTextField()
}

class CupertinoUIFactory : UIFactory {
    override fun createButton(): Button = CupertinoButton()
    override fun createTextField(): TextField = CupertinoTextField()
}

// Usage — client code works with ANY UI factory
fun buildForm(factory: UIFactory) {
    val button = factory.createButton()
    val textField = factory.createTextField()
    println("  Button: ${button.render()}")
    println("  TextField: ${textField.render()}")
}

/**
 * ANDROID USE CASES:
 *
 * 1. ViewModelProvider.Factory:
 *    class MyViewModelFactory(private val repo: Repository) : ViewModelProvider.Factory {
 *        override fun <T : ViewModel> create(modelClass: Class<T>): T {
 *            return MyViewModel(repo) as T
 *        }
 *    }
 *
 * 2. DiffUtil.ItemCallback — factory-like creation of diff logic per item type
 *
 * 3. Intent factories:
 *    companion object {
 *        fun newIntent(context: Context, userId: String): Intent {
 *            return Intent(context, ProfileActivity::class.java).apply {
 *                putExtra("userId", userId)
 *            }
 *        }
 *    }
 */

fun main() {
    println("=== Simple Factory (sealed class) ===")
    val email = Notification.create("email", "Hello", "Welcome!", "user@example.com")
    val push = Notification.create("push", "Alert", "New message", "device_123")
    email.send()
    push.send()

    println("\n=== Factory Method ===")
    val factory = ContentViewHolderFactory()
    val textVH = factory.createViewHolder(ContentViewHolderFactory.TYPE_TEXT)
    val imageVH = factory.createViewHolder(ContentViewHolderFactory.TYPE_IMAGE)
    val headerVH = factory.createViewHolder(ContentViewHolderFactory.TYPE_HEADER)
    headerVH.bind("News Section")
    textVH.bind("Article text goes here...")
    imageVH.bind("photo.jpg")

    println("\n=== Abstract Factory ===")
    println("Material Design:")
    buildForm(MaterialUIFactory())
    println("Cupertino Design:")
    buildForm(CupertinoUIFactory())
}
