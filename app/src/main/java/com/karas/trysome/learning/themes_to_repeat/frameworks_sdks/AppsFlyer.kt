package com.karas.trysome.learning.themes_to_repeat.frameworks_sdks

/**
 * ============================================================
 *  APPSFLYER — Attribution & Analytics SDK
 * ============================================================
 *
 * What is AppsFlyer?
 *   A mobile attribution and marketing analytics platform.
 *   It tracks which ads/campaigns brought users to install your app
 *   and measures their post-install behavior.
 *
 * Key concepts:
 *
 *   1. Attribution — "where did this user come from?"
 *      - User sees an ad → clicks → installs app
 *      - AppsFlyer matches the install to the ad click
 *      - Tells you: this user came from Facebook campaign X, costing $2.50
 *      - Types: click-through (user clicked ad), view-through (user saw ad)
 *
 *   2. Deep Linking — directing users to specific content
 *      - Standard deep link: app is installed, opens specific screen
 *      - Deferred deep link: app is NOT installed, user goes to store,
 *        installs, then opens to the specific screen on first launch
 *      - OneLink: AppsFlyer's universal link that handles both iOS and Android
 *
 *   3. In-App Events — tracking user actions
 *      - af_purchase, af_level_achieved, af_add_to_cart, etc.
 *      - Used to measure ROI: "users from campaign X spent $50K"
 *      - Standard events (predefined names) + custom events
 *
 *   4. Conversion Data — install attribution details
 *      - Available on first launch via onConversionDataSuccess callback
 *      - Contains: media_source, campaign, ad set, click time, etc.
 *      - Used for deferred deep linking and personalization
 *
 * Integration flow:
 *   1. Add SDK dependency
 *   2. Initialize in Application.onCreate() with dev key + listener
 *   3. Start SDK — AppsFlyerLib.getInstance().start()
 *   4. (Optional) Set customer user ID for cross-platform matching
 *   5. Track in-app events as user interacts
 *   6. Handle deep link callbacks
 *
 * Privacy & consent:
 *   - GDPR: can disable data sharing with enableTCFDataCollection()
 *   - Kids apps: can disable data collection entirely
 *   - ATT (iOS): not Android, but affects cross-platform strategy
 *
 * Interview one-liner:
 *   "AppsFlyer tracks which ads/campaigns drive app installs (attribution) and
 *    measures post-install user behavior via in-app events. It provides deep linking
 *    (including deferred) through OneLink and conversion data on first launch."
 */

// ---- INITIALIZATION ----

/*
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val appsFlyer = AppsFlyerLib.getInstance()

        // Set conversion data listener (attribution data on first launch)
        appsFlyer.init("DEV_KEY", object : AppsFlyerConversionListener {
            override fun onConversionDataSuccess(data: MutableMap<String, Any>) {
                // Attribution data:
                val mediaSource = data["media_source"]   // "Facebook"
                val campaign = data["campaign"]           // "summer_promo"
                val isFirstLaunch = data["is_first_launch"] as? Boolean

                if (isFirstLaunch == true) {
                    // Handle deferred deep link
                    val deepLinkValue = data["deep_link_value"]
                    navigateToContent(deepLinkValue)
                }
            }

            override fun onConversionDataFail(error: String) {
                Log.e("AppsFlyer", "Conversion data error: $error")
            }

            override fun onAppOpenAttribution(data: MutableMap<String, String>) {
                // Called when app is opened via deep link (already installed)
                val deepLinkValue = data["deep_link_value"]
            }

            override fun onAttributionFailure(error: String) {
                Log.e("AppsFlyer", "Attribution error: $error")
            }
        }, this)

        // Optional: set customer user ID
        appsFlyer.setCustomerUserId("user_12345")

        // Start SDK
        appsFlyer.start(this)
    }
}
*/


// ---- TRACKING IN-APP EVENTS ----

/*
// Purchase event:
fun trackPurchase(revenue: Double, currency: String, itemId: String) {
    val eventValues = mapOf(
        AFInAppEventParameterName.REVENUE to revenue,
        AFInAppEventParameterName.CURRENCY to currency,
        AFInAppEventParameterName.CONTENT_ID to itemId
    )
    AppsFlyerLib.getInstance().logEvent(context, AFInAppEventType.PURCHASE, eventValues)
}

// Level achieved:
fun trackLevelComplete(level: Int) {
    val eventValues = mapOf(
        AFInAppEventParameterName.LEVEL to level
    )
    AppsFlyerLib.getInstance().logEvent(context, AFInAppEventType.LEVEL_ACHIEVED, eventValues)
}

// Custom event:
fun trackCustomEvent() {
    AppsFlyerLib.getInstance().logEvent(context, "subscription_started", mapOf(
        "plan" to "premium",
        "trial" to true
    ))
}
*/


// ---- DEEP LINKING (OneLink) ----

/*
// Unified Deep Linking (UDL) — modern approach:
AppsFlyerLib.getInstance().subscribeForDeepLink { deepLinkResult ->
    when (deepLinkResult.status) {
        DeepLinkResult.Status.FOUND -> {
            val deepLinkObj = deepLinkResult.deepLink
            val deepLinkValue = deepLinkObj.deepLinkValue  // e.g., "product_123"
            navigateToProduct(deepLinkValue)
        }
        DeepLinkResult.Status.NOT_FOUND -> { /* no deep link */ }
        DeepLinkResult.Status.ERROR -> {
            Log.e("AppsFlyer", "Deep link error: ${deepLinkResult.error}")
        }
    }
}
*/


// ---- UNINSTALL TRACKING ----

/*
// Register FCM token for uninstall measurement:
FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
    AppsFlyerLib.getInstance().updateServerUninstallToken(context, token)
}
// AppsFlyer sends a silent push — if delivery fails, the app was uninstalled
*/
