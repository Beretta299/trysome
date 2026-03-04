package com.karas.trysome.learning.themes_to_repeat.ci_cd

/**
 * ============================================================
 *  GITHUB ACTIONS — CI/CD Workflows
 * ============================================================
 *
 * What is GitHub Actions?
 *   A CI/CD platform built into GitHub. Define workflows in YAML files
 *   that automatically build, test, and deploy your code on events
 *   like push, PR, or schedule.
 *
 * ========================================
 *  KEY CONCEPTS
 * ========================================
 *
 *   Workflow — a YAML file in .github/workflows/
 *   Job — a set of steps that run on the same runner
 *   Step — individual task (run command or use an action)
 *   Action — reusable unit (marketplace or custom)
 *   Runner — machine that executes jobs (GitHub-hosted or self-hosted)
 *
 *   Workflow → contains Jobs → contain Steps → use Actions
 *
 * ========================================
 *  TRIGGERS (on:)
 * ========================================
 *
 *   push — code pushed to branch
 *   pull_request — PR opened/updated/merged
 *   schedule — cron schedule (e.g., nightly builds)
 *   workflow_dispatch — manual trigger (button in GitHub UI)
 *   release — when a release is published
 *
 * ========================================
 *  YAML STRUCTURE
 * ========================================
 *
 *   name: Android CI                    # workflow name
 *
 *   on:                                  # triggers
 *     push:
 *       branches: [main, develop]
 *     pull_request:
 *       branches: [main]
 *
 *   jobs:                                # jobs to run
 *     build:                             # job name
 *       runs-on: ubuntu-latest           # runner OS
 *       steps:                           # sequential steps
 *         - uses: actions/checkout@v4    # checkout code
 *         - uses: actions/setup-java@v4  # set up JDK
 *           with:
 *             java-version: '17'
 *             distribution: 'temurin'
 *         - name: Build
 *           run: ./gradlew assembleDebug
 *
 * ========================================
 *  SECRETS
 * ========================================
 *
 *   Store sensitive data (API keys, signing keys) in:
 *   Settings → Secrets and variables → Actions
 *
 *   Access in workflow: ${{ secrets.MY_SECRET }}
 *
 *   Types:
 *     Repository secrets — available to all workflows in the repo
 *     Environment secrets — scoped to a deployment environment
 *     Organization secrets — shared across repos in an org
 *
 *   NEVER hardcode secrets in YAML files!
 *
 * ========================================
 *  MATRIX BUILDS
 * ========================================
 *
 *   Run the same job with different configurations:
 *
 *   jobs:
 *     test:
 *       strategy:
 *         matrix:
 *           api-level: [26, 30, 34]
 *           java-version: [17, 21]
 *       # Runs 6 times: 3 API levels x 2 Java versions
 *       runs-on: ubuntu-latest
 *       steps:
 *         - uses: actions/setup-java@v4
 *           with:
 *             java-version: ${{ matrix.java-version }}
 *
 * ========================================
 *  CACHING
 * ========================================
 *
 *   Speed up builds by caching dependencies:
 *
 *   - uses: actions/cache@v4
 *     with:
 *       path: |
 *         ~/.gradle/caches
 *         ~/.gradle/wrapper
 *       key: gradle-${{ runner.os }}-${{ hashFiles('**\/*.gradle*') }}
 *       restore-keys: gradle-${{ runner.os }}-
 *
 * ========================================
 *  ARTIFACTS
 * ========================================
 *
 *   Upload/download build outputs between jobs:
 *
 *   # Upload APK after build:
 *   - uses: actions/upload-artifact@v4
 *     with:
 *       name: debug-apk
 *       path: app/build/outputs/apk/debug/app-debug.apk
 *
 *   # Download in another job:
 *   - uses: actions/download-artifact@v4
 *     with:
 *       name: debug-apk
 *
 * Interview one-liner:
 *   "GitHub Actions is CI/CD built into GitHub using YAML workflows. Workflows
 *    trigger on events (push, PR), run jobs on runners, and execute steps.
 *    Secrets are stored encrypted, matrix builds test across configurations,
 *    and caching speeds up dependency resolution."
 */

// ---- COMPLETE ANDROID CI WORKFLOW EXAMPLE ----

/*
# .github/workflows/android-ci.yml

name: Android CI

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

env:
  GRADLE_OPTS: -Dorg.gradle.jvmargs="-Xmx4g"

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout code
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Cache Gradle
        uses: actions/cache@v4
        with:
          path: |
            ~/.gradle/caches
            ~/.gradle/wrapper
          key: gradle-${{ runner.os }}-${{ hashFiles('**\/*.gradle*', '**/gradle-wrapper.properties') }}
          restore-keys: gradle-${{ runner.os }}-

      - name: Grant execute permission
        run: chmod +x gradlew

      - name: Run unit tests
        run: ./gradlew testDebugUnitTest

      - name: Build debug APK
        run: ./gradlew assembleDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk

  lint:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Run lint
        run: ./gradlew lintDebug
      - name: Upload lint report
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: lint-report
          path: app/build/reports/lint-results-debug.html
*/


// ---- RELEASE WORKFLOW (with signing) ----

/*
# .github/workflows/release.yml

name: Release Build

on:
  workflow_dispatch:    # manual trigger
    inputs:
      version:
        description: 'Release version (e.g., 1.2.3)'
        required: true

jobs:
  release:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Decode keystore
        run: echo "${{ secrets.KEYSTORE_BASE64 }}" | base64 --decode > keystore.jks

      - name: Build release APK
        run: ./gradlew assembleRelease
        env:
          KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
          KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
          KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}

      - name: Create GitHub Release
        uses: softprops/action-gh-release@v1
        with:
          tag_name: v${{ github.event.inputs.version }}
          files: app/build/outputs/apk/release/app-release.apk
*/
