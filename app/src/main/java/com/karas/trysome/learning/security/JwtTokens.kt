package com.karas.trysome.learning.security

// ============================================================================
//  JWT TOKENS  --  Authentication & Token Management for Android / Kotlin
// ============================================================================
//
//  WHY THIS MATTERS
//  ----------------
//  Almost every modern mobile app talks to a backend that protects its
//  endpoints with JWT-based authentication.  Understanding how tokens work,
//  how to store them safely, how to attach them to HTTP requests, and how to
//  handle expiration / refresh flows is essential knowledge for any Android
//  developer (and a very common interview topic).
//
//  WHAT YOU'LL LEARN
//  -----------------
//  1. What a JWT is and why it replaced server-side sessions
//  2. The three-part structure of a JWT (Header.Payload.Signature)
//  3. Access tokens vs refresh tokens -- the two-token dance
//  4. Secure token storage on Android (EncryptedSharedPreferences, KeyStore)
//  5. OkHttp Interceptor -- attaching Bearer tokens to every request
//  6. OkHttp Authenticator -- automatic token refresh on 401
//  7. Proactive vs reactive refresh strategies
//  8. Security best practices and common pitfalls
//  9. Summary cheat sheet and interview Q&A
//
//  PREREQUISITES / CROSS-REFERENCES
//  ---------------------------------
//  - OkHttp library (already a dependency in this project)
//  - CertificatePinning.kt -- transport-layer security (HTTPS + pinning)
//  - Base64 from java.util -- used to decode JWT payloads
//
// ============================================================================

import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.util.Base64
import java.util.concurrent.TimeUnit

// ============================================================================
//  SECTION 1:  What Is JWT & Why It Matters
// ============================================================================
//
//  JWT = JSON Web Token  (pronounced "jot")
//  Industry standard: RFC 7519
//
//  Before JWT -- the "session" approach:
//  ------------------------------------
//  Client logs in  -->  Server creates a session (stored in memory / DB)
//                  <--  Server sends back a session ID cookie
//  Client sends cookie with every request
//  Server looks up session in its store to validate
//
//  Problems:
//    - Server must maintain state for every logged-in user
//    - Hard to scale horizontally (session affinity, shared store)
//    - Cookies don't work well for mobile apps or cross-domain APIs
//
//  With JWT -- stateless authentication:
//  ------------------------------------
//  Client logs in  -->  Server creates a JWT (self-contained token)
//                  <--  Server sends the JWT back
//  Client sends JWT in "Authorization: Bearer <token>" header
//  Server validates the SIGNATURE -- no database lookup needed!
//
//  Where JWT is used:
//    - REST API authentication  (the most common case)
//    - Mobile apps (Android, iOS) talking to a backend
//    - Single Sign-On (SSO) across multiple services
//    - Microservice-to-microservice authentication
//
//  Key benefit: the token itself carries all the information the server
//  needs (user ID, roles, expiration) -- the server just verifies the
//  cryptographic signature.
//


// ============================================================================
//  SECTION 2:  JWT Structure
// ============================================================================
//
//  A JWT is a string made of THREE parts separated by dots:
//
//  +--------+   +----------+   +-----------+
//  | Header |   | Payload  |   | Signature |
//  +--------+   +----------+   +-----------+
//       |             |              |
//       v             v              v
//    Base64URL     Base64URL      Base64URL
//       |             |              |
//       +-------.-----+------.------+
//               |             |
//               v             v
//    eyJhbGciOiJI.eyJzdWIiOiIx.SflKxwRJSMeK
//
//  All three parts are Base64URL-encoded (NOT encrypted!).
//
//  -----------------------------------------------------------------------
//  PART 1: HEADER
//  -----------------------------------------------------------------------
//  {
//    "alg": "HS256",       // Algorithm: HMAC-SHA256
//    "typ": "JWT"          // Type: always "JWT"
//  }
//
//  Common algorithms:
//    HS256 -- HMAC with SHA-256 (symmetric, shared secret)
//    RS256 -- RSA with SHA-256  (asymmetric, public/private key pair)
//    ES256 -- ECDSA with SHA-256 (asymmetric, elliptic curve)
//
//  -----------------------------------------------------------------------
//  PART 2: PAYLOAD (Claims)
//  -----------------------------------------------------------------------
//  {
//    "sub": "user-123",          // Subject -- who this token is about
//    "iat": 1700000000,          // Issued At -- Unix timestamp
//    "exp": 1700003600,          // Expiration -- Unix timestamp (1hr later)
//    "iss": "api.example.com",   // Issuer -- who created this token
//    "aud": "mobile-app",        // Audience -- intended recipient
//    "role": "admin",            // Custom claim -- app-specific
//    "name": "Dmytro"            // Custom claim -- user info
//  }
//
//  Registered claims (defined by RFC 7519):
//    sub -- Subject (user identifier)
//    exp -- Expiration time (NumericDate)
//    iat -- Issued at (NumericDate)
//    iss -- Issuer (who created the token)
//    aud -- Audience (intended consumer)
//    nbf -- Not before (token invalid before this time)
//    jti -- JWT ID (unique identifier for the token)
//
//  Custom claims: you can add anything (roles, permissions, user data).
//  Keep it small -- the token travels with every request!
//
//  -----------------------------------------------------------------------
//  PART 3: SIGNATURE
//  -----------------------------------------------------------------------
//  For HS256:
//    HMAC-SHA256(
//      base64UrlEncode(header) + "." + base64UrlEncode(payload),
//      secret
//    )
//
//  The server that issues the token knows the secret.
//  Any server that knows the same secret can verify the signature.
//
//  -----------------------------------------------------------------------
//  FULL EXAMPLE (decoded):
//  -----------------------------------------------------------------------
//
//  Header (Base64URL decoded):
//    {"alg":"HS256","typ":"JWT"}
//
//  Payload (Base64URL decoded):
//    {"sub":"user-123","name":"Dmytro","role":"admin","iat":1700000000,"exp":1700003600}
//
//  Signature:
//    HMACSHA256(base64url(header) + "." + base64url(payload), "my-256-bit-secret")
//
//  IMPORTANT WARNING:
//  ------------------
//  JWT is NOT encrypted.  The payload is just Base64-encoded.
//  Anyone who intercepts the token can decode it and read every claim.
//  Never put secrets, passwords, or sensitive data in the payload.
//  Use HTTPS to protect the token in transit (see CertificatePinning.kt).
//


