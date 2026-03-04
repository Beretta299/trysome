package com.karas.trysome.learning.fintech

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import java.util.UUID

/**
 * =====================================================
 * FINTECH & PAYMENT SECURITY FOR ANDROID
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Fintech apps handle the most sensitive user data: money, payment credentials,
 * and financial identity. A single security flaw can mean real financial loss,
 * regulatory penalties, and destroyed user trust. Android developers working
 * in fintech must understand PCI compliance, secure payment flows, encryption,
 * anti-fraud, and regulatory requirements. This knowledge separates senior
 * engineers from juniors and is heavily tested in fintech interviews.
 *
 * WHAT YOU'LL LEARN:
 * - PCI DSS compliance: what it means for mobile developers
 * - Payment SDK integration: Stripe, Braintree, Adyen, Google Pay
 * - Strong Customer Authentication (SCA) and 3D Secure flows
 * - Biometric authentication tied to cryptographic operations
 * - Encryption libraries: Tink, Bouncy Castle, AndroidX Security
 * - Secure networking: certificate pinning, request signing
 * - Local data protection: encrypted storage, memory safety
 * - Anti-fraud measures: device fingerprinting, tamper detection
 * - Regulatory compliance: PSD2, GDPR, KYC/AML
 * - Open Banking APIs and standards
 *
 * FINTECH SECURITY LAYERS (defense in depth):
 * ┌─────────────────────────────────────────────────────────────┐
 * │                     USER DEVICE                             │
 * │  ┌───────────────────────────────────────────────────────┐  │
 * │  │  App Layer: obfuscation, tamper detection, root check │  │
 * │  │  ┌─────────────────────────────────────────────────┐  │  │
 * │  │  │  Auth Layer: biometrics + crypto, 3DS, SCA      │  │  │
 * │  │  │  ┌─────────────────────────────────────────┐    │  │  │
 * │  │  │  │  Data Layer: Tink, SQLCipher, EncPrefs   │    │  │  │
 * │  │  │  │  ┌─────────────────────────────────┐     │    │  │  │
 * │  │  │  │  │  Network: TLS 1.2+, cert pin,   │     │    │  │  │
 * │  │  │  │  │  HMAC signing                    │     │    │  │  │
 * │  │  │  │  └─────────────────────────────────┘     │    │  │  │
 * │  │  │  └─────────────────────────────────────────┘    │  │  │
 * │  │  └─────────────────────────────────────────────────┘  │  │
 * │  └───────────────────────────────────────────────────────┘  │
 * └─────────────────────────────────────────────────────────────┘
 *              │                    │
 *              ▼                    ▼
 *     ┌──────────────┐    ┌──────────────────┐
 *     │ Payment SDK   │    │ Your Backend      │
 *     │ (Stripe, etc) │    │ (API signing,     │
 *     │ handles PCI   │    │  fraud rules,     │
 *     │ card data     │    │  KYC/AML)         │
 *     └──────────────┘    └──────────────────┘
 */

// =====================================================
// 1. PCI DSS COMPLIANCE
// =====================================================

/**
 * PCI DSS = Payment Card Industry Data Security Standard
 *
 * PCI DSS is a set of security requirements created by major card brands
 * (Visa, Mastercard, Amex, Discover, JCB) to protect cardholder data.
 * ANY entity that stores, processes, or transmits card data must comply.
 *
 * THE GOLDEN RULE FOR MOBILE DEVELOPERS:
 * >> NEVER handle raw card data in your app. <<
 * >> Let the payment SDK tokenize it directly. <<
 *
 * TOKENIZATION FLOW:
 * ┌──────────┐    raw card    ┌──────────────┐    token    ┌──────────────┐
 * │  User    │ ─────────────→ │ Payment SDK  │ ─────────→ │ Your Backend │
 * │  types   │   (in SDK UI)  │ (Stripe,     │  (safe to  │ (stores only │
 * │  card #  │                │  Braintree)  │  transmit) │  the token)  │
 * └──────────┘                └──────────────┘            └──────────────┘
 *       │                           │
 *       │  Card data NEVER          │  Card data goes DIRECTLY
 *       │  touches your code        │  to payment processor servers
 *       │                           │  via TLS
 *
 * PCI DSS LEVELS:
 * ┌────────┬──────────────────────────────────────┬──────────────────────────┐
 * │ Level  │ Criteria                             │ Validation               │
 * ├────────┼──────────────────────────────────────┼──────────────────────────┤
 * │ 1      │ >6M transactions/year                │ Annual on-site audit     │
 * │ 2      │ 1M–6M transactions/year              │ Annual SAQ              │
 * │ 3      │ 20K–1M e-commerce transactions/year  │ Annual SAQ              │
 * │ 4      │ <20K e-commerce or <1M other/year    │ Annual SAQ              │
 * └────────┴──────────────────────────────────────┴──────────────────────────┘
 *
 * SAQ = Self-Assessment Questionnaire
 * SAQ A = card data fully handled by third party (most mobile apps)
 * SAQ A-EP = partial outsourcing (web redirects)
 * SAQ D = you handle card data yourself (avoid this!)
 *
 * DEVELOPER RESPONSIBILITIES vs SDK RESPONSIBILITIES:
 * ┌───────────────────────────────────────────────────────────────────────────┐
 * │ YOU (developer) must:              │ SDK handles:                        │
 * ├───────────────────────────────────────────────────────────────────────────┤
 * │ - Use SDK's pre-built UI for card  │ - Card data encryption in transit   │
 * │   input (never custom text fields) │ - Tokenization on their servers     │
 * │ - Never log card numbers or CVVs   │ - PCI-compliant data storage        │
 * │ - Never store card data locally    │ - Secure communication with banks   │
 * │ - Use TLS 1.2+ for all traffic     │ - Handling 3DS challenges           │
 * │ - Implement certificate pinning    │ - Fraud detection on card data      │
 * │ - Keep SDK versions up to date     │ - PCI audit and certification       │
 * └───────────────────────────────────────────────────────────────────────────┘
 *
 * INTERVIEW TIP: If asked "how do you handle credit card data in your app?"
 * the answer is "We DON'T. We use a PCI-compliant payment SDK (Stripe, Braintree,
 * Adyen) that tokenizes card data on their servers. Our app and backend only ever
 * see tokens, never raw card numbers."
 */

/**
 * Demonstrates the concept of tokenization: replacing sensitive card data
 * with a non-sensitive token. In a real app, this is done by the payment SDK
 * (Stripe, Braintree, etc.) -- we NEVER implement this ourselves.
 */
fun demonstratePciTokenizationConcept() {
    println("=== PCI DSS Tokenization Concept ===")

    // In a real app, the user types card info into Stripe's CardInputWidget
    // (an Android View provided by the Stripe SDK). The raw card number
    // NEVER enters your code.

    val rawCardNumber = "4242424242424242" // ONLY for demonstration!
    val maskedCard = "****${rawCardNumber.takeLast(4)}"

    // The payment SDK sends card data DIRECTLY to its servers and returns a token.
    val token = "tok_${UUID.randomUUID().toString().take(16)}"

    println("  Raw card (NEVER in your code): $rawCardNumber")
    println("  Masked (safe to display):      $maskedCard")
    println("  Token (safe to store/transmit): $token")
    println()
    println("  Your backend uses the TOKEN to charge the card via the Stripe API.")
    println("  Your app and backend NEVER see the full card number.")
}


// =====================================================
// 2. PAYMENT SDKs
// =====================================================

