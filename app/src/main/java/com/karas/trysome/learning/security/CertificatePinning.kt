package com.karas.trysome.learning.security

import okhttp3.CertificatePinner
import okhttp3.OkHttpClient

/**
 * =====================================================
 * CERTIFICATE PINNING IN ANDROID
 * =====================================================
 *
 * WHY THIS MATTERS:
 * Certificate pinning is a critical security technique that protects your app's
 * network communication from Man-in-the-Middle (MITM) attacks. Without it, an
 * attacker with a rogue CA certificate can intercept all HTTPS traffic between
 * your app and server — including passwords, tokens, and personal data.
 * Banking apps, fintech, healthcare, and any app handling sensitive data MUST
 * implement certificate pinning.
 *
 * WHAT YOU'LL LEARN:
 * - What certificate pinning is and why default HTTPS is not enough
 * - How TLS/HTTPS works at a high level (certificate chains)
 * - How to implement pinning with OkHttp's CertificatePinner
 * - How to obtain pin hashes (SHA-256) from certificates
 * - Android's declarative Network Security Config (XML approach)
 * - Pin rotation strategies to avoid locking users out
 * - What happens when pins don't match (fail-secure behavior)
 * - Common mistakes and how to avoid them
 *
 * OVERVIEW DIAGRAM — Where pinning fits:
 *
 *   Your App                    Attacker (MITM)                Your Server
 *   --------                    ---------------                -----------
 *       |                             |                             |
 *       |--- HTTPS request ---------->|                             |
 *       |                             |--- Forwards to server ----->|
 *       |                             |<-- Server responds ---------|
 *       |<-- Returns response --------|                             |
 *       |    (using FAKE cert)        |                             |
 *       |                             |                             |
 *   WITHOUT PINNING: App trusts the fake cert because it was signed
 *   by a CA the device trusts. Attacker reads/modifies all traffic.
 *
 *   WITH PINNING: App checks if the certificate's public key hash
 *   matches the expected pin. Fake cert does NOT match -> connection
 *   is REJECTED. No data is ever sent to the attacker.
 */

// =====================================================
// 1. WHAT IS CERTIFICATE PINNING & WHY IT MATTERS
// =====================================================

/**
 * MITM (Man-in-the-Middle) Attack — Simplified:
 *
 * 1. Attacker intercepts network traffic (e.g., on public WiFi)
 * 2. Attacker presents their OWN certificate to your app
 * 3. If that certificate is signed by ANY trusted CA on the device,
 *    your app happily accepts it — it looks "valid"
 * 4. Attacker decrypts your request, reads/modifies it, then
 *    forwards it to the real server using the REAL certificate
 *
 * How can an attacker get a trusted certificate?
 * - Compromised Certificate Authority (has happened: DigiNotar, 2011)
 * - Corporate/government devices with pre-installed root CA certs
 * - User installs a malicious root CA (social engineering)
 * - Debugging tools (Charles Proxy, Fiddler) install their own CA
 *
 * WITHOUT PINNING:
 *   App trusts ANY certificate signed by ANY of the ~150+ root CAs
 *   installed on the device. This is a huge attack surface.
 *
 * WITH PINNING:
 *   App only trusts certificates whose public key hash matches a
 *   specific, pre-configured value. Even if an attacker has a
 *   "valid" certificate from a real CA, it won't match the pin.
 *
 * WHEN TO USE CERTIFICATE PINNING:
 * - Banking and financial apps (mandatory in many regulations)
 * - Healthcare apps handling patient data (HIPAA)
 * - Any app transmitting passwords, tokens, or PII
 * - Apps communicating with your own backend (you control the certs)
 *
 * WHEN NOT TO USE:
 * - Apps that connect to many arbitrary third-party servers
 *   (you can't pin what you don't control)
 * - Simple content apps with no sensitive data
 */
fun demonstrateWhyPinningMatters() {
    println("=== Why Certificate Pinning Matters ===")
    println()
    println("Without pinning:")
    println("  App trusts ~150+ root CAs on the device")
    println("  ANY certificate signed by ANY CA is accepted")
    println("  Attacker with a rogue CA cert can intercept everything")
    println()
    println("With pinning:")
    println("  App only trusts certificates matching specific SHA-256 hashes")
    println("  Rogue certificates are rejected even if 'valid' by CA chain")
    println("  MITM attack fails — no data is sent")
    println()
    println("Use cases: banking, fintech, healthcare, auth flows, any PII")
}