// ============================================================================
//  SECTION 3:  Access Token vs Refresh Token
// ============================================================================
//
//  Modern auth uses TWO tokens that work together:
//
//  +-------------------+---------------------------+
//  |                   | ACCESS TOKEN              |  REFRESH TOKEN            |
//  +-------------------+---------------------------+---------------------------+
//  | Purpose           | Authorize API requests    | Obtain new access token   |
//  | Lifetime          | Short: 15 min - 1 hour    | Long: days / weeks        |
//  | Sent with         | Every API request         | Only to /refresh endpoint |
//  | Contains          | User info, roles, exp     | Minimal (user ID, exp)    |
//  | If stolen         | Limited damage (expires   | Serious -- can generate   |
//  |                   |   quickly)                |   new access tokens       |
//  +-------------------+---------------------------+---------------------------+
//
//  WHY TWO TOKENS?
//  ---------------
//  If an access token is leaked (e.g., through a log or insecure storage),
//  the attacker can only use it for a short window (minutes).
//  The refresh token is only sent to one specific endpoint and is stored
//  more carefully.  This limits the attack surface.
//
//  TOKEN LIFECYCLE FLOW:
//  ---------------------
//
//  [Client]                              [Server]
//     |                                     |
//     |--- POST /login (email, password) -->|
//     |                                     |-- Validate credentials
//     |<-- { accessToken, refreshToken } ---|
//     |                                     |
//     |--- GET /api/data                    |
//     |    Authorization: Bearer <access>-->|
//     |                                     |-- Verify signature & exp
//     |<-- 200 OK { data }              ---|
//     |                                     |
//     |  ... time passes, access expires ...|
//     |                                     |
//     |--- GET /api/data                    |
//     |    Authorization: Bearer <expired>->|
//     |                                     |-- Signature OK but exp passed
//     |<-- 401 Unauthorized             ---|
//     |                                     |
//     |--- POST /auth/refresh               |
//     |    { refreshToken }             --->|
//     |                                     |-- Validate refresh token
//     |<-- { newAccessToken }           ---|
//     |                                     |
//     |--- GET /api/data (retry)            |
//     |    Authorization: Bearer <new>  --->|
//     |<-- 200 OK { data }              ---|
//
//  If the refresh token also expires, the user must log in again.
//


