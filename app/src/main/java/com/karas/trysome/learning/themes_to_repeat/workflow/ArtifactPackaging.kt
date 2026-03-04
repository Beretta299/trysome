package com.karas.trysome.learning.themes_to_repeat.workflow

/**
 * ============================================================
 *  ARTIFACT PACKAGING — Publishing & Distributing Dependencies
 * ============================================================
 *
 * What is artifact publishing?
 *   Building your library (AAR/JAR) and uploading it to a Maven repository
 *   so other projects can add it as a dependency.
 *
 * ========================================
 *  MAVEN REPOSITORIES
 * ========================================
 *
 *   Local Maven (~/.m2/repository/):
 *     - On your machine only, for development/testing
 *     - ./gradlew publishToMavenLocal
 *
 *   Remote Maven (Artifactory, Nexus, GitHub Packages):
 *     - Shared with team / organization
 *     - Requires authentication
 *
 *   Maven Central (public):
 *     - Public repository for open-source libraries
 *     - Requires signing with GPG key + Sonatype account
 *     - Most Android libraries are here
 *
 * ========================================
 *  SEMANTIC VERSIONING (SemVer)
 * ========================================
 *
 *   Format: MAJOR.MINOR.PATCH (e.g., 2.1.3)
 *
 *   MAJOR — breaking changes (incompatible API changes)
 *   MINOR — new features (backwards compatible)
 *   PATCH — bug fixes (backwards compatible)
 *
 *   Pre-release: 1.0.0-alpha, 1.0.0-beta.1, 1.0.0-rc.1
 *   Snapshot: 1.0.0-SNAPSHOT (development version, can change)
 *
 * ========================================
 *  POM FILE
 * ========================================
 *
 *   POM (Project Object Model) — XML file describing the artifact:
 *     - groupId, artifactId, version (GAV coordinates)
 *     - Dependencies (transitive — consumers auto-get them)
 *     - License, developers, SCM info
 *
 *   Generated automatically by maven-publish plugin.
 *   Consumers use GAV to add dependency:
 *     implementation("com.mycompany:mylib:1.0.0")
 *                     ↑ groupId   ↑ artifactId  ↑ version
 *
 * ========================================
 *  MAVEN-PUBLISH PLUGIN
 * ========================================
 *
 *   The standard Gradle plugin for publishing artifacts.
 *
 * Interview one-liner:
 *   "We publish Android libraries as AAR artifacts to Maven repositories using the
 *    maven-publish Gradle plugin. Artifacts are identified by GAV coordinates
 *    (group:artifact:version) and follow semantic versioning. Transitive dependencies
 *    are declared in the POM file."
 */

// ---- FULL PUBLISHING SETUP ----

/*
// library/build.gradle.kts:
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

android {
    namespace = "com.mycompany.mylib"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
    }

    // Must publish a specific variant
    publishing {
        singleVariant("release") {
            withSourcesJar()    // include sources for IDE navigation
            withJavadocJar()    // include documentation
        }
    }
}

afterEvaluate {
    publishing {
        // Define what to publish
        publications {
            create<MavenPublication>("release") {
                from(components["release"])

                groupId = "com.mycompany"
                artifactId = "mylib"
                version = "1.2.3"

                // Customize POM
                pom {
                    name.set("My Library")
                    description.set("A great Android library")
                    url.set("https://github.com/mycompany/mylib")

                    licenses {
                        license {
                            name.set("MIT License")
                            url.set("https://opensource.org/licenses/MIT")
                        }
                    }
                    developers {
                        developer {
                            id.set("dev1")
                            name.set("Developer Name")
                            email.set("dev@company.com")
                        }
                    }
                }
            }
        }

        // Define where to publish
        repositories {
            // Local Maven (for testing)
            mavenLocal()

            // GitHub Packages
            maven {
                name = "GitHubPackages"
                url = uri("https://maven.pkg.github.com/mycompany/mylib")
                credentials {
                    username = project.findProperty("gpr.user") as? String ?: System.getenv("GITHUB_USER")
                    password = project.findProperty("gpr.token") as? String ?: System.getenv("GITHUB_TOKEN")
                }
            }

            // Artifactory / Nexus
            maven {
                name = "Artifactory"
                url = uri("https://artifactory.company.com/libs-release-local")
                credentials {
                    username = project.findProperty("maven.user") as? String
                    password = project.findProperty("maven.password") as? String
                }
            }
        }
    }
}

// Commands:
// ./gradlew publishToMavenLocal               ← publish to local
// ./gradlew publishReleasePublicationToGitHubPackagesRepository  ← publish to GitHub
// ./gradlew publishReleasePublicationToArtifactoryRepository     ← publish to Artifactory
*/


// ---- CONSUMING THE PUBLISHED ARTIFACT ----

/*
// Consumer's build.gradle.kts:

repositories {
    mavenCentral()
    mavenLocal()  // if using local maven

    // GitHub Packages (private):
    maven {
        url = uri("https://maven.pkg.github.com/mycompany/mylib")
        credentials {
            username = "user"
            password = "token"
        }
    }
}

dependencies {
    implementation("com.mycompany:mylib:1.2.3")
}
*/


// ---- CI/CD AUTOMATED PUBLISHING ----

/*
# .github/workflows/publish.yml
name: Publish Library

on:
  release:
    types: [published]

jobs:
  publish:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Publish to GitHub Packages
        run: ./gradlew publishReleasePublicationToGitHubPackagesRepository
        env:
          GITHUB_USER: ${{ github.actor }}
          GITHUB_TOKEN: ${{ secrets.GITHUB_TOKEN }}
*/


// ---- SNAPSHOT VERSIONS ----

/*
// During development, publish SNAPSHOT versions:
// version = "1.3.0-SNAPSHOT"

// Snapshots can be overwritten (unlike release versions).
// Consumers add snapshot repo:
// repositories {
//     maven { url = uri("https://artifactory.company.com/libs-snapshot-local") }
// }
// dependencies {
//     implementation("com.mycompany:mylib:1.3.0-SNAPSHOT")
// }
// Gradle re-downloads SNAPSHOTs periodically (configurable).
*/
