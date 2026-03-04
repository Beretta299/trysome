package com.karas.trysome.learning.themes_to_repeat.android_core

/**
 * ============================================================
 *  Q6: PROGUARD / R8
 * ============================================================
 *
 * What it does (3 things):
 *   1. Code shrinking — removes unused classes, methods, fields. Reduces APK size.
 *   2. Obfuscation — renames classes/methods to short names (a, b, c). Harder to reverse engineer.
 *   3. Optimization — inlines methods, removes dead branches, optimizes bytecode.
 *
 * ProGuard vs R8:
 *   R8 is Google's replacement — faster, same rule format, default since AGP 3.4.
 *
 * Enabled in build.gradle:
 *   buildTypes {
 *       release {
 *           isMinifyEnabled = true
 *           proguardFiles(
 *               getDefaultProguardFile("proguard-android-optimize.txt"),
 *               "proguard-rules.pro"
 *           )
 *       }
 *   }
 *
 * Keep rules — needed for:
 *   - Reflection-based libraries (Gson, Retrofit)
 *   - JNI calls
 *   - Parcelable implementations
 *   Example: -keep class com.myapp.data.model.** { *; }
 *
 * Debugging:
 *   - mapping.txt maps obfuscated names back to originals
 *   - Use -dontwarn and -keep rules
 *
 * What breaks most often:
 *   Reflection-based libraries (Gson, Retrofit), JNI, Parcelable
 *
 * Interview one-liner:
 *   "ProGuard/R8 shrinks, obfuscates, and optimizes code in release builds —
 *    reducing APK size and making reverse engineering harder. You need keep rules
 *    for anything accessed via reflection."
 */