// ============================================================================
//  SECTION 4:  Token Storage on Android
// ============================================================================
//
//  WHERE TO STORE TOKENS -- from worst to best:
//
//  +-----+---------------------------------+----------+
//  | Rank| Method                          | Verdict  |
//  +-----+---------------------------------+----------+
//  |  X  | Plain SharedPreferences         | NEVER    |
//  |  X  | Plain SQLite / Room             | NEVER    |
//  |  X  | Plain file on disk              | NEVER    |
//  | OK  | EncryptedSharedPreferences      | GOOD     |
//  | OK  | DataStore + encryption          | GOOD     |
//  | *** | EncryptedSharedPrefs + KeyStore  | BEST     |
//  +-----+---------------------------------+----------+
//
//  Plain SharedPreferences are stored as XML in /data/data/<pkg>/
//  On rooted devices, anyone can read them.  That means your tokens
//  are fully exposed.
//
//  EncryptedSharedPreferences (from AndroidX Security library):
//  - Uses AES-256-SIV for keys and AES-256-GCM for values
//  - Keys are stored in Android KeyStore (hardware-backed on most devices)
//  - Drop-in replacement for regular SharedPreferences
//
//  ------------------------------------------------------------------
//  PSEUDO-CODE: Storing and retrieving tokens (Android-specific)
//  ------------------------------------------------------------------
//  NOTE: The code below is commented out because it requires Android
//  framework classes.  It is here for reference only.
//
//  // --- build.gradle dependency ---
//  // implementation "androidx.security:security-crypto:1.1.0-alpha06"
//
//  // --- Create encrypted prefs ---
//  // val masterKey = MasterKey.Builder(context)
//  //     .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
//  //     .build()
//  //
//  // val encryptedPrefs = EncryptedSharedPreferences.create(
//  //     context,
//  //     "auth_prefs",             // file name
//  //     masterKey,
//  //     EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
//  //     EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
//  // )
//  //
//  // // --- Save tokens ---
//  // fun saveTokens(access: String, refresh: String) {
//  //     encryptedPrefs.edit()
//  //         .putString("access_token", access)
//  //         .putString("refresh_token", refresh)
//  //         .apply()
//  // }
//  //
//  // // --- Read tokens ---
//  // fun getAccessToken(): String? =
//  //     encryptedPrefs.getString("access_token", null)
//  //
//  // fun getRefreshToken(): String? =
//  //     encryptedPrefs.getString("refresh_token", null)
//  //
//  // // --- Clear tokens on logout ---
//  // fun clearTokens() {
//  //     encryptedPrefs.edit().clear().apply()
//  // }
//
//  For this learning file we use a simple in-memory TokenStore so the code
//  compiles and runs outside of Android.

/**
 * Simple in-memory token storage for demonstration purposes.
 *
 * In a real Android app, replace this with EncryptedSharedPreferences
 * (see the pseudo-code in Section 4 comments above).
 */
class TokenStore {
    @Volatile
    private var accessToken: String? = null

    @Volatile
    private var refreshToken: String? = null

    fun saveTokens(access: String, refresh: String) {
        accessToken = access
        refreshToken = refresh
    }

    fun getAccessToken(): String? = accessToken

    fun getRefreshToken(): String? = refreshToken

    fun clearTokens() {
        accessToken = null
        refreshToken = null
    }

    fun hasTokens(): Boolean = accessToken != null && refreshToken != null
}


// ============================================================================
//  SECTION 5:  OkHttp Interceptor -- Attaching Bearer Token
// ============================================================================
//
//  OkHttp Interceptors sit in the request pipeline and can modify requests
//  or responses.  We use an APPLICATION interceptor to attach the
//  "Authorization: Bearer <token>" header to every outgoing request.
//
//  OkHttp Interceptor chain:
//
//  [Your Code]
//       |
//       v
//  +------------------------------+
//  | Application Interceptor #1   |  <-- We add token here
//  +------------------------------+
//       |
//       v
//  +------------------------------+
//  | Application Interceptor #2   |  <-- Logging, etc.
//  +------------------------------+
//       |
//       v
//  +------------------------------+
//  | OkHttp Core (retries, etc.)  |
//  +------------------------------+
//       |
//       v
//  +------------------------------+
//  | Network Interceptor          |  <-- Sees the actual wire request
//  +------------------------------+
//       |
//       v
//  [    Network / Server    ]
//
//  The interceptor receives a "chain" object.  You call chain.request()
//  to get the original request, modify it, then call chain.proceed(newReq)
//  to continue the chain.

/**
 * OkHttp Interceptor that attaches a Bearer token to every outgoing request.
 *
 * Endpoints that do not require authentication (login, register, public
 * endpoints) are skipped via [noAuthPaths].
 *
 * Usage:
 *   val client = OkHttpClient.Builder()
 *       .addInterceptor(AuthInterceptor(tokenStore))
 *       .build()
 *
 * @param tokenStore  The store from which to read the current access token.
 * @param noAuthPaths URL path segments that should NOT get a token attached.
 *                    For example: "/auth/login", "/auth/register".
 */
class AuthInterceptor(
    private val tokenStore: TokenStore,
    private val noAuthPaths: Set<String> = setOf("/auth/login", "/auth/register", "/public/")
) : Interceptor {

    /**
     * Called for every request that passes through this interceptor.
     *
     * 1. Check if the request URL matches a "no auth" path -- if so, skip.
     * 2. Read the access token from the store.
     * 3. If we have a token, clone the request and add the Authorization header.
     * 4. Proceed with the (possibly modified) request.
     */
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest: Request = chain.request()

        // --- Skip authentication for certain endpoints ---
        val requestPath = originalRequest.url.encodedPath
        val shouldSkipAuth = noAuthPaths.any { path -> requestPath.contains(path) }

        if (shouldSkipAuth) {
            // Proceed without adding the Authorization header
            return chain.proceed(originalRequest)
        }

        // --- Attach the Bearer token if available ---
        val token = tokenStore.getAccessToken()

        val newRequest = if (token != null) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $token")
                // .header() replaces any existing value for that header name
                // .addHeader() would add a second value -- usually NOT what you want
                .build()
        } else {
            // No token available -- proceed without auth (server will likely 401)
            originalRequest
        }

        return chain.proceed(newRequest)
    }
}


