package com.karas.trysome.learning.themes_to_repeat.frameworks_sdks

/**
 * ============================================================
 *  ADYEN — Payment Processing SDK
 * ============================================================
 *
 * What is Adyen?
 *   A global payment platform that provides a single integration for
 *   accepting payments via cards, wallets, and local payment methods.
 *
 * Two integration approaches:
 *
 *   1. Drop-in — pre-built UI component
 *      - Adyen provides a ready-made payment form
 *      - Minimal customization, fast to integrate
 *      - Handles payment method selection, input validation, 3DS
 *      - Good for: getting started quickly
 *
 *   2. Components (Advanced) — individual payment method components
 *      - You build your own UI, use Adyen components for logic
 *      - Full control over look and feel
 *      - Each payment method is a separate component (CardComponent, GooglePayComponent)
 *      - Good for: custom checkout experiences
 *
 * Payment flow (session-based, recommended):
 *   1. Backend creates a payment session via Adyen API → returns sessionId + sessionData
 *   2. App initializes Drop-in/Component with session data
 *   3. User interacts with payment UI
 *   4. SDK handles communication with Adyen servers
 *   5. SDK returns result: Finished(resultCode) or Error
 *   6. resultCodes: "Authorised", "Refused", "Pending", "Cancelled"
 *
 * Payment flow (advanced, more control):
 *   1. App calls backend → backend calls /paymentMethods → returns available methods
 *   2. App shows payment methods, user selects one
 *   3. App collects payment data → sends to backend → backend calls /payments
 *   4. If 3DS required → backend returns action → app handles action (redirect/fingerprint)
 *   5. App sends action result to backend → backend calls /payments/details
 *   6. Final result returned
 *
 * 3D Secure (3DS):
 *   Additional authentication step required by card issuers.
 *   Adyen SDK handles this automatically — shows a WebView or native challenge.
 *   Types: redirect (opens browser), fingerprint (silent), challenge (user input)
 *
 * PCI Compliance:
 *   - Drop-in and Components handle card data in Adyen's PCI-certified SDK
 *   - Card numbers never touch your server → you're SAQ-A compliant
 *   - Adyen encrypts card data client-side before sending
 *
 * Tokenization & recurring payments:
 *   - First payment with shopperReference + storePaymentMethod: true
 *   - Adyen returns a recurringDetailReference (token)
 *   - Subsequent payments use the token — no card details needed
 *
 * Supported payment methods:
 *   Cards (Visa, MC, Amex), Google Pay, Apple Pay, PayPal,
 *   iDEAL, SEPA, Klarna, Boleto, local methods per country
 *
 * Interview one-liner:
 *   "Adyen provides Drop-in (pre-built UI) and Components (custom UI) for payment
 *    integration. The session-based flow handles the full payment lifecycle including
 *    3DS authentication. Card data stays in Adyen's PCI-certified SDK — never
 *    touches your server."
 */

// ---- DROP-IN INTEGRATION (session-based) ----

/*
// 1. Get session from your backend
val sessionModel = SessionModel(sessionId, sessionData)

// 2. Configure
val dropInConfiguration = DropInConfiguration.Builder(context, YourService::class.java, "CLIENT_KEY")
    .setEnvironment(Environment.TEST)  // or LIVE
    .build()

// 3. Launch
DropIn.startPayment(context, sessionModel, dropInConfiguration)

// 4. Handle result in YourService (extends SessionDropInService)
class YourService : SessionDropInService() {
    override fun onPaymentCompleted(result: SessionPaymentResult) {
        when (result.resultCode) {
            "Authorised" -> sendResult(DropInServiceResult.Finished("Success"))
            "Refused" -> sendResult(DropInServiceResult.Finished("Payment refused"))
            else -> sendResult(DropInServiceResult.Finished(result.resultCode ?: "Unknown"))
        }
    }

    override fun onError(reason: String) {
        sendResult(DropInServiceResult.Error(reason))
    }
}
*/


// ---- CARD COMPONENT (advanced, custom UI) ----

/*
// 1. Create component
val cardConfiguration = CardConfiguration.Builder(context, "CLIENT_KEY")
    .setEnvironment(Environment.TEST)
    .build()

val cardComponent = CardComponent.PROVIDER.get(activity, paymentMethod, cardConfiguration)

// 2. Attach to your custom view
cardComponent.attach(cardView, lifecycleOwner)

// 3. Observe state
cardComponent.observe(lifecycleOwner) { state ->
    if (state.isValid) {
        // state.data.paymentMethod contains encrypted card data
        // send to your backend → backend calls /payments
    }
}
*/


// ---- GOOGLE PAY COMPONENT ----

/*
val googlePayConfig = GooglePayConfiguration.Builder(context, "CLIENT_KEY")
    .setEnvironment(Environment.TEST)
    .setAmount(Amount("EUR", 1000))  // 10.00 EUR (in minor units)
    .build()

val googlePayComponent = GooglePayComponent.PROVIDER.get(activity, paymentMethod, googlePayConfig)
*/