/**
 * STRIPE SDK FLOW:
 * ┌──────────────────────────────────────────────────────────────────────────┐
 * │ 1. App: Display Stripe's CardInputWidget (or PaymentSheet)              │
 * │ 2. User enters card details into Stripe's UI components                 │
 * │ 3. Stripe SDK sends card data to Stripe servers (bypasses your backend) │
 * │ 4. Stripe returns a PaymentMethod ID or token to your app               │
 * │ 5. Your app sends token to YOUR backend                                 │
 * │ 6. Your backend calls Stripe API with the token to create a charge      │
 * │ 7. Stripe processes payment with the bank                               │
 * │ 8. Your backend receives confirmation and updates the order             │
 * └──────────────────────────────────────────────────────────────────────────┘
 *
 * DETAILED ASCII FLOW:
 *
 *   ┌─────────┐         ┌────────────┐        ┌──────────────┐       ┌───────┐
 *   │  User   │         │  Your App  │        │ Stripe SDK / │       │ Your  │
 *   │         │         │            │        │ Stripe Servers│       │Backend│
 *   └────┬────┘         └─────┬──────┘        └──────┬───────┘       └───┬───┘
 *        │ enters card        │                      │                   │
 *        │──────────────────→ │  (SDK UI captures)   │                   │
 *        │                    │ ────────────────────→ │                   │
 *        │                    │                      │ tokenize          │
 *        │                    │  ← token/pmId ────── │                   │
 *        │                    │                      │                   │
 *        │                    │ ── send token ─────────────────────────→ │
 *        │                    │                      │                   │
 *        │                    │                      │ ← charge(token) ─ │
 *        │                    │                      │                   │
 *        │                    │                      │ ── result ──────→ │
 *        │                    │  ← confirmation ─────────────────────── │
 *        │ ← show result ─── │                      │                   │
 *
 * STRIPE ANDROID INTEGRATION (conceptual, using Stripe SDK comments):
 * In build.gradle:
 *   implementation("com.stripe:stripe-android:20.x.x")
 *
 * In your Activity/Fragment:
 *   // Option A: PaymentSheet (recommended, full UI provided by Stripe)
 *   val paymentSheet = PaymentSheet(activity, ::onPaymentSheetResult)
 *   // Fetch a PaymentIntent client secret from YOUR backend
 *   // Then: paymentSheet.presentWithPaymentIntent(clientSecret, config)
 *
 *   // Option B: Custom UI with CardInputWidget
 *   // val cardWidget = findViewById<CardInputWidget>(R.id.cardInputWidget)
 *   // val params = cardWidget.paymentMethodCreateParams ?: return
 *   // stripe.createPaymentMethod(params, callback)
 *
 * BRAINTREE:
 * - Drop-in UI: pre-built payment UI (cards, PayPal, Venmo, Google Pay)
 * - Hosted Fields: individual card fields hosted by Braintree (for web)
 * - On Android: DropInRequest → startActivityForResult → nonce returned
 * - PayPal integration built in
 * - In build.gradle: implementation("com.braintreepayments.api:drop-in:6.x.x")
 *
 * ADYEN:
 * - Drop-in: full payment screen with all configured payment methods
 * - Components: individual payment method components (card, iDEAL, etc.)
 * - Supports 250+ payment methods worldwide
 * - In build.gradle: implementation("com.adyen.checkout:drop-in:5.x.x")
 *
 * GOOGLE PAY:
 * - Google Pay API: presents a bottom sheet with saved cards from Google account
 * - No need to handle card data; Google returns a payment token
 * - Token is sent to your payment processor (Stripe, Braintree, Adyen, etc.)
 * - In build.gradle: implementation("com.google.android.gms:play-services-wallet:19.x.x")
 *
 * COMPARISON TABLE:
 * ┌──────────────┬────────────┬────────────────┬───────────────┬─────────────┐
 * │ Feature      │ Stripe     │ Braintree      │ Adyen         │ Google Pay  │
 * ├──────────────┼────────────┼────────────────┼───────────────┼─────────────┤
 * │ Drop-in UI   │ PaymentSht │ DropInRequest  │ DropIn        │ Bottom sht  │
 * │ Custom UI    │ CardWidget │ Hosted Fields  │ Components    │ N/A         │
 * │ PayPal       │ Separate   │ Built-in       │ Component     │ N/A         │
 * │ Google Pay   │ Built-in   │ Built-in       │ Built-in      │ Native      │
 * │ Apple Pay    │ iOS only   │ iOS only       │ iOS only      │ N/A         │
 * │ 3DS support  │ Built-in   │ Built-in       │ Built-in      │ Via proc.   │
 * │ Subscriptions│ Yes        │ Yes            │ Yes           │ N/A         │
 * │ # of methods │ ~30        │ ~20            │ 250+          │ Cards only  │
 * │ Pricing      │ 2.9%+30c   │ 2.59%+49c      │ Varies        │ Free*       │
 * └──────────────┴────────────┴────────────────┴───────────────┴─────────────┘
 * * Google Pay itself is free; your processor charges normal fees.
 */

/**
 * A simplified model representing a payment result, illustrating the kind
 * of data your app works with. Note: no raw card data -- only tokens and status.
 */
data class PaymentResult(
    val transactionId: String,
    val status: PaymentStatus,
    val tokenUsed: String,
    val amountCents: Long,
    val currency: String,
    val errorMessage: String? = null
)

enum class PaymentStatus {
    SUCCESS,
    REQUIRES_3DS,
    DECLINED,
    ERROR
}

/**
 * Simulates what your backend would do: receive a token from the app,
 * call the payment processor's API, and return a result.
 * In reality this is server-side code; shown here for learning purposes.
 */
fun simulateBackendCharge(paymentToken: String, amountCents: Long, currency: String): PaymentResult {
    println("=== Simulated Backend Charge ===")
    println("  Received token: $paymentToken")
    println("  Amount: ${amountCents / 100.0} $currency")

    // Simulating a successful charge
    return PaymentResult(
        transactionId = "txn_${UUID.randomUUID().toString().take(12)}",
        status = PaymentStatus.SUCCESS,
        tokenUsed = paymentToken,
        amountCents = amountCents,
        currency = currency
    ).also {
        println("  Result: ${it.status}, Transaction ID: ${it.transactionId}")
    }
}


// =====================================================
// 3. STRONG CUSTOMER AUTHENTICATION (SCA) / 3D SECURE
// =====================================================