// ============================================================================
//  SECTION 6:  OkHttp Authenticator -- Automatic Token Refresh
// ============================================================================
//
//  The Authenticator interface is separate from Interceptor.
//  OkHttp calls it ONLY when the server responds with 401 Unauthorized.
//
//  Flow:
//
//  Request  -->  Server returns 401  -->  OkHttp calls Authenticator.authenticate()
//      |                                          |
//      |      You call /auth/refresh endpoint     |
//      |      Get new access token                |
//      |      Return a new Request with new token |
//      |                                          |
//      +----  OkHttp automatically retries  <-----+
//
//  THREAD-SAFETY CONCERN:
//  ----------------------
//  If 5 requests fail with 401 at the same time, OkHttp will call
//  authenticate() 5 times concurrently.  We do NOT want to hit the
//  refresh endpoint 5 times -- only the first one should refresh,
//  and the others should wait and use the new token.
//
//  Solution: use @Synchronized (or a lock) so only one thread refreshes
//  at a time.  After the first thread refreshes, the others see the new
//  token in the store and just retry with it.
//
//  PREVENTING INFINITE LOOPS:
//  --------------------------
//  If the refresh itself returns 401 (e.g., refresh token also expired),
//  OkHttp would call authenticate() again... forever.
//  We prevent this by:
//    1. Checking the response count (how many times we've retried).
//    2. Returning null from authenticate() to give up (triggers logout).

/**
 * OkHttp Authenticator that automatically refreshes the access token
 * when the server responds with 401 Unauthorized.
 *
 * Thread-safe: only one refresh request is made even if multiple 401s
 * arrive concurrently.
 *
 * Usage:
 *   val client = OkHttpClient.Builder()
 *       .authenticator(TokenAuthenticator(tokenStore, "https://api.example.com"))
 *       .build()
 *
 * @param tokenStore  Shared token storage (read/write access and refresh tokens).
 * @param baseUrl     Base URL for the auth API (e.g., "https://api.example.com").
 * @param maxRetries  Maximum number of refresh attempts before giving up.
 */