// =====================================================
// 2. HOW HTTPS/TLS WORKS (SIMPLIFIED)
// =====================================================

/**
 * TLS HANDSHAKE — Simplified:
 *
 *   Client (App)                              Server
 *       |                                        |
 *       |--- ClientHello ----------------------->|
 *       |    (supported TLS versions, ciphers)   |
 *       |                                        |
 *       |<-- ServerHello + Certificate ----------|
 *       |    (server's certificate chain)        |
 *       |                                        |
 *       |    [Client VERIFIES certificate]       |
 *       |    1. Is it signed by a trusted CA?    |
 *       |    2. Is the hostname correct?         |
 *       |    3. Is it expired?                   |
 *       |    4. *** PINNING CHECK HERE ***       |
 *       |       Does the public key hash match   |
 *       |       our pre-configured pin(s)?       |
 *       |                                        |
 *       |--- Key Exchange ---------------------->|
 *       |    (generate shared session key)       |
 *       |                                        |
 *       |<======= Encrypted Communication =====>|
 *
 *
 * CERTIFICATE CHAIN:
 *
 *   +-------------------+
 *   |   Root CA Cert    |  <-- Pre-installed on device (self-signed)
 *   | (e.g., DigiCert)  |      Longest lived (~20-30 years)
 *   +-------------------+
 *            |
 *            | signs
 *            v
 *   +-------------------+
 *   | Intermediate CA   |  <-- Signed by Root CA
 *   |   Certificate     |      Medium lived (~5-10 years)
 *   +-------------------+      *** RECOMMENDED PIN TARGET ***
 *            |
 *            | signs
 *            v
 *   +-------------------+
 *   |   Leaf (Server)   |  <-- Your server's certificate
 *   |   Certificate     |      Short lived (~1-2 years)
 *   +-------------------+      Changes on every renewal!
 *
 *
 * WHAT YOU'RE PINNING:
 *   You pin the SHA-256 hash of the certificate's Subject Public Key Info (SPKI).
 *   This is NOT the full certificate — it's just the public key portion.
 *   Format: "sha256/Base64EncodedHash="
 *
 * WHY PIN INTERMEDIATE CA (RECOMMENDED):
 * - Leaf cert changes every 1-2 years on renewal -> pins would break
 * - Root CA is too broad — many unrelated certs share the same root
 * - Intermediate CA is the sweet spot: stable enough, specific enough
 * - If you renew your leaf cert with the same CA, the intermediate stays the same
 */
fun demonstrateTlsConcepts() {
    println("=== TLS Certificate Chain ===")
    println()
    println("Certificate chain (top to bottom):")
    println("  Root CA (self-signed, pre-installed on device)")
    println("    -> Intermediate CA (signed by root, 5-10 year lifespan)")
    println("      -> Leaf/Server cert (signed by intermediate, 1-2 year lifespan)")
    println()
    println("What we pin: SHA-256 hash of the public key (SPKI)")
    println("Best target: Intermediate CA certificate")
    println("  - Stable across leaf cert renewals")
    println("  - More specific than root CA")
    println("  - Changes only if you switch CA providers")
}

// =====================================================
// 3. OKHTTP CERTIFICATEPINNER
// =====================================================

/**
 * OkHttp provides CertificatePinner — the standard way to implement
 * certificate pinning in Android.
 *
 * API:
 *   CertificatePinner.Builder()
 *       .add("hostname.com", "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
 *       .add("hostname.com", "sha256/BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=")
 *       .build()
 *
 * KEY POINTS:
 * - Each .add() call associates pin(s) with a hostname pattern
 * - You can (and SHOULD) add multiple pins per hostname for rotation
 * - Pin format: "sha256/<base64-encoded-hash>"
 * - Hostname supports wildcards: "*.example.com" matches subdomains
 *   but NOT "example.com" itself
 * - If ANY pin matches ANY certificate in the chain, the connection succeeds
 * - If NO pins match, the connection fails with SSLPeerUnverifiedException
 */