/**
 * SCA = Strong Customer Authentication
 * Required by PSD2 (EU regulation) for electronic payments.
 *
 * SCA requires at least 2 of these 3 factors:
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  KNOWLEDGE          │  POSSESSION         │  INHERENCE         │
 * │  (something you     │  (something you     │  (something you    │
 * │   know)             │   have)             │   are)             │
 * ├─────────────────────┼─────────────────────┼────────────────────┤
 * │  - Password         │  - Phone            │  - Fingerprint     │
 * │  - PIN              │  - Hardware token   │  - Face ID         │
 * │  - Security Q&A     │  - Smart card       │  - Voice pattern   │
 * └─────────────────────┴─────────────────────┴────────────────────┘
 *
 * 3D SECURE (3DS):
 * Protocol that adds an authentication step during online card payments.
 * Brand names: "Verified by Visa", "Mastercard SecureCode", "Amex SafeKey"
 *
 * 3DS1 vs 3DS2:
 * ┌──────────────────┬──────────────────────┬──────────────────────────┐
 * │ Aspect           │ 3DS1                 │ 3DS2                     │
 * ├──────────────────┼──────────────────────┼──────────────────────────┤
 * │ User experience  │ Full-page redirect   │ In-app challenge or      │
 * │                  │ to bank website      │ frictionless (no action) │
 * │ Mobile support   │ Poor (web-based)     │ Native SDK support       │
 * │ Data shared      │ Minimal              │ Rich device/context data │
 * │ Frictionless     │ No                   │ Yes (risk-based)         │
 * │ Conversion rate  │ Lower (drop-off)     │ Higher                   │
 * │ Liability shift  │ Yes                  │ Yes                      │
 * │ Regulation       │ Pre-PSD2             │ PSD2 compliant           │
 * └──────────────────┴──────────────────────┴──────────────────────────┘
 *
 * 3DS2 MOBILE FLOW:
 * ┌─────────┐      ┌────────────┐      ┌────────────┐      ┌───────────┐
 * │  App    │ ───→ │ Payment    │ ───→ │ Card       │ ───→ │ Issuing   │
 * │ (user   │      │ SDK        │      │ Network    │      │ Bank      │
 * │  pays)  │      │ (3DS SDK)  │      │ (Visa/MC)  │      │ (auth)    │
 * └─────────┘      └────────────┘      └────────────┘      └───────────┘
 *      │                 │                                       │
 *      │                 │  Device data, browser data,           │
 *      │                 │  transaction context sent ───────────→│
 *      │                 │                                       │
 *      │                 │          Risk assessment:              │
 *      │                 │     ┌──────────────────────────┐      │
 *      │                 │     │ Low risk → FRICTIONLESS   │      │
 *      │                 │     │ (auto-approved, no user   │      │
 *      │                 │     │  interaction needed)      │      │
 *      │                 │     ├──────────────────────────┤      │
 *      │                 │     │ High risk → CHALLENGE     │      │
 *      │                 │     │ (OTP, biometric, etc.    │      │
 *      │                 │     │  shown in-app via SDK)   │      │
 *      │                 │     └──────────────────────────┘      │
 *
 * INTEGRATION PATTERN (Stripe example, in comments):
 *   // 1. Create PaymentIntent on backend with automatic_payment_methods
 *   // 2. Confirm payment in app: stripe.confirmPayment(clientSecret, params)
 *   // 3. If 3DS required, Stripe SDK shows in-app challenge automatically
 *   // 4. Handle result in onPaymentSheetResult callback
 *   //
 *   // For Adyen:
 *   // 1. /payments call → action object returned if 3DS needed
 *   // 2. Pass action to Adyen3DS2Component.handleAction(action)
 *   // 3. Component shows challenge UI
 *   // 4. Result sent via onAdditionalDetails callback
 *
 * INTERVIEW TIP: Explain the difference between frictionless and challenge flow.
 * Frictionless = bank's risk engine approves based on device/context data (no user action).
 * Challenge = user must actively authenticate (OTP, biometric in bank app, etc.).
 * SCA exemptions exist for low-value payments (<30 EUR), recurring payments,
 * trusted beneficiaries, and low-risk transactions (TRA).
 */

/**
 * Represents a 3DS authentication outcome. In a real app, the payment SDK
 * returns this as part of the payment confirmation flow.
 */
enum class ThreeDSResult {
    FRICTIONLESS_SUCCESS,   // Approved without user interaction
    CHALLENGE_SUCCESS,      // User completed challenge successfully
    CHALLENGE_FAILED,       // User failed challenge or cancelled
    NOT_ENROLLED,           // Card not enrolled in 3DS
    ERROR                   // Technical error
}

fun demonstrate3DSConcept() {
    println("=== 3D Secure Concept ===")

    val scenarios = mapOf(
        "Low-risk, known device"  to ThreeDSResult.FRICTIONLESS_SUCCESS,
        "New device, high amount" to ThreeDSResult.CHALLENGE_SUCCESS,
        "Suspicious IP address"   to ThreeDSResult.CHALLENGE_FAILED,
        "Old card, no 3DS"        to ThreeDSResult.NOT_ENROLLED
    )

    for ((scenario, result) in scenarios) {
        val action = when (result) {
            ThreeDSResult.FRICTIONLESS_SUCCESS -> "Approved (no user action needed)"
            ThreeDSResult.CHALLENGE_SUCCESS -> "Challenge shown -> User verified -> Approved"
            ThreeDSResult.CHALLENGE_FAILED -> "Challenge shown -> Failed -> Payment declined"
            ThreeDSResult.NOT_ENROLLED -> "Proceed without 3DS (liability on merchant)"
            ThreeDSResult.ERROR -> "Retry or fall back"
        }
        println("  Scenario: $scenario")
        println("    -> $action")
    }
}


// =====================================================
// 4. BIOMETRIC AUTHENTICATION FOR TRANSACTIONS
// =====================================================

/**
 * Biometric auth for fintech is NOT just "is the user present?"
 * It must be BOUND TO A CRYPTOGRAPHIC OPERATION.
 *
 * Weak approach (DO NOT use for payments):
 *   BiometricPrompt → success callback → proceed with payment
 *   Problem: callback can be faked; no cryptographic proof
 *
 * Strong approach (USE THIS for payments):
 *   1. Generate asymmetric key pair in Android KeyStore
 *      - setUserAuthenticationRequired(true)
 *      - setInvalidatedByBiometricEnrollment(true)
 *   2. Create a Signature or Cipher object with the private key
 *   3. Wrap it in a CryptoObject: BiometricPrompt.CryptoObject(signature)
 *   4. BiometricPrompt.authenticate(cryptoObject)
 *   5. On success: use the now-unlocked Signature to sign the transaction
 *   6. Send signed transaction to backend; backend verifies with public key
 *
 * FLOW:
 * ┌──────────────┐     ┌──────────────┐     ┌─────────────────┐
 * │ App creates  │────→│ BiometricPrmt│────→│ On success:     │
 * │ CryptoObject │     │ authenticate │     │ use unlocked    │
 * │ with key from│     │ (fingerprint │     │ Signature to    │
 * │ KeyStore     │     │  or face)    │     │ sign transaction│
 * └──────────────┘     └──────────────┘     └────────┬────────┘
 *                                                     │
 *                                                     ▼
 *                                            ┌─────────────────┐
 *                                            │ Backend verifies │
 *                                            │ signature with   │
 *                                            │ stored public key│
 *                                            └─────────────────┘
 *
 * KEY CODE CONCEPTS (Android-specific, described in comments):
 *
 * // Step 1: Generate key pair in KeyStore
 * val keyPairGenerator = KeyPairGenerator.getInstance(
 *     KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore"
 * )
 * keyPairGenerator.initialize(
 *     KeyGenParameterSpec.Builder("transaction_signing_key",
 *         KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
 *         .setDigests(KeyProperties.DIGEST_SHA256)
 *         .setUserAuthenticationRequired(true) // <-- requires biometric
 *         .setInvalidatedByBiometricEnrollment(true)
 *         .build()
 * )
 * val keyPair = keyPairGenerator.generateKeyPair()
 *
 * // Step 2: Create Signature and CryptoObject
 * val signature = Signature.getInstance("SHA256withECDSA")
 * signature.initSign(keyPair.private) // This will FAIL until biometric auth
 * val cryptoObject = BiometricPrompt.CryptoObject(signature)
 *
 * // Step 3: Authenticate
 * biometricPrompt.authenticate(promptInfo, cryptoObject)
 *
 * // Step 4: In onAuthenticationSucceeded
 * override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
 *     val sig = result.cryptoObject?.signature ?: return
 *     sig.update(transactionData.toByteArray())
 *     val signedBytes = sig.sign()
 *     // Send signedBytes + transactionData to backend
 * }
 *
 * INTERVIEW TIP: Always emphasize the CryptoObject binding. Without it,
 * biometric auth is just a UI gate -- it provides no cryptographic guarantee.
 * With CryptoObject, the private key in the KeyStore is only usable after
 * successful biometric authentication, enforced by the hardware TEE/SE.
 */

/**
 * Demonstrates conceptual transaction signing using standard JVM crypto.
 * On Android, the private key would live in the KeyStore and require
 * biometric authentication to use.
 */
