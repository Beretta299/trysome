package com.karas.trysome.learning.themes_to_repeat.frameworks_sdks

/**
 * ============================================================
 *  FACEBOOK SDK — Login, Analytics, Sharing
 * ============================================================
 *
 * What is Facebook SDK?
 *   A suite of tools for integrating Facebook features into your app:
 *   social login, analytics (App Events), sharing, and Graph API access.
 *
 * Key components:
 *
 *   1. Facebook Login
 *      - OAuth 2.0 flow — user authorizes your app via Facebook
 *      - Returns an AccessToken with granted permissions
 *      - Permissions: public_profile (default), email, user_friends, etc.
 *      - Flow: LoginButton or LoginManager.getInstance().logIn()
 *      - Token management: AccessToken.getCurrentAccessToken()
 *
 *   2. App Events (Analytics)
 *      - Track user actions: installs, purchases, content views
 *      - Standard events (fb_mobile_purchase, fb_mobile_add_to_cart)
 *      - Custom events for your specific business
 *      - Used for: ad optimization, audience building, conversion tracking
 *      - Auto-logged: app install, app launch, in-app purchase
 *
 *   3. Sharing
 *      - ShareDialog — share content to Facebook feed
 *      - Content types: links, photos, videos, media
 *      - MessageDialog — share via Facebook Messenger
 *      - User must have Facebook app installed (or falls back to web)
 *
 *   4. Graph API
 *      - RESTful API to read/write Facebook data
 *      - Accessed via GraphRequest class
 *      - Needs appropriate permissions and access token
 *      - Example: fetch user profile, friends list, pages
 *
 *   5. App Links (Deep Linking)
 *      - Deep link from Facebook posts/ads into your app
 *      - AppLinkData.fetchDeferredAppLinkData() for deferred deep links
 *
 * Privacy & data:
 *   - GDPR: setAutoLogAppEventsEnabled(false) to disable auto-logging
 *   - ATT (iOS impacts): affects Android ad targeting indirectly
 *   - Data Processing Options: setDataProcessingOptions() for CCPA/LGPD
 *   - Limited Data Use mode
 *
 * Interview one-liner:
 *   "Facebook SDK provides OAuth-based login with permission scopes, App Events
 *    for analytics and ad optimization, ShareDialog for social sharing, and
 *    Graph API for accessing Facebook data. Auto-logs installs and launches."
 */

// ---- INITIALIZATION ----

/*
// Usually auto-initialized via manifest meta-data:
// <meta-data android:name="com.facebook.sdk.ApplicationId" android:value="@string/facebook_app_id"/>
// <meta-data android:name="com.facebook.sdk.ClientToken" android:value="@string/facebook_client_token"/>

// Manual init (if needed):
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FacebookSdk.sdkInitialize(this)
        AppEventsLogger.activateApp(this)
    }
}
*/


// ---- FACEBOOK LOGIN ----

/*
class LoginActivity : AppCompatActivity() {

    private val callbackManager = CallbackManager.Factory.create()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Option 1: LoginButton (pre-built UI)
        val loginButton = findViewById<LoginButton>(R.id.login_button)
        loginButton.setPermissions("email", "public_profile")
        loginButton.registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                val accessToken = result.accessToken
                val userId = accessToken.userId
                // Token is valid — fetch user profile via Graph API
                fetchUserProfile(accessToken)
            }

            override fun onCancel() { /* user cancelled */ }
            override fun onError(error: FacebookException) { /* handle error */ }
        })

        // Option 2: LoginManager (programmatic)
        // LoginManager.getInstance().logInWithReadPermissions(this, listOf("email"))
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        callbackManager.onActivityResult(requestCode, resultCode, data)
    }

    // Check if already logged in:
    fun isLoggedIn(): Boolean {
        val accessToken = AccessToken.getCurrentAccessToken()
        return accessToken != null && !accessToken.isExpired
    }
}
*/


// ---- GRAPH API (fetch user profile) ----

/*
fun fetchUserProfile(accessToken: AccessToken) {
    val request = GraphRequest.newMeRequest(accessToken) { jsonObject, response ->
        val name = jsonObject?.getString("name")
        val email = jsonObject?.getString("email")
        val id = jsonObject?.getString("id")
        // Profile picture URL:
        // "https://graph.facebook.com/$id/picture?type=large"
    }
    val parameters = Bundle()
    parameters.putString("fields", "id,name,email,picture")
    request.parameters = parameters
    request.executeAsync()
}
*/


// ---- APP EVENTS (analytics) ----

/*
val logger = AppEventsLogger.newLogger(context)

// Standard events:
fun trackPurchase(amount: Double, currency: Currency) {
    logger.logPurchase(BigDecimal(amount), currency)
}

fun trackAddToCart(itemId: String, price: Double) {
    val params = Bundle().apply {
        putString(AppEventsConstants.EVENT_PARAM_CONTENT_ID, itemId)
        putDouble(AppEventsConstants.EVENT_PARAM_VALUE_TO_SUM, price)
        putString(AppEventsConstants.EVENT_PARAM_CURRENCY, "USD")
    }
    logger.logEvent(AppEventsConstants.EVENT_NAME_ADDED_TO_CART, params)
}

// Custom event:
fun trackCustomEvent() {
    logger.logEvent("subscription_started", Bundle().apply {
        putString("plan", "premium")
    })
}
*/


// ---- SHARING ----

/*
fun shareLink(activity: Activity, url: String) {
    val content = ShareLinkContent.Builder()
        .setContentUrl(Uri.parse(url))
        .setQuote("Check this out!")
        .build()

    ShareDialog(activity).show(content)
}
*/
