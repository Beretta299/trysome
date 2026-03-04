package com.karas.trysome.learning.themes_to_repeat.kotlin_fundamentals

/**
 * ============================================================
 *  GENERICS VARIANCE — in/out KEYWORDS
 * ============================================================
 *
 * The problem:
 *   Is List<Dog> a subtype of List<Animal>? In Java, generics are INVARIANT
 *   by default — so no. Kotlin solves this elegantly with `in` and `out`.
 *
 * Three types of variance:
 *
 *   1. COVARIANCE (out) — "producer"
 *      - Class<out T> means T is only used as OUTPUT (return type)
 *      - Preserves subtype relationship: if Dog : Animal, then Box<Dog> : Box<Animal>
 *      - Mnemonic: "out" = output = producer = extends
 *
 *   2. CONTRAVARIANCE (in) — "consumer"
 *      - Class<in T> means T is only used as INPUT (parameter type)
 *      - Reverses subtype relationship: if Dog : Animal, then Box<Animal> : Box<Dog>
 *      - Mnemonic: "in" = input = consumer = super
 *
 *   3. INVARIANCE (default) — neither in nor out
 *      - Class<T> means T can be both input and output
 *      - No subtype relationship at all
 *
 * Java equivalent (PECS rule):
 *   out T  ↔  ? extends T  (Producer Extends)
 *   in T   ↔  ? super T    (Consumer Super)
 *
 * Declaration-site vs use-site variance:
 *   - Declaration-site: modifier on the class itself (Kotlin way)
 *     class Box<out T>(val value: T)
 *   - Use-site: modifier at the call site (Java way, also available in Kotlin)
 *     fun copy(from: Array<out Any>, to: Array<Any>)
 *
 * Real Android/Kotlin examples:
 *   - List<out T> — covariant, you can only read from it
 *   - LiveData<T> — effectively covariant (only exposes getValue)
 *   - Comparable<in T> — contravariant, you pass T into compareTo()
 *   - MutableList<T> — invariant, you both read and write
 *
 * Interview one-liner:
 *   "`out` makes a generic covariant (producer — can only return T), preserving
 *    the subtype relationship. `in` makes it contravariant (consumer — can only
 *    accept T), reversing the relationship. It's Kotlin's equivalent of Java's
 *    ? extends T and ? super T."
 */

// ---- COVARIANCE (out) — Producer ----

open class Animal(val name: String)
class Dog(name: String) : Animal(name)
class Cat(name: String) : Animal(name)

// out T = this class only PRODUCES T (returns it), never consumes it
class AnimalShelter<out T : Animal>(private val animal: T) {
    fun getAnimal(): T = animal       // OK — returning T (producing)
    // fun setAnimal(a: T) {}         // COMPILE ERROR — can't accept T as input with 'out'
}

fun covariantExample() {
    val dogShelter: AnimalShelter<Dog> = AnimalShelter(Dog("Rex"))

    // Because of `out`, AnimalShelter<Dog> IS a subtype of AnimalShelter<Animal>
    val animalShelter: AnimalShelter<Animal> = dogShelter  // OK!

    val animal: Animal = animalShelter.getAnimal()  // returns Dog as Animal
    println(animal.name)  // "Rex"
}


// ---- CONTRAVARIANCE (in) — Consumer ----

// in T = this class only CONSUMES T (accepts it as parameter), never produces it
class AnimalHandler<in T : Animal> {
    fun handle(animal: T) {           // OK — accepting T (consuming)
        println("Handling: ${animal.name}")
    }
    // fun getAnimal(): T = ...       // COMPILE ERROR — can't return T with 'in'
}

fun contravariantExample() {
    val animalHandler: AnimalHandler<Animal> = AnimalHandler()

    // Because of `in`, AnimalHandler<Animal> IS a subtype of AnimalHandler<Dog>
    // (reversed! Animal handler can handle any animal, including dogs)
    val dogHandler: AnimalHandler<Dog> = animalHandler  // OK!

    dogHandler.handle(Dog("Rex"))  // "Handling: Rex"
}


// ---- INVARIANCE (default) — Both producer and consumer ----

class AnimalCage<T : Animal>(var animal: T) {
    fun getAnimal(): T = animal       // produces T
    fun setAnimal(a: T) { animal = a } // consumes T
}

fun invariantExample() {
    val dogCage: AnimalCage<Dog> = AnimalCage(Dog("Rex"))

    // val animalCage: AnimalCage<Animal> = dogCage    // COMPILE ERROR — invariant!
    // val catCage: AnimalCage<Cat> = dogCage           // COMPILE ERROR — invariant!
}


// ---- USE-SITE VARIANCE (like Java wildcards) ----

// When you can't modify the class, use variance at the call site
fun copyAnimals(
    from: Array<out Animal>,   // producer — can only read
    to: Array<in Animal>       // consumer — can only write
) {
    for (i in from.indices) {
        to[i] = from[i]
    }
}

fun useSiteExample() {
    val dogs: Array<Dog> = arrayOf(Dog("Rex"), Dog("Buddy"))
    val animals: Array<Animal> = arrayOf(Cat("Whiskers"), Cat("Luna"))

    copyAnimals(from = dogs, to = animals)
    // animals is now [Rex, Buddy]
}


// ---- STAR PROJECTION (*) — when you don't care about the type ----

fun printAll(list: List<*>) {
    // * means "I don't know or care about the type"
    // You can read elements as Any?, but can't write
    for (item in list) {
        println(item)
    }
}

// ---- REAL-WORLD ANDROID EXAMPLES ----

/*
// LiveData is effectively covariant — you observe (read) values
// class LiveData<T> {
//     fun getValue(): T?
//     fun observe(owner: LifecycleOwner, observer: Observer<in T>)
//     // Note: Observer<in T> is CONTRAVARIANT — it consumes T
// }

// Comparable is contravariant — you pass T into compareTo
// interface Comparable<in T> {
//     fun compareTo(other: T): Int
// }

// List is covariant — read-only, you only get items out
// interface List<out E> : Collection<E> {
//     operator fun get(index: Int): E
// }

// MutableList is invariant — you both read and write
// interface MutableList<E> : List<E>, MutableCollection<E> {
//     operator fun set(index: Int, element: E): E
//     fun add(element: E): Boolean
// }
*/