fun demonstrateTransactionSigning() {
    println("=== Biometric Transaction Signing (Conceptual) ===")

    // Generate a key pair (on Android, this would be in the KeyStore
    // with setUserAuthenticationRequired(true))
    val keyPairGen = KeyPairGenerator.getInstance("EC")
    keyPairGen.initialize(256)
    val keyPair = keyPairGen.generateKeyPair()

    // Transaction data to sign
    val transactionData = "TRANSFER|amount=5000|currency=USD|to=acct_12345|nonce=abc123"
    println("  Transaction data: $transactionData")

    // Sign (on Android, this step would only work after BiometricPrompt succeeds)
    val signer = Signature.getInstance("SHA256withECDSA")
    signer.initSign(keyPair.private)
    signer.update(transactionData.toByteArray())
    val signatureBytes = signer.sign()
    val signatureB64 = Base64.getEncoder().encodeToString(signatureBytes)
    println("  Signature (base64): ${signatureB64.take(40)}...")

    // Verify on "backend" side
    val verifier = Signature.getInstance("SHA256withECDSA")
    verifier.initVerify(keyPair.public)
    verifier.update(transactionData.toByteArray())
    val isValid = verifier.verify(signatureBytes)
    println("  Backend verification: $isValid")
}


// =====================================================
// 5. ENCRYPTION LIBRARIES
// =====================================================

/**
 * COMPARISON OF ENCRYPTION LIBRARIES:
 * ┌─────────────────┬───────────────────┬───────────────────┬───────────────────┐
 * │ Aspect          │ Google Tink       │ Bouncy Castle     │ AndroidX Security │
 * ├─────────────────┼───────────────────┼───────────────────┼───────────────────┤
 * │ Level           │ High-level        │ Low-level         │ High-level        │
 * │ Ease of use     │ Very easy         │ Complex           │ Very easy         │
 * │ Misuse-proof    │ Yes (by design)   │ No (easy to       │ Yes               │
 * │                 │                   │  misuse)          │                   │
 * │ Key management  │ Built-in KeySet   │ Manual            │ MasterKey API     │
 * │ Algorithms      │ Curated safe set  │ Everything        │ AES256-GCM        │
 * │ Platform        │ JVM, Android, iOS │ JVM, Android      │ Android only      │
 * │                 │ C++, Go, Python   │                   │                   │
 * │ Use when        │ General crypto    │ Need specific     │ SharedPrefs &     │
 * │                 │ in app            │ algo/protocol     │ file encryption   │
 * │ Key rotation    │ Built-in          │ Manual            │ Not built-in      │
 * └─────────────────┴───────────────────┴───────────────────┴───────────────────┘
 *
 * GOOGLE TINK:
 * - Modern cryptographic library by Google
 * - Designed to be hard to misuse: no way to pick insecure parameters
 * - Primitives: AEAD (encrypt), MAC (auth), Digital Signatures, Hybrid Encryption
 * - KeysetHandle manages keys with rotation support
 *
 * Conceptual Tink usage:
 *   // Add dependency: implementation("com.google.crypto.tink:tink-android:1.x.x")
 *
 *   // Initialize
 *   TinkConfig.register()  // or AeadConfig.register()
 *
 *   // Generate a new keyset
 *   val keysetHandle = KeysetHandle.generateNew(
 *       AeadKeyTemplates.AES256_GCM
 *   )
 *
 *   // Encrypt
 *   val aead = keysetHandle.getPrimitive(Aead::class.java)
 *   val ciphertext = aead.encrypt(plaintext, associatedData)
 *
 *   // Decrypt
 *   val decrypted = aead.decrypt(ciphertext, associatedData)
 *
 *   // Store keyset in Android KeyStore (for production):
 *   val masterKeyUri = "android-keystore://my_master_key"
 *   val keysetHandle = KeysetHandle.generateNew(AeadKeyTemplates.AES256_GCM)
 *   keysetHandle.write(JsonKeysetWriter.withOutputStream(output), masterAead)
 *
 * BOUNCY CASTLE:
 * - Comprehensive crypto provider: RSA, EC, AES, ChaCha20, etc.
 * - Used when you need a specific algorithm not in Tink
 * - Requires careful parameter selection (easy to get wrong)
 *
 * AndroidX SECURITY (EncryptedSharedPreferences, EncryptedFile):
 * - Part of Jetpack, designed for simple Android storage encryption
 * - Uses Tink under the hood
 * - EncryptedSharedPreferences: drop-in replacement for SharedPreferences
 * - EncryptedFile: streaming encryption for files
 *
 * Conceptual AndroidX Security usage:
 *   // val masterKey = MasterKey.Builder(context)
 *   //     .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
 *   //     .build()
 *   //
 *   // val encryptedPrefs = EncryptedSharedPreferences.create(
 *   //     context, "secure_prefs", masterKey,
 *   //     EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
 *   //     EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
 *   // )
 *   //
 *   // encryptedPrefs.edit().putString("auth_token", token).apply()
 *   // val token = encryptedPrefs.getString("auth_token", null)
 *
 * INTERVIEW TIP: Recommend Tink for general crypto, AndroidX Security for
 * SharedPreferences/files, and Bouncy Castle only when you need a specific
 * algorithm. Emphasize that you should NEVER implement your own crypto
 * algorithms -- always use well-tested libraries.
 */

/**
 * Demonstrates HMAC using standard JVM crypto (javax.crypto.Mac).
 * This is the kind of operation Tink makes safer and simpler,
 * but here we show the raw JVM approach for learning.
 */
fun demonstrateHmac(message: String, secretKey: String): String {
    val mac = Mac.getInstance("HmacSHA256")
    val keySpec = SecretKeySpec(secretKey.toByteArray(), "HmacSHA256")
    mac.init(keySpec)
    val hmacBytes = mac.doFinal(message.toByteArray())
    return Base64.getEncoder().encodeToString(hmacBytes)
}


// =====================================================
// 6. SECURE NETWORKING FOR FINTECH
// =====================================================

/**
 * Secure networking is foundational for fintech. Every API call potentially
 * carries financial data, authentication tokens, or transaction instructions.
 *
 * KEY REQUIREMENTS:
 * 1. TLS 1.2+ (TLS 1.3 preferred) for all connections
 * 2. Certificate pinning to prevent MITM attacks
 * 3. Request signing to prevent tampering
 * 4. No sensitive data in URLs (use POST body or headers)
 *
 * CERTIFICATE PINNING (see also CertificatePinning.kt):
 * ┌─────────────────────────────────────────────────────────────────┐
 * │ Certificate Pinning vs Public Key Pinning                       │
 * ├──────────────────────┬──────────────────────────────────────────┤
 * │ Certificate pinning  │ Pin the exact certificate                │
 * │                      │ Must update app when cert rotates        │
 * │                      │ More restrictive                         │
 * ├──────────────────────┼──────────────────────────────────────────┤
 * │ Public key pinning   │ Pin the public key (SPKI hash)          │
 * │                      │ Survives cert rotation (if key reused)  │
 * │                      │ Recommended for mobile apps              │
 * ├──────────────────────┼──────────────────────────────────────────┤
 * │ Both can use:        │ OkHttp CertificatePinner                │
 * │                      │ Network Security Config (Android)       │
 * │                      │ TrustKit library                        │
 * └──────────────────────┴──────────────────────────────────────────┘
 *
 * OkHttp certificate pinning example (in comments):
 *   // val client = OkHttpClient.Builder()
 *   //     .certificatePinner(
 *   //         CertificatePinner.Builder()
 *   //             .add("api.mybank.com", "sha256/AAAAAAAAAA...")  // primary
 *   //             .add("api.mybank.com", "sha256/BBBBBBBBBB...")  // backup
 *   //             .build()
 *   //     )
 *   //     .build()
 *
 * API REQUEST SIGNING:
 * Many fintech APIs require requests to be signed to prove:
 * 1. The request came from your app (authenticity)
 * 2. The request was not modified in transit (integrity)
 * 3. The request is fresh (replay protection via timestamp/nonce)
 *
 * SIGNING FLOW:
 * ┌────────────────────────────────────────────────────────────────────┐
 * │ 1. Collect: HTTP method + path + timestamp + nonce + body         │
 * │ 2. Create canonical string: "POST\n/api/transfer\n1706000000\n..." │
 * │ 3. Compute HMAC-SHA256(canonical_string, api_secret)              │
 * │ 4. Add to headers: X-Signature, X-Timestamp, X-Nonce             │
 * │ 5. Server recomputes HMAC and compares                            │
 * └────────────────────────────────────────────────────────────────────┘
 */