fun demonstrateBasicPinning(): OkHttpClient {
    println("=== OkHttp CertificatePinner — Basic Setup ===")

    // Step 1: Build the CertificatePinner with your pin hashes
    // These are example hashes — replace with your real server's pins!
    val certificatePinner = CertificatePinner.Builder()
        // Primary pin (current intermediate CA)
        .add(
            "api.mybank.com",
            "sha256/YLh1dUR9y6Kja30RrAn7JKnbQG/uEtLMkBgFF2Fuihg="
        )
        // Backup pin (next intermediate CA or pre-generated backup)
        .add(
            "api.mybank.com",
            "sha256/sRHdihwgkaib1P1gN7akSWkGl2xyGrGMvDhEPhGQL9E="
        )
        .build()

    // Step 2: Attach the pinner to your OkHttpClient
    val client = OkHttpClient.Builder()
        .certificatePinner(certificatePinner)
        .build()

    println("CertificatePinner configured for: api.mybank.com")
    println("Number of pins: 2 (primary + backup)")
    println("Client is ready — connections to api.mybank.com will be pinned")

    return client
}

/**
 * WILDCARD PATTERNS:
 * - "*.example.com" matches "api.example.com", "www.example.com"
 *   but does NOT match "example.com" (no subdomain)
 *   and does NOT match "deep.sub.example.com" (only one level)
 * - "**.example.com" is NOT supported by OkHttp
 * - To pin both "example.com" and "*.example.com", add two entries
 */
fun demonstrateWildcardPinning(): OkHttpClient {
    println("=== Wildcard Pinning ===")

    val pin = "sha256/YLh1dUR9y6Kja30RrAn7JKnbQG/uEtLMkBgFF2Fuihg="
    val backupPin = "sha256/sRHdihwgkaib1P1gN7akSWkGl2xyGrGMvDhEPhGQL9E="

    val certificatePinner = CertificatePinner.Builder()
        // Pin the base domain
        .add("example.com", pin, backupPin)
        // Pin all subdomains (one level deep)
        .add("*.example.com", pin, backupPin)
        .build()

    val client = OkHttpClient.Builder()
        .certificatePinner(certificatePinner)
        .build()

    println("Pinned: example.com AND *.example.com")
    println("Matches: api.example.com, www.example.com")
    println("Does NOT match: deep.sub.example.com")

    return client
}

// =====================================================
// 4. GETTING PIN HASHES
// =====================================================

/**
 * You need the SHA-256 hash of the certificate's public key (SPKI).
 * There are several ways to obtain it:
 *
 * METHOD 1: From the certificate file using openssl
 * -------------------------------------------------
 * Run this in your terminal:
 *
 *   # For a PEM certificate file:
 *   openssl x509 -in certificate.pem -pubkey -noout | \
 *       openssl pkey -pubin -outform der | \
 *       openssl dgst -sha256 -binary | \
 *       openssl enc -base64
 *
 *   # To get the certificate from a live server:
 *   openssl s_client -connect api.example.com:443 -servername api.example.com \
 *       </dev/null 2>/dev/null | \
 *       openssl x509 -pubkey -noout | \
 *       openssl pkey -pubin -outform der | \
 *       openssl dgst -sha256 -binary | \
 *       openssl enc -base64
 *
 *   # To see the FULL certificate chain (and get intermediate CA cert):
 *   openssl s_client -showcerts -connect api.example.com:443 \
 *       -servername api.example.com </dev/null 2>/dev/null
 *
 *   Then extract the intermediate certificate block and run the hash command on it.
 *
 *
 * METHOD 2: Let OkHttp tell you the pins on first connection
 * ----------------------------------------------------------
 * Use a "wrong" pin, and OkHttp will log the ACTUAL pins in the error message.
 * This is great for development — NOT for production!
 *
 *
 * METHOD 3: From the browser certificate viewer
 * -----------------------------------------------
 * 1. Open https://api.example.com in Chrome/Firefox
 * 2. Click the lock icon -> "Connection is secure" -> "Certificate is valid"
 * 3. Go to the "Details" tab
 * 4. Select the Intermediate CA certificate in the chain
 * 5. Find "Subject Public Key Info" -> export -> run through openssl
 *
 * Or use an online tool like https://www.ssllabs.com/ssltest/
 * It shows the full certificate chain with fingerprints.
 */
