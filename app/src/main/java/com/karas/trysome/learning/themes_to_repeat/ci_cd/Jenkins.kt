package com.karas.trysome.learning.themes_to_repeat.ci_cd

/**
 * ============================================================
 *  JENKINS — CI/CD Pipelines
 * ============================================================
 *
 * What is Jenkins?
 *   An open-source automation server for building, testing, and deploying
 *   software. Self-hosted (you run it on your own servers).
 *
 * Key differences from GitHub Actions:
 *   +--------------------+------------------+------------------+
 *   |                    | Jenkins          | GitHub Actions   |
 *   +--------------------+------------------+------------------+
 *   | Hosting            | Self-hosted      | Cloud (GitHub)   |
 *   | Config file        | Jenkinsfile      | YAML             |
 *   | Language           | Groovy           | YAML             |
 *   | Plugins            | 1800+ plugins    | Actions marketplace|
 *   | Cost               | Free (+ infra)   | Free tier + paid |
 *   | Setup complexity   | High             | Low              |
 *   | Customization      | Unlimited        | Limited          |
 *   +--------------------+------------------+------------------+
 *
 * ========================================
 *  ARCHITECTURE
 * ========================================
 *
 *   Controller (master):
 *     - Manages configuration, schedules builds
 *     - Web UI for management and monitoring
 *     - Should NOT run builds itself (for performance/security)
 *
 *   Agents (nodes):
 *     - Machines that actually run builds
 *     - Can be physical machines, VMs, Docker containers
 *     - Labeled (e.g., "android", "linux", "macos")
 *     - Builds are assigned to agents matching their label
 *
 * ========================================
 *  JENKINSFILE — Pipeline as Code
 * ========================================
 *
 *   Two syntax flavors:
 *
 *   1. Declarative (recommended — structured, easier to read):
 *      pipeline { agent, stages, steps }
 *
 *   2. Scripted (flexible — full Groovy power):
 *      node { stage { ... } }
 *
 * ========================================
 *  BUILD TRIGGERS
 * ========================================
 *
 *   SCM Polling — Jenkins checks Git for changes on a schedule
 *   Webhook — GitHub/GitLab sends POST request on push/PR
 *   Cron — time-based schedule
 *   Upstream — triggered when another job completes
 *   Manual — user clicks "Build Now"
 *
 * ========================================
 *  CREDENTIALS MANAGEMENT
 * ========================================
 *
 *   Jenkins has a built-in credential store:
 *   - Username/Password
 *   - Secret text (API keys)
 *   - Secret file (keystores, certificates)
 *   - SSH keys
 *
 *   Access in pipeline: credentials('credential-id')
 *   Scoped to: Global, Folder, or specific pipeline
 *
 * ========================================
 *  SHARED LIBRARIES
 * ========================================
 *
 *   Reusable Groovy code shared across pipelines:
 *   - Stored in a Git repository
 *   - Loaded via @Library annotation
 *   - Contains: vars/ (global functions), src/ (classes)
 *
 *   Example: common build steps, notification logic, deployment scripts
 *
 * Interview one-liner:
 *   "Jenkins is a self-hosted CI/CD server configured via Jenkinsfile (Groovy).
 *    It uses a controller-agent architecture where agents run builds.
 *    Compared to GitHub Actions, Jenkins offers more customization but requires
 *    managing your own infrastructure."
 */

// ---- DECLARATIVE JENKINSFILE (recommended) ----

/*
// File: Jenkinsfile (in project root)

pipeline {
    agent {
        label 'android'  // run on agent labeled "android"
    }

    environment {
        ANDROID_HOME = '/opt/android-sdk'
        GRADLE_OPTS = '-Dorg.gradle.jvmargs="-Xmx4g"'
    }

    options {
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    triggers {
        // Poll SCM every 5 minutes
        pollSCM('H/5 * * * *')
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build') {
            steps {
                sh './gradlew assembleDebug'
            }
        }

        stage('Unit Tests') {
            steps {
                sh './gradlew testDebugUnitTest'
            }
            post {
                always {
                    junit '**/build/test-results/**/*.xml'
                }
            }
        }

        stage('Lint') {
            steps {
                sh './gradlew lintDebug'
            }
            post {
                always {
                    archiveArtifacts 'app/build/reports/lint-results-debug.html'
                }
            }
        }

        stage('Archive APK') {
            steps {
                archiveArtifacts artifacts: 'app/build/outputs/apk/**/*.apk',
                                fingerprint: true
            }
        }
    }

    post {
        success {
            slackSend(color: 'good', message: "Build #${env.BUILD_NUMBER} succeeded")
        }
        failure {
            slackSend(color: 'danger', message: "Build #${env.BUILD_NUMBER} failed")
        }
        always {
            cleanWs()  // clean workspace
        }
    }
}
*/


// ---- SCRIPTED JENKINSFILE (more flexible) ----

/*
node('android') {
    try {
        stage('Checkout') {
            checkout scm
        }

        stage('Build') {
            sh './gradlew assembleDebug'
        }

        stage('Test') {
            sh './gradlew testDebugUnitTest'
        }

        currentBuild.result = 'SUCCESS'
    } catch (e) {
        currentBuild.result = 'FAILURE'
        throw e
    } finally {
        junit '**/build/test-results/**/*.xml'
        cleanWs()
    }
}
*/


// ---- USING CREDENTIALS ----

/*
pipeline {
    agent any
    stages {
        stage('Deploy') {
            steps {
                // Username/password credential
                withCredentials([usernamePassword(
                    credentialsId: 'maven-credentials',
                    usernameVariable: 'MAVEN_USER',
                    passwordVariable: 'MAVEN_PASS'
                )]) {
                    sh './gradlew publish -PmavenUser=$MAVEN_USER -PmavenPass=$MAVEN_PASS'
                }

                // Secret file (e.g., keystore)
                withCredentials([file(
                    credentialsId: 'android-keystore',
                    variable: 'KEYSTORE_PATH'
                )]) {
                    sh './gradlew assembleRelease -Pkeystore=$KEYSTORE_PATH'
                }
            }
        }
    }
}
*/


// ---- SHARED LIBRARY ----

/*
// Repository: jenkins-shared-lib
// File: vars/androidBuild.groovy

def call(Map config = [:]) {
    pipeline {
        agent { label 'android' }
        stages {
            stage('Build') {
                steps {
                    sh "./gradlew assemble${config.buildType ?: 'Debug'}"
                }
            }
            stage('Test') {
                steps {
                    sh './gradlew testDebugUnitTest'
                }
            }
        }
    }
}

// Usage in project Jenkinsfile:
// @Library('jenkins-shared-lib') _
// androidBuild(buildType: 'Release')
*/
