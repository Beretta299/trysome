package com.karas.trysome.learning.design_patterns.behavioral

/**
 * =====================================================
 * OBSERVER PATTERN
 * =====================================================
 *
 * PROBLEM: One object changes state, and multiple other objects need to
 * know about it — but you don't want tight coupling between them.
 *
 * SOLUTION: Define a one-to-many dependency. When the subject changes,
 * all registered observers are notified automatically.
 *
 * ANDROID: This is EVERYWHERE in Android:
 * - LiveData is an Observer implementation
 * - Flow/StateFlow is reactive Observer
 * - OnClickListener, TextWatcher, BroadcastReceiver — all Observer pattern
 * - Even the Activity lifecycle callbacks are Observer-like
 */

// =====================================================
// 1. CLASSIC OBSERVER PATTERN
// =====================================================

// Observer interface
interface EventObserver<T> {
    fun onUpdate(data: T)
}

// Subject (Observable) — manages observers and sends notifications
class EventSubject<T> {
    private val observers = mutableListOf<EventObserver<T>>()

    fun subscribe(observer: EventObserver<T>) {
        observers.add(observer)
    }

    fun unsubscribe(observer: EventObserver<T>) {
        observers.remove(observer)
    }

    fun notify(data: T) {
        observers.forEach { it.onUpdate(data) }
    }
}

// =====================================================
// 2. KOTLIN-STYLE — Using lambdas
// =====================================================

/**
 * Modern Kotlin style uses lambdas instead of interface implementation.
 * This is similar to how LiveData.observe() works.
 */
class Observable<T>(initialValue: T) {
    private var value: T = initialValue
    private val listeners = mutableListOf<(T) -> Unit>()

    fun observe(listener: (T) -> Unit) {
        listeners.add(listener)
        listener(value)  // Emit current value immediately (like LiveData)
    }

    fun removeObserver(listener: (T) -> Unit) {
        listeners.remove(listener)
    }

    fun setValue(newValue: T) {
        value = newValue
        listeners.forEach { it(newValue) }
    }

    fun getValue(): T = value
}

// =====================================================
// 3. PRACTICAL — LiveData-like implementation
// =====================================================

/**
 * Simplified LiveData showing the Observer pattern with lifecycle awareness.
 */
class SimpleLiveData<T> {
    private var data: T? = null
    private val observers = mutableMapOf<String, (T) -> Unit>()

    fun observe(owner: String, observer: (T) -> Unit) {
        observers[owner] = observer
        // Deliver current value if available
        data?.let { observer(it) }
    }

    fun removeObservers(owner: String) {
        observers.remove(owner)
    }

    fun postValue(value: T) {
        data = value
        observers.values.forEach { it(value) }
    }
}

// =====================================================
// 4. EVENT BUS — Multi-event Observer
// =====================================================

/**
 * A typed event bus — demonstrates Observer with multiple event types.
 * Note: In production, prefer StateFlow/SharedFlow over custom event buses.
 */
class TypedEventBus {
    val listeners = mutableMapOf<Class<*>, MutableList<(Any) -> Unit>>()

    @Suppress("UNCHECKED_CAST")
    inline fun <reified T : Any> on(noinline handler: (T) -> Unit) {
        val handlers = listeners.getOrPut(T::class.java) { mutableListOf() }
        handlers.add(handler as (Any) -> Unit)
    }

    fun emit(event: Any) {
        listeners[event::class.java]?.forEach { it(event) }
    }
}

// Event types
data class UserLoggedIn(val userId: String)
data class ItemPurchased(val itemId: String, val amount: Double)
data class ErrorOccurred(val message: String)

/**
 * ANDROID USE CASES:
 *
 * 1. LiveData:
 *    viewModel.users.observe(viewLifecycleOwner) { users ->
 *        adapter.submitList(users)  // Observer callback
 *    }
 *
 * 2. StateFlow (coroutines):
 *    lifecycleScope.launch {
 *        viewModel.uiState.collect { state ->  // Observer
 *            updateUI(state)
 *        }
 *    }
 *
 * 3. OnClickListener:
 *    button.setOnClickListener { /* observer callback */ }
 *
 * 4. BroadcastReceiver:
 *    registerReceiver(myReceiver, IntentFilter("MY_ACTION"))
 *
 * INTERVIEW TIP:
 * Q: "What's the difference between Observer and Pub/Sub?"
 * A: Observer: subject knows its observers directly (LiveData knows its observers).
 *    Pub/Sub: publishers and subscribers don't know each other; a message broker
 *    sits in between (like EventBus or message queues).
 */

fun main() {
    println("=== Classic Observer ===")
    val subject = EventSubject<String>()

    val observer1 = object : EventObserver<String> {
        override fun onUpdate(data: String) = println("Observer 1 received: $data")
    }
    val observer2 = object : EventObserver<String> {
        override fun onUpdate(data: String) = println("Observer 2 received: $data")
    }

    subject.subscribe(observer1)
    subject.subscribe(observer2)
    subject.notify("Hello!")
    subject.unsubscribe(observer1)
    subject.notify("World!")

    println("\n=== Kotlin Lambda Observer ===")
    val counter = Observable(0)
    counter.observe { println("Display A: count = $it") }
    counter.observe { println("Display B: count = $it") }
    counter.setValue(1)
    counter.setValue(2)

    println("\n=== LiveData-like Observer ===")
    val liveData = SimpleLiveData<String>()
    liveData.observe("Activity") { println("Activity sees: $it") }
    liveData.observe("Fragment") { println("Fragment sees: $it") }
    liveData.postValue("Loading...")
    liveData.postValue("Data loaded!")
    liveData.removeObservers("Fragment")
    liveData.postValue("Updated!")

    println("\n=== Typed Event Bus ===")
    val bus = TypedEventBus()
    bus.on<UserLoggedIn> { println("Auth module: ${it.userId} logged in") }
    bus.on<ItemPurchased> { println("Payment module: ${it.itemId} for $${it.amount}") }
    bus.on<ErrorOccurred> { println("Error handler: ${it.message}") }

    bus.emit(UserLoggedIn("user_123"))
    bus.emit(ItemPurchased("item_456", 29.99))
    bus.emit(ErrorOccurred("Network timeout"))
}