fun demonstrateGettingPinHashes() {
    println("=== Getting Pin Hashes ===")
    println()
    println("Method 1: openssl command (most reliable)")
    println("  openssl x509 -in cert.pem -pubkey -noout | \\")
    println("      openssl pkey -pubin -outform der | \\")
    println("      openssl dgst -sha256 -binary | \\")
    println("      openssl enc -base64")
    println()
    println("Method 2: Use a wrong pin and OkHttp logs the real ones")
    demonstrateLoggingPins()
    println()
    println("Method 3: Browser certificate viewer -> export -> openssl")
}

/**
 * TRICK: Use a deliberately wrong pin to make OkHttp print the
 * actual certificate pins in the exception message.
 *
 * The error will look like:
 *   Certificate pinning failure!
 *   Peer certificate chain:
 *     sha256/actualHashOfLeafCert=: CN=api.example.com
 *     sha256/actualHashOfIntermediateCA=: CN=DigiCert SHA2 Extended Validation Server CA
 *     sha256/actualHashOfRootCA=: CN=DigiCert High Assurance EV Root CA
 *   Pinned certificates for api.example.com:
 *     sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=
 *
 * Copy the hash from "Peer certificate chain" for the certificate
 * level you want to pin (usually the intermediate).
 */
fun demonstrateLoggingPins(): OkHttpClient {
    // Use a fake pin to trigger the error that reveals actual pins
    val discoveryPinner = CertificatePinner.Builder()
        .add(
            "api.example.com",
            // Intentionally wrong pin — forces OkHttp to show real pins in the error
            "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=="
        )
        .build()

    val client = OkHttpClient.Builder()
        .certificatePinner(discoveryPinner)
        .build()

    println("  Pin discovery client configured with a FAKE pin.")
    println("  When a request is made, the SSLPeerUnverifiedException")
    println("  will contain the ACTUAL pin hashes of the server's")
    println("  certificate chain. Use those hashes in your real config.")
    println()
    println("  Example exception output:")
    println("    sha256/RealHash1=: CN=api.example.com")
    println("    sha256/RealHash2=: CN=DigiCert Intermediate CA")
    println("    sha256/RealHash3=: CN=DigiCert Root CA")

    return client
}

// =====================================================
// 5. ANDROID NETWORK SECURITY CONFIG (XML APPROACH)
// =====================================================

/**
 * Android provides a DECLARATIVE way to configure certificate pinning
 * via XML — no code changes needed. This is the recommended approach
 * for Android-specific apps (as opposed to pure Kotlin/JVM).
 *
 * STEP 1: Create res/xml/network_security_config.xml
 * ---------------------------------------------------
 *
 *   <?xml version="1.0" encoding="utf-8"?>
 *   <network-security-config>
 *
 *       <!-- Pin configuration for your API -->
 *       <domain-config>
 *           <domain includeSubdomains="true">api.mybank.com</domain>
 *
 *           <pin-set expiration="2025-06-01">
 *               <!-- Primary pin (intermediate CA) -->
 *               <pin digest="SHA-256">YLh1dUR9y6Kja30RrAn7JKnbQG/uEtLMkBgFF2Fuihg=</pin>
 *
 *               <!-- Backup pin (ALWAYS have a backup!) -->
 *               <pin digest="SHA-256">sRHdihwgkaib1P1gN7akSWkGl2xyGrGMvDhEPhGQL9E=</pin>
 *           </pin-set>
 *       </domain-config>
 *
 *       <!-- Debug overrides: trust user-installed CAs (for Charles Proxy, etc.) -->
 *       <debug-overrides>
 *           <trust-anchors>
 *               <certificates src="user" />
 *           </trust-anchors>
 *       </debug-overrides>
 *
 *   </network-security-config>
 *
 *
 * STEP 2: Reference from AndroidManifest.xml
 * -------------------------------------------
 *
 *   <application
 *       android:networkSecurityConfig="@xml/network_security_config"
 *       ... >
 *
 *
 * ADVANTAGES OF XML APPROACH:
 * - No code changes needed — purely declarative
 * - Built-in expiration support via `expiration` attribute on <pin-set>
 *   After expiration, pinning is silently disabled (prevents lockout)
 * - <debug-overrides> lets you bypass pinning in debug builds automatically
 * - Works with ALL HTTP clients (not just OkHttp)
 * - Google Play may flag apps without backup pins — XML approach makes this clear
 *
 * DISADVANTAGES:
 * - Android only (not available for pure Kotlin/JVM or KMM shared code)
 * - Less flexible than programmatic approach (can't change at runtime)
 * - Limited to SHA-256 digest
 */
