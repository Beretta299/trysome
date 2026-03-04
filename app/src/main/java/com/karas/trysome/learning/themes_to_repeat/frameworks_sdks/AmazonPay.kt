package com.karas.trysome.learning.themes_to_repeat.frameworks_sdks

/**
 * ============================================================
 *  AMAZON PAY — Payment Integration
 * ============================================================
 *
 * What is Amazon Pay?
 *   A payment service that lets users pay with their Amazon account.
 *   Users don't need to re-enter payment/shipping info — it's pulled
 *   from their existing Amazon account.
 *
 * Key benefits:
 *   - High trust factor — users trust Amazon with payments
 *   - Pre-filled shipping addresses from Amazon account
 *   - Stored payment methods — no card entry needed
 *   - A-to-z Guarantee — buyer protection
 *   - Reduces checkout friction → higher conversion rates
 *
 * Integration approaches:
 *
 *   1. WebView-based (most common for Android)
 *      - Load Amazon Pay checkout in a WebView
 *      - Amazon handles the entire payment UI
 *      - Your backend creates the checkout session
 *      - App opens WebView → user authorizes → redirect back
 *
 *   2. Native SDK / API-based
 *      - Direct API calls from your backend
 *      - More control over UI but more implementation work
 *      - Frontend handles button rendering
 *
 * Checkout flow:
 *   1. User taps "Pay with Amazon" button
 *   2. Backend creates checkout session via Amazon Pay API
 *      → returns checkoutSessionId + redirectUrl
 *   3. App opens redirectUrl (WebView or Custom Tab)
 *   4. User logs into Amazon (if needed), selects address + payment
 *   5. Amazon redirects to your returnUrl with checkoutSessionId
 *   6. Backend completes the checkout session (capture payment)
 *   7. App shows order confirmation
 *
 * API flow (backend):
 *   Create Checkout Session → (user authorizes) → Update Checkout Session
 *   → Complete Checkout Session → (payment captured)
 *
 * Sandbox vs Production:
 *   - Sandbox environment for testing (no real charges)
 *   - Test with sandbox buyer accounts (provided by Amazon)
 *   - Switch to production by changing API endpoint + credentials
 *
 * Error handling:
 *   - Declined payments → show user-friendly message, offer retry
 *   - Session expired → create new checkout session
 *   - Soft decline → Amazon may request additional authentication
 *   - Hard decline → payment method can't be used
 *
 * Interview one-liner:
 *   "Amazon Pay lets users pay using their Amazon account — no card entry needed.
 *    Integration typically uses a WebView: backend creates a checkout session,
 *    app opens Amazon's hosted page, user authorizes, and backend captures the payment."
 */

// ---- WEBVIEW INTEGRATION ----

/*
class AmazonPayActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_amazon_pay)
        webView = findViewById(R.id.webview)

        // Configure WebView
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()

                // Check if Amazon redirected back to our return URL
                if (url.startsWith("https://yourapp.com/amazon-pay/return")) {
                    // Extract checkoutSessionId from URL
                    val sessionId = Uri.parse(url).getQueryParameter("amazonCheckoutSessionId")
                    handlePaymentReturn(sessionId)
                    return true
                }
                return false
            }
        }

        // Start checkout — get URL from your backend
        startCheckout()
    }

    private fun startCheckout() {
        // Call your backend to create checkout session
        // Backend calls Amazon Pay API: POST /checkoutSessions
        // Returns: { checkoutSessionId, webCheckoutDetails.amazonPayRedirectUrl }

        val amazonPayUrl = "https://pay.amazon.com/checkout/..."  // from backend
        webView.loadUrl(amazonPayUrl)
    }

    private fun handlePaymentReturn(sessionId: String?) {
        if (sessionId != null) {
            // Call your backend to complete the checkout session
            // Backend calls Amazon Pay API: POST /checkoutSessions/{id}/complete
            completePayment(sessionId)
        }
    }

    private fun completePayment(sessionId: String) {
        // Backend completes payment → returns result
        // Show success or error to user
    }
}
*/


// ---- BACKEND API CALLS (for reference) ----

/*
// 1. Create Checkout Session:
// POST https://pay-api.amazon.com/v2/checkoutSessions
// Body: {
//   "webCheckoutDetails": {
//     "checkoutReviewReturnUrl": "https://yourapp.com/review",
//     "checkoutResultReturnUrl": "https://yourapp.com/return"
//   },
//   "storeId": "YOUR_STORE_ID",
//   "chargePermissionType": "OneTime",
//   "paymentDetails": {
//     "paymentIntent": "AuthorizeWithCapture",
//     "chargeAmount": { "amount": "19.99", "currencyCode": "USD" }
//   }
// }

// 2. Complete Checkout Session:
// POST https://pay-api.amazon.com/v2/checkoutSessions/{id}/complete
// Body: {
//   "chargeAmount": { "amount": "19.99", "currencyCode": "USD" }
// }

// 3. Get Checkout Session (check status):
// GET https://pay-api.amazon.com/v2/checkoutSessions/{id}
*/


// ---- CUSTOM TABS ALTERNATIVE (better UX than WebView) ----

/*
fun openAmazonPayWithCustomTab(context: Context, amazonPayUrl: String) {
    val customTabsIntent = CustomTabsIntent.Builder()
        .setShowTitle(true)
        .build()
    customTabsIntent.launchUrl(context, Uri.parse(amazonPayUrl))
}
// Handle return via deep link (intent filter in manifest)
*/
