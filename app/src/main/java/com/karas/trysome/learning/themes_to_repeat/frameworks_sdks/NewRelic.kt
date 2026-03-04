package com.karas.trysome.learning.themes_to_repeat.frameworks_sdks

/**
 * ============================================================
 *  NEW RELIC — Performance Monitoring & APM
 * ============================================================
 *
 * What is New Relic?
 *   An Application Performance Monitoring (APM) tool that tracks your app's
 *   health in production: crashes, network performance, UI responsiveness,
 *   and custom events.
 *
 * Key features:
 *
 *   1. Crash Reporting
 *      - Automatic crash capture with full stack traces
 *      - Breadcrumbs — trail of events leading to the crash
 *      - Crash groups — similar crashes grouped together
 *      - Symbolication — maps obfuscated stack traces to readable code
 *        (upload ProGuard mapping.txt to New Relic)
 *
 *   2. Network Request Monitoring
 *      - Automatic instrumentation of HTTP calls (OkHttp, HttpURLConnection)
 *      - Tracks: response time, throughput, error rate, status codes
 *      - Identifies slow endpoints and failed requests
 *      - Distributed tracing — traces requests across backend services
 *
 *   3. Interaction Tracing
 *      - Tracks time spent in Activities/Fragments
 *      - UI responsiveness — frozen frames, ANRs
 *      - Custom interaction traces for specific workflows
 *
 *   4. Custom Events & Attributes
 *      - Track business-specific events (purchase, signup, search)
 *      - Add attributes to events for segmentation
 *      - Query with NRQL (New Relic Query Language) in dashboards
 *
 *   5. Alerting
 *      - Set thresholds: crash rate > 1%, response time > 3s
 *      - Notifications via email, Slack, PagerDuty
 *
 * Integration:
 *   1. Add SDK dependency + Gradle plugin (for auto-instrumentation)
 *   2. Initialize with application token in Application.onCreate()
 *   3. Upload ProGuard mapping for crash symbolication
 *   4. SDK auto-instruments: HTTP calls, Activity lifecycle, crashes
 *   5. Add custom events/attributes as needed
 *
 * Interview one-liner:
 *   "New Relic provides APM for mobile apps — automatic crash reporting with
 *    stack traces, HTTP request monitoring (latency, errors), UI interaction
 *    tracing, and custom event tracking. It auto-instruments most things via
 *    a Gradle plugin."
 */

// ---- INITIALIZATION ----

/*
// build.gradle (app):
// plugins {
//     id("newrelic") // auto-instrumentation plugin
// }
// dependencies {
//     implementation("com.newrelic.agent.android:android-agent:7.+")
// }

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        NewRelic.withApplicationToken("APP_TOKEN")
            .withCrashReportingEnabled(true)
            .withHttpResponseBodyCaptureEnabled(true)
            .withLoggingEnabled(true)
            .start(this)
    }
}
*/


// ---- BREADCRUMBS (trail of events before a crash) ----

/*
// Leave breadcrumbs to understand what happened before a crash:
fun onUserAction(action: String) {
    NewRelic.recordBreadcrumb("user_action", mapOf(
        "action" to action,
        "screen" to "checkout",
        "timestamp" to System.currentTimeMillis()
    ))
}

// When a crash happens, New Relic shows the breadcrumb trail:
// 1. user_action: viewed_cart
// 2. user_action: entered_payment
// 3. user_action: submitted_order
// 4. CRASH: NullPointerException in PaymentProcessor.kt:42
*/


// ---- CUSTOM EVENTS ----

/*
// Track business events:
fun trackPurchase(amount: Double, currency: String) {
    NewRelic.recordCustomEvent("Purchase", mapOf(
        "amount" to amount,
        "currency" to currency,
        "source" to "in_app"
    ))
}

// Set user attributes (persist across events):
fun setUserInfo(userId: String, plan: String) {
    NewRelic.setAttribute("userId", userId)
    NewRelic.setAttribute("plan", plan)
    NewRelic.setAttribute("appVersion", BuildConfig.VERSION_NAME)
}
*/


// ---- CUSTOM INTERACTION TRACE ----

/*
// Measure duration of a specific workflow:
fun processCheckout() {
    val interactionId = NewRelic.startInteraction("checkout_flow")

    // ... do checkout work ...
    loadCart()
    validatePayment()
    submitOrder()

    NewRelic.endInteraction(interactionId)
    // New Relic shows: checkout_flow took 2.3 seconds
}
*/


// ---- HANDLED EXCEPTIONS (non-crash errors) ----

/*
// Report errors that you catch but want to track:
try {
    riskyOperation()
} catch (e: Exception) {
    NewRelic.recordHandledException(e, mapOf(
        "context" to "payment_processing",
        "orderId" to "12345"
    ))
    // Shows in "Handled Exceptions" tab — not as a crash, but tracked
}
*/


// ---- NETWORK MONITORING (automatic + manual) ----

/*
// Automatic: OkHttp calls are auto-instrumented by the Gradle plugin.
// Manual (for custom networking):
NewRelic.noticeHttpTransaction(
    "https://api.example.com/users",  // URL
    "GET",                             // method
    200,                               // status code
    startTimeMs,                       // request start
    endTimeMs,                         // request end
    bytesSent,
    bytesReceived,
    responseBody
)
*/