fun demonstrateNetworkSecurityConfig() {
    println("=== Android Network Security Config (XML) ===")
    println()
    println("File: res/xml/network_security_config.xml")
    println()
    println("Key elements:")
    println("  <domain-config>       — scopes pins to specific domains")
    println("  <domain>              — the hostname (includeSubdomains attribute)")
    println("  <pin-set>             — container for pins (has expiration attribute)")
    println("  <pin digest='SHA-256'>— the actual pin hash (base64)")
    println("  <debug-overrides>     — trust user CAs in debug builds")
    println()
    println("Reference in AndroidManifest.xml:")
    println("  android:networkSecurityConfig=\"@xml/network_security_config\"")
    println()
    println("Advantage: expiration attribute auto-disables pinning after a date,")
    println("  preventing permanent lockout if you fail to rotate pins in time.")
}

// =====================================================
// 6. PIN ROTATION STRATEGY
// =====================================================

/**
 * Pin rotation is CRITICAL. If your pins expire or the CA changes and
 * you have no backup pin, ALL your users are locked out of the app
 * until they update. This is a P0 incident.
 *
 * GOLDEN RULES:
 *
 * 1. ALWAYS pin at least 2 keys: primary + backup
 *    - Primary: current intermediate CA's public key hash
 *    - Backup: a pre-generated key pair's public key hash (or a different CA)
 *
 * 2. Pin the INTERMEDIATE CA, not the leaf certificate
 *    - Leaf cert changes on every renewal (every 1-2 years)
 *    - Intermediate CA stays the same unless you switch CA providers
 *
 * 3. Pre-generate a backup key pair and pin its public key hash
 *    - Generate an RSA/ECDSA key pair, store private key securely
 *    - Pin the public key hash in your app as the backup
 *    - If primary CA is compromised, issue new cert with backup key
 *
 * 4. Set pin expiration for emergency recovery
 *    - XML approach: <pin-set expiration="2025-12-31">
 *    - After expiration, pinning is disabled (app falls back to normal CA validation)
 *    - This is your emergency escape hatch
 *
 *
 * ROTATION FLOW:
 *
 *   Timeline:
 *   --------+------------------+-----------------+----------->
 *           |                  |                 |
 *      App v1.0          App v1.1           App v1.2
 *      Pins: A, B        Pins: B, C         Pins: C, D
 *      (A=current,        (B=now current,    (C=now current,
 *       B=backup)          C=new backup)      D=new backup)
 *
 *
 *   Step-by-step:
 *   1. App v1.0 ships with Pin A (primary) and Pin B (backup)
 *   2. Before certificate renewal, generate new backup Pin C
 *   3. App v1.1 ships with Pin B (now primary) and Pin C (backup)
 *   4. Renew server certificate — now uses the key matching Pin B
 *   5. Old app v1.0 still works because it has Pin B as backup
 *   6. Repeat: App v1.2 ships with Pin C + Pin D
 *
 *   KEY INSIGHT: There is always an overlap period where both the
 *   old and new app versions work, because each version has the
 *   "next" pin as its backup.
 */
fun demonstratePinRotation(): OkHttpClient {
    println("=== Pin Rotation Strategy ===")

    // Simulating a well-planned pin rotation setup
    val currentIntermediatePin = "sha256/YLh1dUR9y6Kja30RrAn7JKnbQG/uEtLMkBgFF2Fuihg="
    val backupIntermediatePin = "sha256/sRHdihwgkaib1P1gN7akSWkGl2xyGrGMvDhEPhGQL9E="

    val certificatePinner = CertificatePinner.Builder()
        // Primary: current intermediate CA public key hash
        .add("api.mybank.com", currentIntermediatePin)
        // Backup: next CA or pre-generated backup key hash
        .add("api.mybank.com", backupIntermediatePin)
        .build()

    val client = OkHttpClient.Builder()
        .certificatePinner(certificatePinner)
        .build()

    println("Primary pin:  $currentIntermediatePin")
    println("Backup pin:   $backupIntermediatePin")
    println()
    println("Rotation rules:")
    println("  1. ALWAYS have at least 2 pins (primary + backup)")
    println("  2. Pin intermediate CA, not leaf cert")
    println("  3. Before renewal, ship app update with new backup pin")
    println("  4. After renewal, old apps still work via the backup pin")
    println("  5. Set expiration dates as an emergency escape hatch")

    return client
}