class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val baseUrl: String = "https://api.example.com",
    private val maxRetries: Int = 2
) : Authenticator {

    /**
     * Called by OkHttp when a 401 response is received.
     *
     * @param route    The route to the server (may be null).
     * @param response The 401 response from the server.
     * @return A new Request with updated credentials, or null to give up.
     */
    override fun authenticate(route: Route?, response: Response): Request? {
        // --- Guard: prevent infinite retry loops ---
        val retryCount = responseCount(response)
        if (retryCount >= maxRetries) {
            // Too many retries -- give up.  The app should navigate to login.
            // In a real app you might post an event to a shared Flow/LiveData
            // so the UI layer can react (e.g., redirect to LoginActivity).
            tokenStore.clearTokens()
            return null
        }

        // --- Synchronized refresh ---
        // Only one thread should perform the refresh.
        // Others wait and then read the updated token from the store.
        synchronized(this) {
            // Check if another thread already refreshed while we were waiting.
            val currentToken = tokenStore.getAccessToken()
            val requestToken = response.request.header("Authorization")
                ?.removePrefix("Bearer ")

            if (currentToken != null && currentToken != requestToken) {
                // Another thread already refreshed -- just use the new token.
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            // --- Perform the refresh ---
            val refreshToken = tokenStore.getRefreshToken() ?: run {
                // No refresh token available -- cannot refresh.
                tokenStore.clearTokens()
                return null
            }

            // In a real app, you would make an HTTP call here to the refresh
            // endpoint.  We simulate it for learning purposes.
            //
            // val refreshClient = OkHttpClient()  // plain client, no interceptors
            // val refreshRequest = Request.Builder()
            //     .url("$baseUrl/auth/refresh")
            //     .post(
            //         """{"refreshToken":"$refreshToken"}"""
            //             .toRequestBody("application/json".toMediaType())
            //     )
            //     .build()
            //
            // val refreshResponse = refreshClient.newCall(refreshRequest).execute()
            //
            // if (refreshResponse.isSuccessful) {
            //     val body = refreshResponse.body?.string()
            //     val newAccessToken = parseAccessTokenFromJson(body)
            //     tokenStore.saveTokens(newAccessToken, refreshToken)
            // } else {
            //     // Refresh failed -- clear tokens and force re-login
            //     tokenStore.clearTokens()
            //     return null
            // }

            // --- Simulated result (for demo) ---
            val simulatedNewAccessToken = "new-access-token-${System.currentTimeMillis()}"
            tokenStore.saveTokens(simulatedNewAccessToken, refreshToken)

            // --- Retry the original request with the new token ---
            return response.request.newBuilder()
                .header("Authorization", "Bearer $simulatedNewAccessToken")
                .build()
        }
    }

    /**
     * Count how many times this request has been attempted.
     *
     * OkHttp chains prior responses via [Response.priorResponse].
     * We walk the chain to count retries.
     */
    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}


// ============================================================================
//  SECTION 7:  Proactive vs Reactive Token Refresh
// ============================================================================
//
//  REACTIVE REFRESH (what we built in Section 6):
//  -----------------------------------------------
//  1. Client sends request with (possibly expired) access token
//  2. Server returns 401
//  3. Authenticator fires, refreshes the token
//  4. OkHttp retries the original request
//
//  Pros: Simple to implement
//  Cons: Extra round trip for every expiration event
//
//  PROACTIVE REFRESH (check BEFORE sending):
//  -------------------------------------------
//  1. Before sending, decode the JWT payload and read "exp"
//  2. If exp is within a buffer (e.g., 60 seconds from now), refresh first
//  3. Send the request with the fresh token
//
//  Pros: No wasted 401 round trip
//  Cons: Requires decoding the JWT on the client; clock skew issues
//
//  DECODING A JWT PAYLOAD (without verification):
//  -----------------------------------------------
//  Remember, the JWT payload is just Base64URL-encoded JSON.
//  We can decode it to read claims like "exp".
//  NOTE: This does NOT verify the signature -- only the server does that.
//  We're just reading metadata for our own scheduling purposes.

/**
 * Utility object for decoding JWT tokens on the client side.
 *
 * IMPORTANT: This does NOT verify the signature.  It only decodes the
 * Base64URL-encoded payload so we can read claims like "exp" and "sub".
 * Signature verification is the server's responsibility.
 */
object JwtDecoder {

    /**
     * Decode the payload (second part) of a JWT and return it as a raw
     * JSON string.
     *
     * @param jwt The full JWT string (header.payload.signature).
     * @return The decoded JSON payload, or null if the token is malformed.
     *
     * Example:
     *   Input:  "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyLTEyMyIsImV4cCI6OTk5OTk5OTk5OX0.xxxxx"
     *   Output: "{\"sub\":\"user-123\",\"exp\":9999999999}"
     */
    fun decodePayload(jwt: String): String? {
        val parts = jwt.split(".")
        if (parts.size != 3) return null  // Not a valid JWT structure

        return try {
            // JWT uses Base64URL encoding (no padding, URL-safe chars).
            // Java's Base64.getUrlDecoder() handles this.
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            String(payloadBytes, Charsets.UTF_8)
        } catch (e: IllegalArgumentException) {
            // Malformed Base64
            null
        }
    }

    /**
     * Extract the "exp" (expiration) claim from a JWT.
     *
     * Returns the expiration as a Unix timestamp (seconds since epoch),
     * or null if the token is malformed or has no "exp" claim.
     *
     * We parse manually to avoid pulling in a JSON library dependency
     * just for this learning file.  In a real app, use Gson / Moshi / kotlinx.serialization.
     */
    fun getExpiration(jwt: String): Long? {
        val payload = decodePayload(jwt) ?: return null
        // Simple regex extraction -- fragile but sufficient for learning.
        // In production, use a proper JSON parser.
        val regex = """"exp"\s*:\s*(\d+)""".toRegex()
        val match = regex.find(payload)
        return match?.groupValues?.get(1)?.toLongOrNull()
    }

    /**
     * Extract the "sub" (subject) claim from a JWT.
     */
    fun getSubject(jwt: String): String? {
        val payload = decodePayload(jwt) ?: return null
        val regex = """"sub"\s*:\s*"([^"]+)"""".toRegex()
        val match = regex.find(payload)
        return match?.groupValues?.get(1)
    }

    /**
     * Check whether a JWT has expired (or will expire within [bufferSeconds]).
     *
     * @param jwt            The JWT string.
     * @param bufferSeconds  Seconds before actual expiry to consider it "expired".
     *                       Default 60 = refresh if less than 1 minute remains.
     * @return true if the token is expired or about to expire; false otherwise.
     *         Returns true if the token cannot be decoded (fail-safe).
     */
    fun isExpiredOrExpiring(jwt: String, bufferSeconds: Long = 60): Boolean {
        val exp = getExpiration(jwt) ?: return true  // Can't read exp -> treat as expired
        val nowSeconds = System.currentTimeMillis() / 1000
        return nowSeconds >= (exp - bufferSeconds)
    }
}

/**
 * An OkHttp Interceptor that performs PROACTIVE token refresh.
 *
 * Before each request, it checks the access token's "exp" claim.
 * If the token is about to expire, it refreshes proactively -- avoiding
 * the wasted 401 round trip.
 *
 * This interceptor should be added BEFORE the [AuthInterceptor] in the
 * chain, or it can replace it entirely.
 *
 * @param tokenStore     Shared token storage.
 * @param bufferSeconds  How many seconds before expiry to trigger a proactive refresh.
 */
class ProactiveRefreshInterceptor(
    private val tokenStore: TokenStore,
    private val bufferSeconds: Long = 60
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val accessToken = tokenStore.getAccessToken()

        if (accessToken != null && JwtDecoder.isExpiredOrExpiring(accessToken, bufferSeconds)) {
            // Token is about to expire -- refresh proactively.
            // In a real app, call the refresh endpoint here (similar to
            // TokenAuthenticator but done BEFORE the request, not after 401).
            //
            // refreshTokenSynchronously()
            //
            println("    [ProactiveRefreshInterceptor] Token expiring soon -- would refresh proactively")
        }

        // Proceed with the request (AuthInterceptor will attach the token).
        return chain.proceed(chain.request())
    }
}


