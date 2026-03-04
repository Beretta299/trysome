package com.karas.trysome.learning.themes_to_repeat.build_tools

/**
 * ============================================================
 *  GRADLE — Build System Basics
 * ============================================================
 *
 * What is Gradle?
 *   A build automation tool that compiles, tests, and packages your app.
 *   Android uses Gradle as its official build system.
 *   Configurable via Groovy DSL (.gradle) or Kotlin DSL (.gradle.kts).
 *
 * ========================================
 *  BUILD LIFECYCLE (3 phases)
 * ========================================
 *
 *   1. Initialization — finds which projects are in the build
 *      - Reads settings.gradle.kts
 *      - Determines single-project or multi-project build
 *
 *   2. Configuration — configures all tasks (creates task graph)
 *      - Executes ALL build.gradle.kts files
 *      - Creates and configures tasks (but doesn't run them yet)
 *      - Builds a DAG (directed acyclic graph) of task dependencies
 *
 *   3. Execution — runs the requested tasks
 *      - Executes tasks in dependency order
 *      - Only runs tasks that are needed (up-to-date checks)
 *
 * ========================================
 *  DEPENDENCY CONFIGURATIONS
 * ========================================
 *
 *   implementation — dependency is available at compile and runtime,
 *                    but NOT exposed to consumers (other modules).
 *                    Most common. Use this by default.
 *
 *   api — dependency is available at compile and runtime,
 *         AND exposed to consumers. When this dependency changes,
 *         all consumers must recompile. Use sparingly.
 *
 *   compileOnly — available at compile time only, not in APK.
 *                 Use for: annotation processors, compile-time checks.
 *
 *   runtimeOnly — available at runtime only, not during compilation.
 *                 Use for: logging backends, database drivers.
 *
 *   testImplementation — only for unit tests (src/test/)
 *   androidTestImplementation — only for instrumented tests (src/androidTest/)
 *
 *   +-------------------+----------+---------+------------------+
 *   | Configuration     | Compile  | Runtime | Exposed to       |
 *   |                   | time     |         | consumers?       |
 *   +-------------------+----------+---------+------------------+
 *   | implementation    | Yes      | Yes     | No               |
 *   | api               | Yes      | Yes     | Yes              |
 *   | compileOnly       | Yes      | No      | No               |
 *   | runtimeOnly       | No       | Yes     | No               |
 *   +-------------------+----------+---------+------------------+
 *
 * ========================================
 *  VERSION CATALOGS (libs.versions.toml)
 * ========================================
 *
 *   Centralized dependency version management (Gradle 7.0+).
 *   File: gradle/libs.versions.toml
 *
 *   [versions]
 *   kotlin = "1.9.22"
 *   retrofit = "2.9.0"
 *
 *   [libraries]
 *   retrofit-core = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
 *   retrofit-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
 *
 *   [bundles]
 *   retrofit = ["retrofit-core", "retrofit-gson"]
 *
 *   [plugins]
 *   android-application = { id = "com.android.application", version = "8.2.0" }
 *
 *   // Usage in build.gradle.kts:
 *   dependencies {
 *       implementation(libs.retrofit.core)
 *       implementation(libs.bundles.retrofit)
 *   }
 *
 * ========================================
 *  BUILD VARIANTS
 * ========================================
 *
 *   Build Type + Product Flavor = Build Variant
 *
 *   Build Types (how to build):
 *     - debug — debuggable, no minification, debug signing
 *     - release — minified, obfuscated, release signing
 *
 *   Product Flavors (what to build):
 *     - Define different versions of your app
 *     - Grouped by flavorDimensions
 *
 *   Example:
 *     flavorDimensions += "environment"
 *     productFlavors {
 *         create("staging") { dimension = "environment"; applicationIdSuffix = ".staging" }
 *         create("production") { dimension = "environment" }
 *     }
 *     // Variants: stagingDebug, stagingRelease, productionDebug, productionRelease
 *
 * ========================================
 *  GRADLE WRAPPER
 * ========================================
 *
 *   What: A script (gradlew) that downloads and uses a specific Gradle version.
 *   Why: Ensures everyone on the team uses the same Gradle version.
 *   Files:
 *     gradlew (Unix), gradlew.bat (Windows)
 *     gradle/wrapper/gradle-wrapper.properties (specifies version)
 *     gradle/wrapper/gradle-wrapper.jar (bootstrapper)
 *
 *   Always use ./gradlew, never gradle directly.
 *
 * ========================================
 *  CUSTOM TASKS
 * ========================================
 *
 * Interview one-liner:
 *   "Gradle builds have 3 phases: initialization (find projects), configuration
 *    (create task graph), execution (run tasks). Use 'implementation' for internal
 *    dependencies and 'api' only when you need to expose a dependency to consumers."
 */

// ---- CUSTOM TASK EXAMPLE ----

/*
// In build.gradle.kts:
tasks.register("printVersionInfo") {
    group = "custom"
    description = "Prints app version information"

    doLast {
        println("App version: ${project.version}")
        println("Gradle version: ${gradle.gradleVersion}")
    }
}

// Run: ./gradlew printVersionInfo

// Task with input/output (supports up-to-date checks):
abstract class GenerateConfigTask : DefaultTask() {
    @get:Input
    abstract val environment: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val config = when (environment.get()) {
            "staging" -> "BASE_URL=https://staging.api.com"
            "production" -> "BASE_URL=https://api.com"
            else -> error("Unknown environment")
        }
        outputFile.get().asFile.writeText(config)
    }
}

tasks.register<GenerateConfigTask>("generateConfig") {
    environment.set("staging")
    outputFile.set(layout.buildDirectory.file("config.properties"))
}
*/


// ---- DEPENDENCY RESOLUTION STRATEGY ----

/*
// Force a specific version:
configurations.all {
    resolutionStrategy {
        force("com.google.guava:guava:31.1-android")
    }
}

// Fail on version conflicts:
configurations.all {
    resolutionStrategy {
        failOnVersionConflict()
    }
}

// Exclude transitive dependency:
implementation("com.example:library:1.0") {
    exclude(group = "org.unwanted", module = "unwanted-lib")
}
*/