// =====================================================
// 7. WHAT HAPPENS WHEN PINS DON'T MATCH
// =====================================================

/**
 * When certificate pinning fails:
 *
 * 1. OkHttp throws javax.net.ssl.SSLPeerUnverifiedException
 * 2. NO data is sent to the server (fail-secure)
 * 3. The error message contains the actual pins from the server's
 *    certificate chain, which helps debugging
 *
 * HANDLING PIN FAILURES:
 * - Show a user-friendly error ("Connection not secure, please update the app")
 * - Log the failure to your monitoring/analytics (pin mismatch = potential attack OR config error)
 * - Do NOT fall back to unpinned connections in production!
 * - Do NOT catch and ignore the exception!
 *
 * DEBUG vs RELEASE:
 * - In debug builds, you often need to use Charles Proxy or Fiddler
 *   to inspect network traffic. These tools use their own certificates
 *   which will NOT match your pins.
 * - Solution: Bypass pinning in debug builds ONLY
 */
fun demonstratePinFailureHandling() {
    println("=== What Happens When Pins Don't Match ===")
    println()
    println("1. SSLPeerUnverifiedException is thrown")
    println("2. NO data is sent (fail-secure)")
    println("3. Error contains actual pin hashes (useful for debugging)")
    println()
    println("How to handle:")
    println("  - Show user: 'Secure connection failed. Please update the app.'")
    println("  - Log to analytics: pin mismatch event (possible attack or config error)")
    println("  - NEVER fall back to unpinned connection in production")
    println("  - NEVER catch and silently ignore the exception")
}

/**
 * Pattern: Bypass pinning in debug builds so you can use
 * proxy tools (Charles, Fiddler, mitmproxy) for debugging.
 *
 * In production, this flag should ALWAYS be false.
 * Typically you'd use BuildConfig.DEBUG for this.
 */
fun createClientWithDebugBypass(isDebugBuild: Boolean): OkHttpClient {
    println("=== Debug Build Bypass Pattern ===")

    val builder = OkHttpClient.Builder()

    if (!isDebugBuild) {
        // Production: enforce certificate pinning
        val pinner = CertificatePinner.Builder()
            .add(
                "api.mybank.com",
                "sha256/YLh1dUR9y6Kja30RrAn7JKnbQG/uEtLMkBgFF2Fuihg=",
                "sha256/sRHdihwgkaib1P1gN7akSWkGl2xyGrGMvDhEPhGQL9E="
            )
            .build()
        builder.certificatePinner(pinner)
        println("RELEASE build: Certificate pinning ENABLED")
    } else {
        // Debug: no pinning, allows Charles Proxy / Fiddler
        println("DEBUG build: Certificate pinning DISABLED (proxy-friendly)")
    }

    return builder.build()
}

// =====================================================
// 8. COMMON MISTAKES
// =====================================================

/**
 * COMMON CERTIFICATE PINNING MISTAKES:
 *
 * +----+-----------------------------------+-------------------------------------------+
 * | #  | Mistake                           | Consequence                               |
 * +----+-----------------------------------+-------------------------------------------+
 * | 1  | Pinning ONLY the leaf cert        | Breaks on every certificate renewal       |
 * |    |                                   | (every 1-2 years). Users locked out.      |
 * +----+-----------------------------------+-------------------------------------------+
 * | 2  | No backup pins                    | If CA changes or cert is re-issued with   |
 * |    |                                   | different key, ALL users are locked out   |
 * |    |                                   | until app update.                         |
 * +----+-----------------------------------+-------------------------------------------+
 * | 3  | Pinning in debug builds           | Can't use Charles Proxy, Fiddler, or      |
 * |    |                                   | mitmproxy for debugging network calls.    |
 * +----+-----------------------------------+-------------------------------------------+
 * | 4  | Not testing pin rotation          | You discover rotation is broken when      |
 * |    |                                   | the old cert actually expires. P0 outage. |
 * +----+-----------------------------------+-------------------------------------------+
 * | 5  | Forgetting to update pins before  | Certificate renews, new cert doesn't      |
 * |    | certificate renewal               | match old pins, all users locked out.     |
 * +----+-----------------------------------+-------------------------------------------+
 * | 6  | Pinning root CA only              | Too broad — many unrelated services use   |
 * |    |                                   | the same root CA. Defeats the purpose.    |
 * +----+-----------------------------------+-------------------------------------------+
 * | 7  | Hardcoding pins without           | No way to recover if all pins become      |
 * |    | expiration or kill switch          | invalid. Need forced app update.          |
 * +----+-----------------------------------+-------------------------------------------+
 * | 8  | Not monitoring pin failures       | Can't distinguish between attacks and     |
 * |    | in production                     | configuration errors. Silent failures.    |
 * +----+-----------------------------------+-------------------------------------------+
 */