/**
 * Demonstrates API request signing with HMAC-SHA256.
 * This is a simplified version of what fintech APIs like Stripe
 * and Plaid use to verify webhook and API request authenticity.
 */
fun signApiRequest(
    method: String,
    path: String,
    body: String,
    apiSecret: String,
    timestamp: Long = System.currentTimeMillis() / 1000,
    nonce: String = UUID.randomUUID().toString()
): Map<String, String> {
    // 1. Build canonical string
    val canonicalString = "$method\n$path\n$timestamp\n$nonce\n$body"

    // 2. Compute HMAC
    val mac = Mac.getInstance("HmacSHA256")
    val keySpec = SecretKeySpec(apiSecret.toByteArray(), "HmacSHA256")
    mac.init(keySpec)
    val signatureBytes = mac.doFinal(canonicalString.toByteArray())
    val signature = Base64.getEncoder().encodeToString(signatureBytes)

    // 3. Return headers to attach to the request
    return mapOf(
        "X-Timestamp" to timestamp.toString(),
        "X-Nonce" to nonce,
        "X-Signature" to signature
    )
}

/**
 * Verifies a signed API request (what the server does).
 */
fun verifyApiRequest(
    method: String,
    path: String,
    body: String,
    apiSecret: String,
    headers: Map<String, String>
): Boolean {
    val timestamp = headers["X-Timestamp"] ?: return false
    val nonce = headers["X-Nonce"] ?: return false
    val receivedSignature = headers["X-Signature"] ?: return false

    val canonicalString = "$method\n$path\n$timestamp\n$nonce\n$body"

    val mac = Mac.getInstance("HmacSHA256")
    val keySpec = SecretKeySpec(apiSecret.toByteArray(), "HmacSHA256")
    mac.init(keySpec)
    val expectedSignature = Base64.getEncoder().encodeToString(
        mac.doFinal(canonicalString.toByteArray())
    )

    return receivedSignature == expectedSignature
}


// =====================================================
// 7. LOCAL DATA PROTECTION
// =====================================================

/**
 * Fintech apps store sensitive data locally: tokens, account info,
 * cached transactions, user preferences tied to financial accounts.
 *
 * PROTECTION STRATEGIES:
 *
 * 1. EncryptedSharedPreferences (AndroidX Security)
 *    - For: auth tokens, user settings, small key-value data
 *    - Keys encrypted with AES256-SIV, values with AES256-GCM
 *    - Drop-in replacement for SharedPreferences
 *
 * 2. SQLCipher + Room
 *    - For: transaction history, account data, financial records
 *    - Encrypts entire SQLite database at rest
 *    - Transparent to Room DAOs
 *    // In build.gradle:
 *    // implementation("net.zetetic:android-database-sqlcipher:4.x.x")
 *    // implementation("androidx.sqlite:sqlite-ktx:2.x.x")
 *    //
 *    // val passphrase = SQLiteDatabase.getBytes("secret".toCharArray())
 *    // val factory = SupportFactory(passphrase)
 *    // Room.databaseBuilder(context, AppDatabase::class.java, "finance.db")
 *    //     .openHelperFactory(factory)
 *    //     .build()
 *
 * 3. NO PII IN LOGS
 *    ┌──────────────────────────────────────────────────────────────────┐
 *    │ NEVER LOG:                    │ OK TO LOG:                      │
 *    ├──────────────────────────────────────────────────────────────────┤
 *    │ - Full account numbers        │ - Last 4 digits of account      │
 *    │ - Card numbers, CVVs          │ - Transaction IDs               │
 *    │ - SSN / national IDs          │ - Status codes                  │
 *    │ - Auth tokens / API keys      │ - Error messages (sanitized)    │
 *    │ - Passwords                   │ - Masked identifiers            │
 *    │ - Biometric data              │ - Timing/performance metrics    │
 *    │ - Full names + account data   │ - Feature flags                 │
 *    └──────────────────────────────────────────────────────────────────┘
 *
 * 4. SECURE DATA DELETION
 *    - Overwrite data before deleting (especially for unencrypted fallbacks)
 *    - Clear SharedPreferences values, then remove keys
 *    - SQLCipher: delete the encrypted DB file entirely
 *
 * 5. MEMORY SAFETY
 *    - Use CharArray for passwords and PINs, NOT String
 *      (Strings are immutable and may stay in memory/string pool)
 *    - Zero out CharArrays after use: array.fill('\u0000')
 *    - Use ByteArray for crypto keys, zero after use
 *    - Avoid putting sensitive data in Bundle/Intent extras
 *
 * INTERVIEW TIP: When asked about secure local storage, mention the FULL stack:
 * EncryptedSharedPreferences for small data, SQLCipher for databases,
 * KeyStore for crypto keys, and memory hygiene for runtime secrets.
 */

/**
 * Demonstrates memory-safe handling of sensitive data.
 * Key principle: use mutable arrays (not immutable Strings) so we
 * can overwrite sensitive values when we are done with them.
 */
fun demonstrateMemorySafety() {
    println("=== Memory Safety for Sensitive Data ===")

    // BAD: String stays in memory (immutable, may be interned)
    val badPin = "1234" // Cannot be overwritten in memory!
    println("  BAD: PIN as String = $badPin (cannot erase from memory)")

    // GOOD: CharArray can be zeroed out after use
    val goodPin = charArrayOf('1', '2', '3', '4')
    println("  GOOD: PIN as CharArray = ${String(goodPin)}")

    // Use the PIN for whatever operation...

    // Then zero it out
    goodPin.fill('\u0000')
    println("  After clearing: CharArray = [${goodPin.joinToString(",")}] (zeroed)")

    // Same for crypto keys
    val keyBytes = ByteArray(32) { it.toByte() }
    println("  Key bytes (before clear): ${keyBytes.take(4)}...")
    keyBytes.fill(0)
    println("  Key bytes (after clear):  ${keyBytes.take(4)}... (all zeros)")
}

/**
 * Demonstrates safe logging: sanitizes sensitive fields before logging.
 */
fun safeLog(accountNumber: String, transactionId: String, amount: Double) {
    val masked = if (accountNumber.length > 4) {
        "****${accountNumber.takeLast(4)}"
    } else {
        "****"
    }
    println("  [LOG] Account: $masked | TxnID: $transactionId | Amount: $amount")
}


// =====================================================
// 8. ANTI-FRAUD MEASURES
// =====================================================

