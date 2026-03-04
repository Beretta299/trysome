package com.karas.trysome.learning.themes_to_repeat.architecture

/**
 * ============================================================
 *  MEMORY LEAKS — Common Causes & Detection
 * ============================================================
 *
 * What is a memory leak?
 *   An object no longer needed but can't be garbage collected because
 *   something still holds a reference to it.
 *
 * Top causes in Android:
 *
 *   1. Singleton holding Activity context → use applicationContext
 *   2. Anonymous inner class holding outer Activity reference
 *      → use static class + WeakReference, or coroutines
 *   3. Unregistered listeners/callbacks
 *      → always pair register/unregister in onResume/onPause
 *   4. GlobalScope coroutines → use lifecycleScope/viewModelScope
 *   5. Fragment view binding not cleared in onDestroyView
 *   6. Handler with delayed messages holding Activity reference
 *   7. Static references to Views or Activities
 *
 * Detection tools:
 *   1. LeakCanary — automatic detection, shows reference chain
 *      debugImplementation("com.squareup.leakcanary:leakcanary-android:2.13")
 *   2. Android Studio Profiler — heap dump analysis
 *   3. StrictMode — detectActivityLeaks(), detectLeakedClosableObjects()
 *
 * Interview one-liner:
 *   "Common leaks: singleton holding Activity context, unregistered listeners,
 *    GlobalScope coroutines, Fragment binding not cleared. Detect with LeakCanary
 *    (automatic, shows full reference chain) and Android Studio Profiler."
 */
