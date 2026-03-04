package com.karas.trysome.learning.themes_to_repeat.workflow

/**
 * ============================================================
 *  CREATING NATIVE LIBRARIES — Android (Kotlin/Java)
 * ============================================================
 *
 * What is an Android library module?
 *   A module that compiles into an AAR (Android Archive) instead of an APK.
 *   Contains: compiled code, resources, manifest, ProGuard rules.
 *   Consumers add it as a dependency to use its code.
 *
 * ========================================
 *  AAR vs JAR
 * ========================================
 *
 *   +---------------+----------------------------+----------------------+
 *   |               | AAR (.aar)                 | JAR (.jar)           |
 *   +---------------+----------------------------+----------------------+
 *   | Contains      | Code + resources + manifest| Code only            |
 *   | Android-specific | Yes (layouts, drawables)| No                   |
 *   | Use for       | Android libraries          | Pure Kotlin/Java libs|
 *   | Plugin        | com.android.library        | java-library         |
 *   | Includes R.java | Yes                      | No                   |
 *   +---------------+----------------------------+----------------------+
 *
 *   AAR is essentially a ZIP containing:
 *     classes.jar, res/, AndroidManifest.xml, R.txt,
 *     proguard.txt, public.txt, assets/, jni/
 *
 * ========================================
 *  CREATING A LIBRARY MODULE
 * ========================================
 *
 *   1. In Android Studio: File → New → New Module → Android Library
 *   2. Or manually: create module with `com.android.library` plugin
 *
 * ========================================
 *  api vs implementation IN LIBRARIES
 * ========================================
 *
 *   This distinction is CRITICAL for library developers:
 *
 *   implementation — dependency is internal to your library.
 *     Consumers can't see or use it directly.
 *     Changes don't force consumer recompilation.
 *
 *   api — dependency is part of your library's public API.
 *     Consumers CAN see and use it.
 *     Changes force consumer recompilation.
 *
 *   Rule: Use `implementation` by default.
 *         Only use `api` if the dependency's types appear in your public API.
 *
 *   Example:
 *     // Your library has a public function:
 *     fun getUser(): Gson.JsonObject  // Gson is in public API → use api("gson")
 *     fun fetchData(): String          // OkHttp is internal → use implementation("okhttp")
 *
 * ========================================
 *  CONSUMER PROGUARD RULES
 * ========================================
 *
 *   When a consumer enables R8/ProGuard, they might obfuscate YOUR library's code.
 *   To prevent this, provide consumer ProGuard rules:
 *
 *   // In library's build.gradle.kts:
 *   android {
 *       defaultConfig {
 *           consumerProguardFiles("consumer-rules.pro")
 *       }
 *   }
 *
 *   // consumer-rules.pro — shipped inside the AAR, auto-applied by consumers:
 *   -keep class com.mylib.public.api.** { *; }
 *   -keep interface com.mylib.public.api.** { *; }
 *
 * ========================================
 *  RESOURCE NAMESPACING
 * ========================================
 *
 *   Problem: library resources can conflict with app resources (same name).
 *   Solution: prefix all library resources with a unique prefix.
 *
 *   android {
 *       resourcePrefix = "mylib_"  // enforces prefix on resource names
 *   }
 *
 *   // All resources must start with "mylib_":
 *   // mylib_button_primary, mylib_text_color, mylib_layout_main
 *
 * Interview one-liner:
 *   "Android libraries use com.android.library plugin and produce AAR files (code +
 *    resources + manifest). Use 'api' only for dependencies exposed in public API,
 *    'implementation' for everything else. Provide consumer ProGuard rules and use
 *    resource prefixes to avoid conflicts."
 */

// ---- LIBRARY build.gradle.kts ----

/*
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mycompany.mylib"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    // Resource prefix to avoid conflicts
    resourcePrefix = "mylib_"

    buildTypes {
        release {
            isMinifyEnabled = false  // typically false for libraries
            // Let the consuming app handle minification
        }
    }
}

dependencies {
    // Internal dependency — consumers can't access OkHttp directly
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Public API dependency — consumers can use Gson types from your API
    api("com.google.code.gson:gson:2.10.1")
}
*/


// ---- LIBRARY PUBLIC API EXAMPLE ----

/*
// Public API — what consumers can use:
package com.mycompany.mylib

class MyLibrary {
    fun initialize(context: Context, apiKey: String) {
        // internal implementation using OkHttp (consumers don't see OkHttp)
    }

    fun getData(): JsonObject {
        // Returns Gson JsonObject — that's why Gson is an 'api' dependency
    }
}
*/


// ---- PUBLISHING TO LOCAL MAVEN ----

/*
// In library's build.gradle.kts:
plugins {
    id("maven-publish")
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "com.mycompany"
                artifactId = "mylib"
                version = "1.0.0"
            }
        }
        repositories {
            mavenLocal()  // publishes to ~/.m2/repository/
        }
    }
}

// Run: ./gradlew publishToMavenLocal
// Consumer adds:
//   repositories { mavenLocal() }
//   dependencies { implementation("com.mycompany:mylib:1.0.0") }
*/


// ---- MULTI-MODULE PROJECT STRUCTURE ----

/*
project-root/
├── settings.gradle.kts
│   include(":app", ":mylib-core", ":mylib-ui")
├── app/                    ← application module (APK)
│   └── build.gradle.kts
│       dependencies { implementation(project(":mylib-core")) }
├── mylib-core/             ← library module (AAR)
│   ├── build.gradle.kts    ← com.android.library
│   ├── consumer-rules.pro
│   └── src/main/...
└── mylib-ui/               ← another library module
    └── build.gradle.kts
        dependencies { api(project(":mylib-core")) }
*/