/**
 * Fintech apps must detect and prevent fraud at multiple layers.
 * Most heavy lifting is server-side, but the app provides crucial signals.
 *
 * ANTI-FRAUD LAYERS:
 * ┌─────────────────────────────────────────────────────────────────────┐
 * │ Layer              │ What                │ Where                    │
 * ├─────────────────────────────────────────────────────────────────────┤
 * │ Device fingerprint │ Hardware ID, model, │ Client (app)             │
 * │                    │ OS, screen, locale  │                          │
 * │ Behavioral biomet. │ Typing speed, swipe │ Client (SDK collects)    │
 * │                    │ patterns, hold angle│                          │
 * │ Tamper detection   │ Root, emulator,     │ Client (app)             │
 * │                    │ debugger, hooking   │                          │
 * │ Geo verification   │ GPS, IP geolocation │ Client + Server          │
 * │ Velocity checks    │ Transaction freq,   │ Server                   │
 * │                    │ amount patterns     │                          │
 * │ ML fraud scoring   │ Transaction risk    │ Server (payment proc.)   │
 * │                    │ score               │                          │
 * └─────────────────────────────────────────────────────────────────────┘
 *
 * TAMPER DETECTION CHECKS:
 * ┌────────────────────────────────────────────────────────────────────┐
 * │ Check              │ How                            │ Risk         │
 * ├────────────────────────────────────────────────────────────────────┤
 * │ Root detection     │ Check for su, Magisk, SuperSU  │ Elevated     │
 * │                    │ Check /system/app/Superuser.apk│ privileges   │
 * │ Emulator detection │ Check Build.FINGERPRINT,       │ Automated    │
 * │                    │ HARDWARE, DEVICE for "generic" │ attacks      │
 * │ Debugger detection │ Debug.isDebuggerConnected()    │ Runtime      │
 * │                    │ ApplicationInfo.FLAG_DEBUGGABLE│ manipulation │
 * │ Integrity check    │ Google Play Integrity API      │ Tampered APK │
 * │                    │ (replaces SafetyNet Attest.)   │              │
 * │ Hooking detection  │ Check for Frida, Xposed        │ Method       │
 * │                    │ framework artifacts             │ hooking      │
 * └────────────────────────────────────────────────────────────────────┘
 *
 * THIRD-PARTY FRAUD SDKS:
 * - Google Play Integrity API (replaces SafetyNet)
 * - Sift Science: device signals + behavioral analytics
 * - ThreatMetrix (LexisNexis): device identity + risk scoring
 * - Sardine: behavioral biometrics + device intelligence
 * - Promon SHIELD: runtime application self-protection (RASP)
 *
 * INTERVIEW TIP: Fraud prevention is a cat-and-mouse game. No single check
 * is sufficient. Emphasize defense in depth: combine device signals, behavioral
 * analysis, and server-side rules. Root/emulator detection can be bypassed
 * by determined attackers, so it is one signal among many, not a hard gate
 * (unless your risk policy requires it).
 */

/**
 * Conceptual device fingerprint collection.
 * On a real Android device, you would use Build.MODEL, Build.MANUFACTURER,
 * Settings.Secure.ANDROID_ID, screen metrics, locale, timezone, etc.
 * Here we simulate with JVM system properties.
 */
data class DeviceFingerprint(
    val osName: String,
    val osVersion: String,
    val deviceModel: String,
    val locale: String,
    val timezone: String,
    val screenDensity: String,
    val fingerprintHash: String
)

fun collectDeviceFingerprint(): DeviceFingerprint {
    val osName = System.getProperty("os.name") ?: "unknown"
    val osVersion = System.getProperty("os.version") ?: "unknown"
    val deviceModel = System.getProperty("os.arch") ?: "unknown"
    val locale = java.util.Locale.getDefault().toString()
    val timezone = java.util.TimeZone.getDefault().id

    // On Android: DisplayMetrics.density
    val screenDensity = "N/A (JVM)"

    // Create a hash of all signals combined
    val raw = "$osName|$osVersion|$deviceModel|$locale|$timezone"
    val hash = raw.hashCode().toUInt().toString(16)

    return DeviceFingerprint(
        osName = osName,
        osVersion = osVersion,
        deviceModel = deviceModel,
        locale = locale,
        timezone = timezone,
        screenDensity = screenDensity,
        fingerprintHash = hash
    )
}


// =====================================================
// 9. REGULATORY COMPLIANCE
// =====================================================

/**
 * Fintech apps must comply with a patchwork of regulations depending
 * on the markets they operate in.
 *
 * KEY REGULATIONS:
 *
 * PSD2 (Payment Services Directive 2) - EU:
 * ┌─────────────────────────────────────────────────────────────────┐
 * │ Requirement           │ What it means for your app              │
 * ├─────────────────────────────────────────────────────────────────┤
 * │ Strong Customer Auth  │ 2-factor auth for payments (see SCA)   │
 * │ Open Banking          │ Banks must provide APIs for account     │
 * │                       │ data access (with user consent)        │
 * │ Secure communication  │ TLS, mutual auth for bank APIs         │
 * │ Transaction monitoring│ Real-time fraud detection mandatory    │
 * └─────────────────────────────────────────────────────────────────┘
 *
 * GDPR (General Data Protection Regulation) - EU:
 * ┌─────────────────────────────────────────────────────────────────┐
 * │ Principle             │ Impact on fintech apps                  │
 * ├─────────────────────────────────────────────────────────────────┤
 * │ Data minimization     │ Only collect financial data you need    │
 * │ Purpose limitation    │ Use data only for stated purpose        │
 * │ Right to erasure      │ User can request data deletion BUT      │
 * │                       │ financial records have retention period │
 * │                       │ (5-10 years for tax/AML compliance)    │
 * │ Data portability      │ Export user's financial data on request │
 * │ Breach notification   │ 72-hour window to report data breaches │
 * │ Data residency        │ Some countries require data stored      │
 * │                       │ locally (EU, Russia, India, China)     │
 * └─────────────────────────────────────────────────────────────────┘
 *
 * RIGHT TO ERASURE vs TRANSACTION RETENTION:
 * This is a key tension in fintech. Users have the right to delete their data
 * under GDPR, but anti-money laundering (AML) laws require keeping transaction
 * records for 5-10 years. The solution:
 * - Delete personal preferences, app usage data, marketing data
 * - Anonymize (not delete) transaction records: remove PII, keep amounts/dates
 * - Keep KYC documents for the legally required retention period
 * - Document your retention policy clearly
 *
 * KYC (Know Your Customer):
 * - Identity verification before opening accounts or large transactions
 * - Document verification: passport, driver's license, utility bills
 * - Liveness checks: selfie with document, video verification
 * - SDKs: Onfido, Jumio, Veriff, Sumsub
 *
 * AML (Anti-Money Laundering):
 * - Transaction monitoring for suspicious patterns
 * - Sanctions screening (OFAC, EU sanctions lists)
 * - Suspicious Activity Reports (SARs) filing
 * - Most of this is server-side; the app may trigger additional verification
 *
 * INTERVIEW TIP: When discussing GDPR in fintech, always mention the tension
 * between right to erasure and AML/tax record retention. The answer is
 * anonymization: strip PII from transaction records while keeping the
 * financial data needed for compliance.
 */


// =====================================================
// 10. OPEN BANKING APIs
// =====================================================

