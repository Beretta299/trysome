package com.karas.trysome.learning.design_patterns.overview

/**
 * =====================================================
 * DESIGN PATTERNS — Overview of All Three Groups
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Design patterns are reusable solutions to common software design problems.
 * They provide a shared vocabulary for developers and are heavily tested
 * in Android interviews. Knowing patterns helps you recognize existing
 * solutions in frameworks (Android SDK, Retrofit, Room) and write better code.
 *
 * THE THREE GROUPS (Gang of Four classification):
 *
 * ┌──────────────────────────────────────────────────────────────────────┐
 * │ 1. CREATIONAL PATTERNS — How objects are created                    │
 * │    Focus: Object creation mechanisms                                │
 * │    Goal: Create objects in a manner suitable to the situation        │
 * │                                                                      │
 * │    • Singleton — Exactly one instance, global access                 │
 * │    • Factory Method — Let subclasses decide which class to create    │
 * │    • Abstract Factory — Family of related objects without specifying │
 * │      concrete classes                                                │
 * │    • Builder — Construct complex objects step by step                │
 * │    • Prototype — Clone existing objects                              │
 * ├──────────────────────────────────────────────────────────────────────┤
 * │ 2. STRUCTURAL PATTERNS — How objects are composed                   │
 * │    Focus: Class/object composition and relationships                 │
 * │    Goal: Simplify the structure by identifying relationships         │
 * │                                                                      │
 * │    • Adapter — Convert one interface to another                      │
 * │    • Decorator — Add responsibilities dynamically                    │
 * │    • Facade — Simplified interface to a complex subsystem            │
 * │    • Proxy — Placeholder for another object                          │
 * │    • Bridge — Separate abstraction from implementation               │
 * │    • Composite — Tree structures, treat individual/group uniformly   │
 * │    • Flyweight — Share common state between objects                   │
 * ├──────────────────────────────────────────────────────────────────────┤
 * │ 3. BEHAVIORAL PATTERNS — How objects interact                       │
 * │    Focus: Communication between objects                              │
 * │    Goal: Define how objects interact and distribute responsibility   │
 * │                                                                      │
 * │    • Observer — Notify dependents of state changes                   │
 * │    • Strategy — Interchangeable algorithms                           │
 * │    • Command — Encapsulate actions as objects                        │
 * │    • State — Change behavior based on internal state                 │
 * │    • Template Method — Define algorithm skeleton, let steps vary     │
 * │    • Iterator — Sequential access without exposing internals         │
 * │    • Mediator — Reduce chaotic dependencies between objects          │
 * │    • Chain of Responsibility — Pass request along a chain            │
 * │    • Visitor — Add operations to objects without modifying them      │
 * │    • Memento — Save/restore object state                             │
 * └──────────────────────────────────────────────────────────────────────┘
 *
 * PATTERNS IN ANDROID:
 *
 * • Singleton     → Application class, Room database, Retrofit instance
 * • Factory       → ViewModelProvider.Factory, Intent.createChooser()
 * • Builder       → AlertDialog.Builder, Notification.Builder, Retrofit.Builder
 * • Adapter       → RecyclerView.Adapter, ArrayAdapter, ListAdapter
 * • Decorator     → ContextWrapper, Java I/O streams (BufferedReader wraps Reader)
 * • Facade        → Retrofit (hides OkHttp + converter + call adapter complexity)
 * • Observer      → LiveData, Flow, RxJava, OnClickListener
 * • Strategy      → Comparator, DiffUtil.ItemCallback, Interceptor
 * • Command       → Runnable, View.OnClickListener (encapsulated action)
 * • Iterator      → Cursor, Iterator<T>, Sequence
 * • Template      → Activity lifecycle (onCreate, onStart — framework calls skeleton)
 * • Mediator      → NavController (mediates between fragments)
 *
 * EACH PATTERN FILE IN THIS PACKAGE FOLLOWS THIS STRUCTURE:
 * 1. Problem statement — what problem does this pattern solve?
 * 2. Solution — how does the pattern solve it?
 * 3. Kotlin implementation — clean, idiomatic code
 * 4. Android use case — where you see this in real Android development
 * 5. Interview tips — common questions and answers
 */

fun main() {
    println("Design Patterns Overview")
    println("========================")
    println()
    println("Creational (how objects are created):")
    println("  - Singleton, Factory, Builder, Abstract Factory, Prototype")
    println()
    println("Structural (how objects are composed):")
    println("  - Adapter, Decorator, Facade, Proxy, Bridge, Composite, Flyweight")
    println()
    println("Behavioral (how objects interact):")
    println("  - Observer, Strategy, Command, State, Template, Iterator, Mediator")
    println()
    println("See individual files in each sub-package for detailed implementations.")
}