// ============================================================================
//  SECTION 8:  Security Best Practices
// ============================================================================
//
//  +----+---------------------------------------------+
//  | #  | Best Practice                               |
//  +----+---------------------------------------------+
//  | 1  | NEVER store tokens in plain text.            |
//  |    | Use EncryptedSharedPreferences or KeyStore.  |
//  +----+---------------------------------------------+
//  | 2  | Clear ALL tokens on logout.                  |
//  |    | accessToken = null, refreshToken = null,     |
//  |    | clear cookies, clear any cached user data.   |
//  +----+---------------------------------------------+
//  | 3  | NEVER log tokens, even in debug builds.      |
//  |    | Use OkHttp logging interceptor with          |
//  |    | Level.HEADERS but redact Authorization.      |
//  +----+---------------------------------------------+
//  | 4  | Use HTTPS for ALL requests.                  |
//  |    | Tokens sent over HTTP are visible to anyone  |
//  |    | on the network.  See CertificatePinning.kt.  |
//  +----+---------------------------------------------+
//  | 5  | Keep access token lifetime SHORT (15 min).   |
//  |    | The shorter the lifetime, the less damage    |
//  |    | a stolen token can do.                       |
//  +----+---------------------------------------------+
//  | 6  | Implement token revocation on the server.    |
//  |    | Options: blacklist, token versioning, or     |
//  |    | simply very short expiry + refresh flow.     |
//  +----+---------------------------------------------+
//  | 7  | Validate tokens on the server for EVERY      |
//  |    | request -- never trust the client.           |
//  +----+---------------------------------------------+
//  | 8  | Use certificate pinning alongside JWT.       |
//  |    | JWT secures identity; pinning secures the    |
//  |    | transport channel.  See CertificatePinning.kt|
//  +----+---------------------------------------------+
//  | 9  | Handle refresh failure gracefully.           |
//  |    | If refresh fails, redirect to login -- do    |
//  |    | NOT retry infinitely or crash.               |
//  +----+---------------------------------------------+
//  | 10 | Do NOT put sensitive data in JWT payload.    |
//  |    | Remember: JWT is NOT encrypted.  Anyone can  |
//  |    | decode the payload with Base64.              |
//  +----+---------------------------------------------+
//
//  REDACTING TOKENS IN LOGS:
//  -------------------------
//  If you use OkHttp's HttpLoggingInterceptor, configure it to redact
//  the Authorization header:
//
//    val loggingInterceptor = HttpLoggingInterceptor().apply {
//        level = HttpLoggingInterceptor.Level.HEADERS
//        redactHeader("Authorization")
//        redactHeader("Cookie")
//    }
//