/**
 * Open Banking = regulated framework allowing third-party apps to access
 * bank account data and initiate payments, with user consent, via APIs.
 *
 * STANDARDS BY REGION:
 * ┌──────────────┬─────────────────┬───────────────────────────────────────┐
 * │ Region       │ Standard        │ Key features                          │
 * ├──────────────┼─────────────────┼───────────────────────────────────────┤
 * │ EU           │ PSD2            │ Mandatory, banks must provide APIs    │
 * │              │                 │ AIS (Account Info) + PIS (Payment     │
 * │              │                 │ Initiation) + CBPII (Balance check)   │
 * │ UK           │ Open Banking    │ Based on PSD2, more prescriptive API  │
 * │              │ Standard (OBIE) │ specs, CMA-mandated for top 9 banks   │
 * │ US           │ FDX (Financial  │ Industry-led (not mandated), replaces │
 * │              │ Data Exchange)  │ screen scraping with secure APIs      │
 * │ Australia    │ CDR (Consumer   │ Government-mandated, extends beyond   │
 * │              │ Data Right)     │ banking to energy, telecom            │
 * │ Brazil       │ Open Finance    │ Central Bank mandated, phased rollout │
 * └──────────────┴─────────────────┴───────────────────────────────────────┘
 *
 * OPEN BANKING USE CASES:
 * 1. Account aggregation: show all bank accounts in one app (Plaid, Tink, Yodlee)
 * 2. Payment initiation: pay directly from bank account (bypass card networks)
 * 3. Credit scoring: analyze transaction history for lending decisions
 * 4. Personal finance: categorize spending, budgeting tools
 * 5. Identity verification: confirm account ownership
 *
 * SECURITY MODEL:
 * ┌─────────────────────────────────────────────────────────────────────┐
 * │ OAuth 2.0 + OpenID Connect                                         │
 * │                                                                     │
 * │  Your App  ──consent──→  Bank Auth Server  ──tokens──→  Your App   │
 * │     │                        │                              │      │
 * │     │                   user logs in                        │      │
 * │     │                   to bank, consents                   │      │
 * │     │                                                       │      │
 * │     └──── access_token ────→ Bank API ──── account data ───┘      │
 * │                                                                     │
 * │  FAPI (Financial-grade API):                                        │
 * │  - Stricter OAuth 2.0 profile for financial services                │
 * │  - Requires PKCE, mTLS or private_key_jwt for client auth          │
 * │  - Signed request objects (JAR)                                     │
 * │  - Sender-constrained access tokens (DPoP or certificate-bound)    │
 * └─────────────────────────────────────────────────────────────────────┘
 *
 * AGGREGATION PROVIDERS (APIs your app might use):
 * ┌─────────────┬──────────────────────────────────────────────────────┐
 * │ Provider    │ Notes                                                │
 * ├─────────────┼──────────────────────────────────────────────────────┤
 * │ Plaid       │ Most popular in US, bank linking + transactions     │
 * │ Tink (Visa) │ Popular in EU, PSD2-native, multi-bank              │
 * │ Yodlee      │ Enterprise-grade, oldest aggregator                 │
 * │ TrueLayer   │ UK/EU focused, payment initiation                   │
 * │ MX          │ US-focused, data enhancement + cleansing            │
 * │ Finicity    │ Mastercard-owned, US, lending/verification          │
 * └─────────────┴──────────────────────────────────────────────────────┘
 *
 * INTERVIEW TIP: Open Banking is transforming fintech. Be ready to explain
 * the OAuth-based consent flow: user initiates in your app, gets redirected
 * to their bank to authenticate and consent, then redirected back with an
 * authorization code that your backend exchanges for access/refresh tokens.
 * Mention FAPI if asked about security specifics.
 */


// =====================================================
// 11. FINTECH LIBRARIES & TOOLS TABLE
// =====================================================

/**
 * POPULAR ANDROID FINTECH LIBRARIES & TOOLS:
 * ┌──────────────────────┬──────────────┬────────────────────────────────────┐
 * │ Library / Tool       │ Category     │ Purpose                            │
 * ├──────────────────────┼──────────────┼────────────────────────────────────┤
 * │ Stripe Android SDK   │ Payments     │ Card tokenization, PaymentSheet    │
 * │ Braintree SDK        │ Payments     │ Drop-in UI, PayPal, Venmo         │
 * │ Adyen Checkout       │ Payments     │ 250+ payment methods, drop-in     │
 * │ Google Pay API       │ Payments     │ Wallet-based card payments         │
 * ├──────────────────────┼──────────────┼────────────────────────────────────┤
 * │ Google Tink          │ Crypto       │ High-level encryption, AEAD, MAC  │
 * │ Bouncy Castle        │ Crypto       │ Low-level crypto provider          │
 * │ AndroidX Security    │ Crypto       │ EncryptedSharedPrefs, EncryptedFile│
 * │ SQLCipher            │ Crypto       │ Encrypted SQLite for Room          │
 * ├──────────────────────┼──────────────┼────────────────────────────────────┤
 * │ OkHttp + CertPinner  │ Networking   │ Certificate pinning               │
 * │ TrustKit             │ Networking   │ Certificate pinning library        │
 * │ Retrofit             │ Networking   │ Type-safe HTTP client              │
 * ├──────────────────────┼──────────────┼────────────────────────────────────┤
 * │ Play Integrity API   │ Security     │ Device attestation (was SafetyNet) │
 * │ Promon SHIELD        │ Security     │ Runtime app self-protection (RASP) │
 * │ ProGuard / R8        │ Security     │ Code obfuscation / shrinking      │
 * │ DexGuard             │ Security     │ Advanced obfuscation + RASP       │
 * ├──────────────────────┼──────────────┼────────────────────────────────────┤
 * │ Plaid Link SDK       │ Open Banking │ Bank account linking               │
 * │ Onfido SDK           │ KYC          │ Document + face verification      │
 * │ Jumio SDK            │ KYC          │ ID verification + liveness        │
 * │ Veriff SDK           │ KYC          │ Video-based identity verification │
 * ├──────────────────────┼──────────────┼────────────────────────────────────┤
 * │ Firebase Analytics   │ Analytics    │ User behavior + funnel tracking   │
 * │ Amplitude            │ Analytics    │ Product analytics (common in fin) │
 * │ Mixpanel             │ Analytics    │ Event-based analytics             │
 * ├──────────────────────┼──────────────┼────────────────────────────────────┤
 * │ Sift Science SDK     │ Anti-fraud   │ Device signals + behavior         │
 * │ ThreatMetrix SDK     │ Anti-fraud   │ Device identity + risk scoring    │
 * │ Sardine SDK          │ Anti-fraud   │ Behavioral biometrics             │
 * └──────────────────────┴──────────────┴────────────────────────────────────┘
 */


