package com.karas.trysome.learning.themes_to_repeat.android_core

import android.os.Parcel
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * ============================================================
 *  Q9: @PARCELIZE / PARCELABLE
 * ============================================================
 *
 * What is Parcelable?
 *   Android's serialization mechanism for passing objects between components
 *   (Activities, Fragments, Services) via Intents and Bundles.
 *
 * Parcelable vs Serializable:
 *   +------------------+------------------+-------------------+
 *   |                  | Parcelable       | Serializable      |
 *   +------------------+------------------+-------------------+
 *   | Speed            | ~10x faster      | Slow (reflection) |
 *   | Boilerplate      | A lot (manual)   | Zero (just marker)|
 *   | Android-specific | Yes              | No (Java standard)|
 *   | With @Parcelize  | Zero boilerplate | N/A               |
 *   +------------------+------------------+-------------------+
 *
 * What @Parcelize does:
 *   Auto-generates writeToParcel() and CREATOR at compile time.
 *   You just add the annotation + implement Parcelable interface.
 *   Requires: id("kotlin-parcelize") Gradle plugin.
 *
 * What happens if you REMOVE @Parcelize but KEEP : Parcelable?
 *   COMPILE ERROR — you must manually implement:
 *     1. writeToParcel(parcel: Parcel, flags: Int)
 *     2. describeContents(): Int
 *     3. companion object CREATOR : Parcelable.Creator<T>
 *
 * Use cases:
 *   - Passing data between Activities via Intent extras
 *   - Passing data to Fragments via arguments Bundle
 *   - Saving state in onSaveInstanceState
 *   - Navigation component safe args
 *
 * Interview one-liner:
 *   "@Parcelize auto-generates Parcelable boilerplate (writeToParcel and CREATOR)
 *    at compile time. Without it, you must manually implement serialization for each
 *    field. Parcelable is ~10x faster than Serializable because it avoids reflection."
 */

// ---- WITH @Parcelize (the modern way) ----

@Parcelize
data class UserParcelize(
    val name: String,
    val age: Int,
    val email: String?
) : Parcelable

// That's it! The plugin generates everything.
// Usage:
// intent.putExtra("user", UserParcelize("Alice", 25, "alice@mail.com"))
// val user = intent.getParcelableExtra<UserParcelize>("user")


// ---- WITHOUT @Parcelize (manual implementation) ----
// This is what you'd have to write if you removed @Parcelize:

data class UserManual(
    val name: String,
    val age: Int,
    val email: String?
) : Parcelable {

    // 1. Write each field to the Parcel (ORDER MATTERS — must match read order)
    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(name)
        parcel.writeInt(age)
        parcel.writeString(email)  // nullable is fine — writeString handles null
    }

    override fun describeContents(): Int = 0

    // 2. CREATOR companion — factory that reads from Parcel
    companion object CREATOR : Parcelable.Creator<UserManual> {
        override fun createFromParcel(parcel: Parcel): UserManual {
            return UserManual(
                name = parcel.readString()!!,
                age = parcel.readInt(),
                email = parcel.readString()  // can be null
            )
        }

        override fun newArray(size: Int): Array<UserManual?> {
            return arrayOfNulls(size)
        }
    }
}


// ---- PASSING BETWEEN ACTIVITIES ----

/*
// Sending:
val intent = Intent(this, DetailActivity::class.java)
intent.putExtra("user", UserParcelize("Alice", 25, "alice@mail.com"))
startActivity(intent)

// Receiving (in DetailActivity):
val user = intent.getParcelableExtra<UserParcelize>("user")
*/


// ---- PASSING TO FRAGMENTS ----

/*
// Creating fragment with arguments:
fun newInstance(user: UserParcelize): MyFragment {
    return MyFragment().apply {
        arguments = Bundle().apply {
            putParcelable("user", user)
        }
    }
}

// Reading in fragment:
val user = arguments?.getParcelable<UserParcelize>("user")
*/


// ---- PARCELIZE WITH COMPLEX TYPES ----

@Parcelize
data class Order(
    val id: Long,
    val items: List<String>,              // List is supported
    val metadata: Map<String, String>,     // Map is supported
    val createdAt: Long
) : Parcelable

// Supported types with @Parcelize:
// - Primitives (Int, Long, Float, Double, Boolean, Char, Byte)
// - String, CharSequence
// - Parcelable objects
// - Collections: List, Set, Map, Array
// - Enums
// - NOT supported: custom classes that aren't Parcelable (use @TypeParceler)