// ============================================================================
//  SECTION 9:  Summary & Interview Tips
// ============================================================================
//
//  ASCII CHEAT SHEET:
//  ==================
//
//  +-------------------+----------------------------------------------------+
//  | Concept           | Key Point                                          |
//  +-------------------+----------------------------------------------------+
//  | JWT structure      | Header.Payload.Signature (3 Base64URL parts)      |
//  | Stateless auth     | Server verifies signature, no session store needed|
//  | Access token       | Short-lived, sent with every API request          |
//  | Refresh token      | Long-lived, used only to get new access token     |
//  | Storage (Android)  | EncryptedSharedPreferences + Android KeyStore     |
//  | OkHttp Interceptor | Adds Bearer token to outgoing requests            |
//  | OkHttp Authenticator| Auto-refreshes token on 401, then retries       |
//  | Proactive refresh  | Decode JWT exp claim, refresh before it expires   |
//  | Security           | HTTPS, short expiry, no logging, encrypted store  |
//  +-------------------+----------------------------------------------------+
//
//  INTERVIEW Q&A:
//  ==============
//
//  Q: What is a JWT and how does it work?
//  A: A JWT is a self-contained, digitally-signed token with three Base64URL-
//     encoded parts: header (algorithm), payload (claims like user ID and
//     expiration), and signature.  The server creates it on login and the
//     client sends it with every request.  The server verifies the signature
//     without needing a session store -- that's what makes it "stateless."
//
//  Q: Why use two tokens (access + refresh) instead of one long-lived token?
//  A: A single long-lived token is a big security risk -- if stolen, the
//     attacker has access for a long time.  With two tokens: the access token
//     is short-lived (15 min) so a leak causes limited damage, and the
//     refresh token is only sent to one endpoint and stored securely.  It's
//     the principle of least exposure.
//
//  Q: How do you attach JWT to requests in Android?
//  A: Use an OkHttp Interceptor.  Implement the Interceptor interface, read
//     the token from secure storage, and add it as an "Authorization: Bearer"
//     header.  Skip auth for endpoints like login/register.
//
//  Q: What happens when the access token expires?
//  A: The server returns 401.  On Android, the OkHttp Authenticator interface
//     handles this automatically -- it calls the refresh endpoint, gets a new
//     access token, and retries the original request.  For multiple concurrent
//     401s, synchronize the refresh so only one call is made.
//
//  Q: Is JWT encrypted?
//  A: No!  JWT is signed, not encrypted.  The payload is Base64-encoded,
//     which anyone can decode.  Never put passwords or sensitive data in the
//     payload.  Always use HTTPS to protect the token in transit.
//
//  Q: How do you store tokens securely on Android?
//  A: EncryptedSharedPreferences from AndroidX Security.  It uses AES-256
//     encryption with keys stored in Android KeyStore.  Never use plain
//     SharedPreferences, SQLite, or files -- they are readable on rooted devices.
//
//  Q: What is proactive token refresh?
//  A: Instead of waiting for a 401 (reactive), you decode the JWT's "exp"
//     claim before each request.  If the token will expire soon (e.g., within
//     60 seconds), you refresh it first.  This saves one wasted round trip
//     but adds complexity (clock skew, decoding logic).
//
//  Q: How do you prevent infinite token refresh loops?
//  A: Count the retries by walking the OkHttp response chain
//     (response.priorResponse).  After a max number of retries (usually 2),
//     return null from authenticate() to stop retrying and force re-login.
//
//  Q: How is JWT different from OAuth?
//  A: JWT is a token FORMAT (how the token is structured).  OAuth 2.0 is an
//     AUTHORIZATION FRAMEWORK (how tokens are obtained).  OAuth often USES
//     JWTs as the token format, but they are different layers.  OAuth defines
//     flows (authorization code, client credentials, etc.); JWT defines the
//     token structure.
//


// ============================================================================
//  MAIN -- Demonstration
// ============================================================================

/**
 * Entry point that demonstrates:
 *  1. Decoding a JWT payload (Base64URL)
 *  2. Reading claims (sub, exp)
 *  3. Checking expiration
 *  4. Building an OkHttpClient with Interceptor + Authenticator
 *  5. Showing how the pieces fit together
 */