fun demonstrateCommonMistakes() {
    println("=== Common Certificate Pinning Mistakes ===")
    println()

    // Mistake 1: Pinning only the leaf cert
    println("MISTAKE 1: Pinning ONLY the leaf certificate")
    println("  Problem: Leaf cert changes on every renewal (1-2 years)")
    println("  Fix: Pin the intermediate CA instead")
    println()

    // Mistake 2: No backup pins
    println("MISTAKE 2: No backup pins")
    println("  Problem: Single point of failure — if that pin breaks, total lockout")
    println("  Fix: Always include at least 2 pins (primary + backup)")
    println()

    // Mistake 3: Pinning in debug
    println("MISTAKE 3: Pinning in debug builds")
    println("  Problem: Can't use proxy tools for debugging")
    println("  Fix: Use BuildConfig.DEBUG to conditionally disable pinning")
    println("  Or: Use <debug-overrides> in network_security_config.xml")
    println()

    // Mistake 4: Not testing rotation
    println("MISTAKE 4: Not testing pin rotation before old cert expires")
    println("  Problem: Discover issues only during real renewal — too late")
    println("  Fix: Test rotation in staging environment well before expiry")
    println()

    // Mistake 5: Forgetting to update pins
    println("MISTAKE 5: Forgetting to update pins before certificate renewal")
    println("  Problem: New cert doesn't match old pins — lockout")
    println("  Fix: Set calendar reminders, automate pin hash extraction in CI")
}

// =====================================================
// 9. SUMMARY & INTERVIEW TIPS
// =====================================================

/**
 * CERTIFICATE PINNING CHEAT SHEET:
 *
 * +-----------------------------+---------------------------------------------------+
 * | Concept                     | Key Point                                         |
 * +-----------------------------+---------------------------------------------------+
 * | What is pinning?            | Restricting which certificates your app trusts     |
 * |                             | to specific, pre-configured public key hashes.     |
 * +-----------------------------+---------------------------------------------------+
 * | What do you pin?            | SHA-256 hash of the certificate's public key       |
 * |                             | (Subject Public Key Info / SPKI).                  |
 * +-----------------------------+---------------------------------------------------+
 * | What level to pin?          | Intermediate CA (recommended). Not leaf (too       |
 * |                             | volatile) or root (too broad).                     |
 * +-----------------------------+---------------------------------------------------+
 * | How many pins?              | At least 2: primary + backup. NEVER just one.      |
 * +-----------------------------+---------------------------------------------------+
 * | OkHttp API                  | CertificatePinner.Builder().add(host, pin).build() |
 * |                             | Then set on OkHttpClient.Builder.                  |
 * +-----------------------------+---------------------------------------------------+
 * | Android XML approach        | network_security_config.xml with <pin-set>         |
 * |                             | Supports expiration attribute and debug-overrides.  |
 * +-----------------------------+---------------------------------------------------+
 * | Failure behavior            | SSLPeerUnverifiedException — fail-secure,          |
 * |                             | no data sent to server.                            |
 * +-----------------------------+---------------------------------------------------+
 * | Pin rotation                | Overlap pins across app versions. Ship new backup  |
 * |                             | pin BEFORE old primary expires.                    |
 * +-----------------------------+---------------------------------------------------+
 * | Debug builds                | Disable pinning or use <debug-overrides> to allow  |
 * |                             | proxy tools (Charles, Fiddler).                    |
 * +-----------------------------+---------------------------------------------------+
 *
 *
 * INTERVIEW Q&A:
 *
 * Q: What is certificate pinning and why do we need it?
 * A: Certificate pinning restricts which TLS certificates your app trusts,
 *    beyond standard CA validation. Without it, any certificate signed by
 *    any of the ~150+ trusted CAs on the device is accepted. An attacker
 *    with a rogue CA cert can perform MITM attacks. Pinning ensures only
 *    certificates with specific public key hashes are trusted.
 *
 * Q: What do you pin — the full certificate or something else?
 * A: You pin the SHA-256 hash of the Subject Public Key Info (SPKI),
 *    not the full certificate. This way, if the certificate is re-issued
 *    with the same key pair, the pin still matches.
 *
 * Q: Should you pin the leaf cert, intermediate CA, or root CA?
 * A: Intermediate CA is recommended. Leaf cert changes on every renewal
 *    (1-2 years), which would break pins. Root CA is too broad — many
 *    unrelated services share the same root. Intermediate CA is stable
 *    as long as you use the same CA provider.
 *
 * Q: What happens if pinning fails?
 * A: The connection fails immediately with SSLPeerUnverifiedException.
 *    No data is sent to the server (fail-secure). The app should show
 *    a user-friendly error and log the event for monitoring.
 *
 * Q: How do you handle pin rotation?
 * A: Always include at least 2 pins (primary + backup). Before the
 *    primary cert is renewed, ship an app update with the new pin as
 *    a backup. This creates an overlap period where both old and new
 *    app versions work. Set expiration dates as an emergency escape.
 *
 * Q: What's the difference between OkHttp pinning and Network Security Config?
 * A: OkHttp's CertificatePinner is a programmatic approach that works on
 *    any platform with OkHttp. Android's Network Security Config is an XML
 *    declarative approach that works with ALL HTTP clients, supports
 *    built-in expiration, and has debug-overrides for proxy tools.
 *    They can be used together.
 *
 * Q: How do you debug network calls when pinning is enabled?
 * A: Either disable pinning in debug builds using BuildConfig.DEBUG,
 *    or use <debug-overrides> in network_security_config.xml to trust
 *    user-installed certificates. Never disable pinning in release builds.
 */
