package com.karas.trysome.learning.themes_to_repeat.build_tools

/**
 * ============================================================
 *  GRADLE PLUGINS — Writing Custom Plugins
 * ============================================================
 *
 * What is a Gradle plugin?
 *   A reusable piece of build logic that can be shared across projects.
 *   Plugins add tasks, configurations, and conventions to builds.
 *
 * Types of plugins:
 *
 *   1. Script Plugin — a .gradle/.gradle.kts file applied from another file
 *      - Simple, no compilation needed
 *      - Good for: shared build logic within a project
 *      - apply(from = "common-config.gradle.kts")
 *
 *   2. Precompiled Script Plugin (buildSrc / convention plugin)
 *      - Lives in buildSrc/ or build-logic/ directory
 *      - Compiled before the main build
 *      - Good for: shared conventions across modules in same project
 *
 *   3. Binary Plugin — compiled, published, distributed as a JAR
 *      - Written in Kotlin, Java, or Groovy
 *      - Published to Maven / Gradle Plugin Portal
 *      - Good for: sharing across multiple projects / organizations
 *
 * ========================================
 *  WRITING A SIMPLE PLUGIN (Kotlin)
 * ========================================
 *
 * A plugin implements the Plugin<Project> interface.
 * The apply() method is called when the plugin is applied to a project.
 *
 * ========================================
 *  EXTENSION OBJECTS
 * ========================================
 *
 * Extensions let users configure your plugin from their build.gradle:
 *
 *   // Plugin creates extension:
 *   project.extensions.create("myPlugin", MyPluginExtension::class.java)
 *
 *   // User configures in build.gradle.kts:
 *   myPlugin {
 *       apiKey = "abc123"
 *       enableFeature = true
 *   }
 *
 * ========================================
 *  APPLYING PLUGINS
 * ========================================
 *
 *   // Modern (plugins block — type-safe, recommended):
 *   plugins {
 *       id("com.android.application") version "8.2.0"
 *       id("my.custom.plugin") version "1.0.0"
 *   }
 *
 *   // Legacy (buildscript + apply):
 *   buildscript {
 *       dependencies { classpath("com.example:my-plugin:1.0.0") }
 *   }
 *   apply(plugin = "my.custom.plugin")
 *
 * Interview one-liner:
 *   "Gradle plugins encapsulate reusable build logic. You can write them in buildSrc
 *    for project-internal use or as binary plugins for distribution. They implement
 *    Plugin<Project>, can expose configuration via extension objects, and register
 *    custom tasks."
 */

// ---- SIMPLE PLUGIN EXAMPLE ----

/*
// File: buildSrc/src/main/kotlin/MyCustomPlugin.kt

import org.gradle.api.Plugin
import org.gradle.api.Project

// Extension object — configuration DSL for the plugin
open class MyPluginExtension {
    var appName: String = "DefaultApp"
    var enableAnalytics: Boolean = false
    var apiBaseUrl: String = ""
}

class MyCustomPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        // 1. Create extension (adds "myPlugin { }" DSL block)
        val extension = project.extensions.create(
            "myPlugin",
            MyPluginExtension::class.java
        )

        // 2. Register tasks
        project.tasks.register("printConfig") {
            group = "my-plugin"
            description = "Prints plugin configuration"

            doLast {
                println("App Name: ${extension.appName}")
                println("Analytics: ${extension.enableAnalytics}")
                println("API URL: ${extension.apiBaseUrl}")
            }
        }

        // 3. Hook into existing tasks
        project.afterEvaluate {
            // Configuration is resolved by now
            if (extension.enableAnalytics) {
                println("Analytics is enabled for ${extension.appName}")
            }
        }
    }
}
*/


// ---- USAGE IN build.gradle.kts ----

/*
plugins {
    id("my-custom-plugin")  // if in buildSrc, just use the class name
}

myPlugin {
    appName = "MyAwesomeApp"
    enableAnalytics = true
    apiBaseUrl = "https://api.example.com"
}

// Run: ./gradlew printConfig
// Output:
//   App Name: MyAwesomeApp
//   Analytics: true
//   API URL: https://api.example.com
*/


// ---- buildSrc STRUCTURE ----

/*
project-root/
├── buildSrc/
│   ├── build.gradle.kts          ← buildSrc's own build file
│   │   plugins { `kotlin-dsl` }
│   │   repositories { mavenCentral() }
│   └── src/main/kotlin/
│       ├── MyCustomPlugin.kt      ← plugin implementation
│       └── android-library-conventions.gradle.kts  ← convention plugin
└── app/
    └── build.gradle.kts           ← applies the plugin
*/


// ---- CONVENTION PLUGIN (buildSrc) ----

/*
// File: buildSrc/src/main/kotlin/android-library-conventions.gradle.kts
// Precompiled script plugin — automatically available by filename

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Usage in any module:
// plugins { id("android-library-conventions") }
// All the common config is applied automatically!
*/


// ---- PUBLISHING A BINARY PLUGIN ----

/*
// File: plugin/build.gradle.kts
plugins {
    `kotlin-dsl`
    `maven-publish`
    `java-gradle-plugin`
}

gradlePlugin {
    plugins {
        create("myPlugin") {
            id = "com.example.my-plugin"
            implementationClass = "com.example.MyCustomPlugin"
            displayName = "My Custom Plugin"
            description = "Does awesome things"
        }
    }
}

publishing {
    repositories {
        maven {
            url = uri("https://maven.example.com/releases")
            credentials {
                username = project.findProperty("maven.user") as? String
                password = project.findProperty("maven.password") as? String
            }
        }
    }
}

// Publish: ./gradlew publish
// Consumer: plugins { id("com.example.my-plugin") version "1.0.0" }
*/


// ---- GROOVY VS KOTLIN FOR PLUGINS ----

/*
// Groovy (build.gradle):
//   - More concise, dynamic typing
//   - Historical default for Gradle
//   - Weaker IDE support (no autocomplete)

// Kotlin (build.gradle.kts):
//   - Type-safe, better IDE support (autocomplete, refactoring)
//   - Now the recommended default
//   - Slightly more verbose
//   - Better for complex logic

// For plugins: Kotlin is recommended for new development
*/