fun main() {
    println("=".repeat(70))
    println("  JWT TOKENS -- Demonstration")
    println("=".repeat(70))

    // ------------------------------------------------------------------
    // Demo 1: Decode a JWT
    // ------------------------------------------------------------------
    println("\n--- Demo 1: Decoding a JWT ---\n")

    // This is a real JWT structure (but with a fake signature).
    // Header:  {"alg":"HS256","typ":"JWT"}
    // Payload: {"sub":"user-123","name":"Dmytro","role":"admin","iat":1700000000,"exp":9999999999}
    val sampleJwt = buildSampleJwt(
        subject = "user-123",
        name = "Dmytro",
        role = "admin",
        issuedAt = 1700000000L,
        expiration = 9999999999L  // Far future so it won't be "expired"
    )

    println("Full JWT (truncated for display):")
    println("  ${sampleJwt.take(80)}...")
    println()

    val decodedPayload = JwtDecoder.decodePayload(sampleJwt)
    println("Decoded payload:")
    println("  $decodedPayload")
    println()

    val subject = JwtDecoder.getSubject(sampleJwt)
    val expiration = JwtDecoder.getExpiration(sampleJwt)
    println("Subject (sub): $subject")
    println("Expiration (exp): $expiration")
    println("Is expired or expiring? ${JwtDecoder.isExpiredOrExpiring(sampleJwt)}")

    // ------------------------------------------------------------------
    // Demo 2: Check an expired token
    // ------------------------------------------------------------------
    println("\n--- Demo 2: Expired Token ---\n")

    val expiredJwt = buildSampleJwt(
        subject = "user-456",
        name = "Expired User",
        role = "viewer",
        issuedAt = 1600000000L,
        expiration = 1600003600L  // Already in the past
    )

    println("Expired token payload: ${JwtDecoder.decodePayload(expiredJwt)}")
    println("Is expired or expiring? ${JwtDecoder.isExpiredOrExpiring(expiredJwt)}")

    // ------------------------------------------------------------------
    // Demo 3: TokenStore
    // ------------------------------------------------------------------
    println("\n--- Demo 3: Token Store ---\n")

    val tokenStore = TokenStore()
    println("Has tokens initially: ${tokenStore.hasTokens()}")

    tokenStore.saveTokens(
        access = sampleJwt,
        refresh = "refresh-token-abc-123"
    )
    println("After saving -- has tokens: ${tokenStore.hasTokens()}")
    println("Access token (first 40 chars): ${tokenStore.getAccessToken()?.take(40)}...")
    println("Refresh token: ${tokenStore.getRefreshToken()}")

    // ------------------------------------------------------------------
    // Demo 4: Build OkHttpClient with Interceptor + Authenticator
    // ------------------------------------------------------------------
    println("\n--- Demo 4: OkHttpClient Configuration ---\n")

    val authInterceptor = AuthInterceptor(
        tokenStore = tokenStore,
        noAuthPaths = setOf("/auth/login", "/auth/register", "/public/")
    )

    val tokenAuthenticator = TokenAuthenticator(
        tokenStore = tokenStore,
        baseUrl = "https://api.example.com",
        maxRetries = 2
    )

    val proactiveRefreshInterceptor = ProactiveRefreshInterceptor(
        tokenStore = tokenStore,
        bufferSeconds = 120  // Refresh 2 minutes before expiry
    )

    val client: OkHttpClient = OkHttpClient.Builder()
        // Order matters!  Proactive refresh should come first so it can
        // refresh before AuthInterceptor reads the token.
        .addInterceptor(proactiveRefreshInterceptor)
        .addInterceptor(authInterceptor)
        // Authenticator handles 401 responses (reactive refresh)
        .authenticator(tokenAuthenticator)
        // Timeouts
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    println("OkHttpClient built successfully with:")
    println("  - ProactiveRefreshInterceptor (checks exp before each request)")
    println("  - AuthInterceptor (adds Bearer token header)")
    println("  - TokenAuthenticator (handles 401 with refresh)")
    println("  - Interceptor count: ${client.interceptors.size}")
    println("  - Connect timeout: ${client.connectTimeoutMillis}ms")

    // ------------------------------------------------------------------
    // Demo 5: Show what a request would look like
    // ------------------------------------------------------------------
    println("\n--- Demo 5: Building a Sample Request ---\n")

    val sampleRequest = Request.Builder()
        .url("https://api.example.com/users/me")
        .get()
        .header("Authorization", "Bearer ${tokenStore.getAccessToken()}")
        .build()

    println("Sample request:")
    println("  Method: ${sampleRequest.method}")
    println("  URL:    ${sampleRequest.url}")
    println("  Auth header present: ${sampleRequest.header("Authorization") != null}")
    println("  Auth header (first 50 chars): ${sampleRequest.header("Authorization")?.take(50)}...")

    // ------------------------------------------------------------------
    // Demo 6: Logout -- clear tokens
    // ------------------------------------------------------------------
    println("\n--- Demo 6: Logout (Clear Tokens) ---\n")

    println("Before logout -- has tokens: ${tokenStore.hasTokens()}")
    tokenStore.clearTokens()
    println("After logout  -- has tokens: ${tokenStore.hasTokens()}")
    println("Access token:  ${tokenStore.getAccessToken()}")
    println("Refresh token: ${tokenStore.getRefreshToken()}")

    // ------------------------------------------------------------------
    // Summary
    // ------------------------------------------------------------------
    println("\n" + "=".repeat(70))
    println("  SUMMARY")
    println("=".repeat(70))
    println("""
    1. JWT = Header.Payload.Signature (Base64URL, NOT encrypted)
    2. Access token (short-lived) + Refresh token (long-lived)
    3. Store tokens in EncryptedSharedPreferences (Android)
    4. OkHttp Interceptor attaches "Authorization: Bearer" header
    5. OkHttp Authenticator handles 401 -> refresh -> retry
    6. Proactive refresh avoids the wasted 401 round trip
    7. Synchronize refresh calls to prevent duplicate refresh requests
    8. Always use HTTPS, never log tokens, clear on logout
    """.trimIndent())
    println("=".repeat(70))
}


// ============================================================================
//  Helper: Build a sample JWT (for demonstration only)
// ============================================================================
//
//  This creates a syntactically valid JWT (three Base64URL parts)
//  but with a dummy signature.  It is NOT cryptographically valid --
//  it is only used so we can demonstrate decoding the payload.

/**
 * Build a sample JWT with the given claims.
 * The signature is a placeholder ("demo-signature") -- NOT cryptographically valid.
 */
private fun buildSampleJwt(
    subject: String,
    name: String,
    role: String,
    issuedAt: Long,
    expiration: Long
): String {
    val header = """{"alg":"HS256","typ":"JWT"}"""
    val payload = """{"sub":"$subject","name":"$name","role":"$role","iat":$issuedAt,"exp":$expiration}"""

    val encoder = Base64.getUrlEncoder().withoutPadding()
    val encodedHeader = encoder.encodeToString(header.toByteArray(Charsets.UTF_8))
    val encodedPayload = encoder.encodeToString(payload.toByteArray(Charsets.UTF_8))
    val fakeSignature = encoder.encodeToString("demo-signature-not-real".toByteArray(Charsets.UTF_8))

    return "$encodedHeader.$encodedPayload.$fakeSignature"
}