fun demonstrateSummary() {
    println("=== Certificate Pinning Summary ===")
    println()
    println("Key takeaways:")
    println("  1. Pin the SHA-256 hash of the intermediate CA's public key")
    println("  2. Always have at least 2 pins (primary + backup)")
    println("  3. Use CertificatePinner with OkHttp (programmatic)")
    println("  4. Use network_security_config.xml on Android (declarative)")
    println("  5. Disable pinning in debug builds for proxy tools")
    println("  6. Plan pin rotation BEFORE certificates expire")
    println("  7. Failure is fail-secure: no data sent on pin mismatch")
    println("  8. Monitor pin failures in production analytics")
}

// =====================================================
// MAIN — Demonstrates all concepts
// =====================================================

fun main() {
    println("=====================================================")
    println("  CERTIFICATE PINNING IN ANDROID — Full Demo")
    println("=====================================================")
    println()

    // Section 1: Why pinning matters
    demonstrateWhyPinningMatters()
    println()

    // Section 2: TLS concepts
    demonstrateTlsConcepts()
    println()

    // Section 3: OkHttp CertificatePinner
    val pinnedClient = demonstrateBasicPinning()
    println("  -> OkHttpClient created: $pinnedClient")
    println()

    val wildcardClient = demonstrateWildcardPinning()
    println("  -> Wildcard client created: $wildcardClient")
    println()

    // Section 4: Getting pin hashes
    demonstrateGettingPinHashes()
    println()

    // Section 5: Network Security Config
    demonstrateNetworkSecurityConfig()
    println()

    // Section 6: Pin rotation
    val rotationClient = demonstratePinRotation()
    println("  -> Rotation-ready client created: $rotationClient")
    println()

    // Section 7: Pin failure handling
    demonstratePinFailureHandling()
    println()

    val releaseClient = createClientWithDebugBypass(isDebugBuild = false)
    println("  -> Release client: $releaseClient")
    println()

    val debugClient = createClientWithDebugBypass(isDebugBuild = true)
    println("  -> Debug client: $debugClient")
    println()

    // Section 8: Common mistakes
    demonstrateCommonMistakes()
    println()

    // Section 9: Summary
    demonstrateSummary()

    println()
    println("=====================================================")
    println("  END OF CERTIFICATE PINNING DEMO")
    println("=====================================================")
}