// =====================================================
// 12. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * FINTECH ANDROID INTERVIEW Q&A:
 *
 * Q1: "How do you handle credit card data in your Android app?"
 * A: We NEVER handle raw card data. We use a PCI-compliant payment SDK
 *    (Stripe, Braintree, or Adyen) that provides UI components for card input.
 *    Card data goes directly from the SDK to the processor's servers via TLS.
 *    Our app only receives a token, which is safe to store and transmit.
 *    This keeps us at SAQ-A level for PCI DSS compliance.
 *
 * Q2: "Explain 3D Secure and how it works in a mobile app."
 * A: 3D Secure (3DS) is a protocol that adds an authentication layer during
 *    card payments. 3DS2 is the modern version, designed for mobile. The payment
 *    SDK collects device data and sends it to the card network. The issuing
 *    bank's risk engine decides: frictionless (auto-approved) or challenge
 *    (user must verify via OTP, bank app, etc.). The challenge is shown in-app
 *    by the SDK, not via browser redirect. This is required by SCA/PSD2 in the EU.
 *
 * Q3: "How do you secure biometric authentication for payments?"
 * A: We bind biometric auth to a cryptographic operation using CryptoObject.
 *    A signing key is generated in the Android KeyStore with
 *    setUserAuthenticationRequired(true). We create a Signature object with
 *    this key, wrap it in a CryptoObject, and pass it to BiometricPrompt.
 *    After successful biometric auth, the signature is unlocked and used to
 *    sign the transaction. The backend verifies with the public key. Without
 *    CryptoObject, biometric is just a UI gate and provides no crypto guarantee.
 *
 * Q4: "What encryption libraries do you recommend for Android fintech?"
 * A: Google Tink for general-purpose encryption (AEAD, MAC, signatures) --
 *    it is misuse-resistant by design. AndroidX Security (EncryptedSharedPrefs,
 *    EncryptedFile) for local storage -- it uses Tink under the hood. SQLCipher
 *    for encrypted Room databases. Bouncy Castle only when you need a specific
 *    algorithm not available in Tink. Never roll your own crypto.
 *
 * Q5: "How do you prevent fraud in a fintech Android app?"
 * A: Defense in depth. Client-side: device fingerprinting (hardware + software
 *    signals), root/emulator detection (Play Integrity API), debugger detection,
 *    behavioral biometrics (typing/swipe patterns via SDKs like Sardine).
 *    Server-side: transaction velocity checks, ML-based risk scoring, geolocation
 *    verification, sanctions screening. No single check is sufficient -- we
 *    combine signals and assign a risk score to each transaction.
 *
 * Q6: "How do you handle GDPR's right to erasure for financial records?"
 * A: There is a legal tension between GDPR right to erasure and AML/tax
 *    record retention requirements (5-10 years). The approach: delete personal
 *    preferences and non-essential data immediately. For transaction records,
 *    anonymize rather than delete -- strip PII while keeping amounts, dates,
 *    and references needed for compliance. Document this in the privacy policy.
 *
 * Q7: "What is Open Banking and how would you integrate it?"
 * A: Open Banking is a framework (mandated in EU/UK, industry-led in US) that
 *    requires banks to provide APIs for account data access and payment initiation,
 *    with user consent. We typically use aggregation providers like Plaid or Tink
 *    rather than connecting to bank APIs directly. The flow uses OAuth 2.0:
 *    user is redirected to their bank to authenticate and consent, then redirected
 *    back with an auth code. FAPI (Financial-grade API) adds extra security:
 *    PKCE, mTLS, signed request objects.
 *
 * Q8: "How do you implement certificate pinning and request signing?"
 * A: Certificate pinning via OkHttp CertificatePinner, pinning the public key
 *    (SPKI hash) rather than the full certificate so it survives cert rotation.
 *    Always pin to a backup key. Request signing: construct a canonical string
 *    from HTTP method, path, timestamp, nonce, and body, then compute HMAC-SHA256
 *    with a shared secret. Include the signature, timestamp, and nonce in request
 *    headers. The server recomputes and compares. Timestamp + nonce prevent replay.
 *
 * Q9: "How do you protect sensitive data stored locally on the device?"
 * A: EncryptedSharedPreferences for tokens and settings (AES256-GCM encryption).
 *    SQLCipher for Room databases holding financial records. Keys stored in
 *    Android KeyStore backed by hardware TEE/SE. Never log PII -- mask account
 *    numbers, never log tokens or card data. Memory safety: use CharArray for
 *    PINs and zero them after use; avoid keeping sensitive data in String
 *    (immutable, may be interned). Remove sensitive data from Bundle/Intent extras.
 *
 * Q10: "What is PSD2 and how does it affect your app?"
 * A: PSD2 is the EU's Payment Services Directive 2. Key impacts: (1) SCA -- we
 *    must implement Strong Customer Authentication (2-factor) for payments, which
 *    we handle via 3DS2 in the payment SDK. (2) Open Banking -- we can access
 *    bank account data with user consent via standardized APIs. (3) Transaction
 *    monitoring -- we must have real-time fraud detection. (4) Secure communication
 *    -- all API calls must use TLS, and bank-to-TPP communication requires mutual
 *    authentication (mTLS or equivalent).
 */


// =====================================================
// MAIN FUNCTION - DEMONSTRATIONS
// =====================================================

/**
 * Entry point that demonstrates key fintech security concepts.
 * Each section prints its output with clear headers.
 */
fun main() {
    println("╔═════════════════════════════════════════════════════════════════╗")
    println("║        FINTECH & PAYMENT SECURITY FOR ANDROID                 ║")
    println("║        Comprehensive Learning Reference                       ║")
    println("╚═════════════════════════════════════════════════════════════════╝")
    println()

    // --- Section 1: PCI DSS Tokenization ---
    demonstratePciTokenizationConcept()
    println()

    // --- Section 2: Payment SDK Simulation ---
    println("=== Payment SDK Flow (Simulated) ===")
    val token = "tok_${UUID.randomUUID().toString().take(16)}"
    println("  1. User entered card in Stripe PaymentSheet (SDK UI)")
    println("  2. Stripe SDK tokenized card: $token")
    println("  3. App sent token to backend")
    val result = simulateBackendCharge(token, 4999, "USD")
    println("  4. Backend charged via Stripe API: ${result.status}")
    println("  5. Order updated: Transaction ${result.transactionId}")
    println()

    // --- Section 3: 3D Secure ---
    demonstrate3DSConcept()
    println()

    // --- Section 4: Transaction Signing ---
    demonstrateTransactionSigning()
    println()

    // --- Section 5: HMAC Demonstration ---
    println("=== Encryption: HMAC-SHA256 ===")
    val message = "transfer|amount=100|to=acct_789"
    val hmacResult = demonstrateHmac(message, "my_secret_key_123")
    println("  Message:   $message")
    println("  HMAC-SHA256: $hmacResult")
    println()

    // --- Section 6: API Request Signing ---
    println("=== Secure Networking: API Request Signing ===")
    val apiSecret = "sk_live_fintech_secret_key"
    val requestBody = """{"amount":5000,"currency":"USD","recipient":"acct_12345"}"""

    val signedHeaders = signApiRequest(
        method = "POST",
        path = "/api/v1/transfers",
        body = requestBody,
        apiSecret = apiSecret
    )

    println("  Request: POST /api/v1/transfers")
    println("  Body: $requestBody")
    println("  Signed headers:")
    signedHeaders.forEach { (key, value) ->
        val displayValue = if (key == "X-Signature") "${value.take(30)}..." else value
        println("    $key: $displayValue")
    }

    // Verify the signature
    val isValid = verifyApiRequest(
        method = "POST",
        path = "/api/v1/transfers",
        body = requestBody,
        apiSecret = apiSecret,
        headers = signedHeaders
    )
    println("  Server verification: $isValid")

    // Verify tampered request fails
    val isTamperedValid = verifyApiRequest(
        method = "POST",
        path = "/api/v1/transfers",
        body = """{"amount":50000,"currency":"USD","recipient":"acct_hacker"}""",
        apiSecret = apiSecret,
        headers = signedHeaders
    )
    println("  Tampered request verification: $isTamperedValid (should be false)")
    println()

    // --- Section 7: Local Data Protection ---
    demonstrateMemorySafety()
    println()

    println("=== Safe Logging ===")
    safeLog("1234567890123456", "txn_abc123", 150.00)
    safeLog("9876543210", "txn_def456", 2500.00)
    println()

    // --- Section 8: Device Fingerprint ---
    println("=== Anti-Fraud: Device Fingerprint ===")
    val fingerprint = collectDeviceFingerprint()
    println("  OS:        ${fingerprint.osName} ${fingerprint.osVersion}")
    println("  Device:    ${fingerprint.deviceModel}")
    println("  Locale:    ${fingerprint.locale}")
    println("  Timezone:  ${fingerprint.timezone}")
    println("  Hash:      ${fingerprint.fingerprintHash}")
    println()

    // --- Summary ---
    println("╔═════════════════════════════════════════════════════════════════╗")
    println("║  KEY TAKEAWAYS                                                ║")
    println("╠═════════════════════════════════════════════════════════════════╣")
    println("║  1. NEVER handle raw card data - use payment SDK tokens       ║")
    println("║  2. Bind biometric auth to CryptoObject, not just callbacks   ║")
    println("║  3. Use Tink/AndroidX Security for encryption, not DIY       ║")
    println("║  4. Pin certificates (public key) + sign API requests         ║")
    println("║  5. Encrypt local storage: EncryptedPrefs + SQLCipher        ║")
    println("║  6. Defense in depth for fraud: device + behavior + server   ║")
    println("║  7. Know your regulations: PSD2, GDPR, KYC/AML              ║")
    println("║  8. Open Banking: OAuth + FAPI for secure bank API access    ║")
    println("║  9. Memory safety: CharArray for secrets, zero after use     ║")
    println("║ 10. Never log PII: mask accounts, never log tokens/cards    ║")
    println("╚═════════════════════════════════════════════════════════════════╝")
}
