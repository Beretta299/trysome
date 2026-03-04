package com.karas.trysome.learning.security

import java.security.MessageDigest
import java.util.Base64

// =====================================================================================
//  ANDROID SECURITY OVERVIEW  --  Comprehensive Learning & Interview Reference
// =====================================================================================
//
//  WHY THIS MATTERS
//  -----------------
//  Mobile applications handle sensitive data -- credentials, payment info, health
//  records, PII. A single vulnerability can lead to data breaches, financial loss,
//  and regulatory fines. Android's open ecosystem (sideloading, rooting, custom ROMs)
//  makes security even more critical than on locked-down platforms.
//
//  WHAT YOU'LL LEARN
//  -----------------
//  1.  ProGuard / R8          -- code shrinking, obfuscation, optimization
//  2.  Root / Jailbreak Det.  -- detecting compromised devices
//  3.  EncryptedSharedPrefs   -- encrypting key-value storage
//  4.  Android KeyStore       -- hardware-backed key storage
//  5.  Biometric Auth         -- BiometricPrompt & CryptoObject
//  6.  Secure Networking      -- TLS, pinning, cleartext prevention
//  7.  Data at Rest           -- SQLCipher, Tink, EncryptedFile
//  8.  Code Tampering Det.    -- APK signature & installer checks
//  9.  OWASP Mobile Top 10   -- the definitive risk list
//  10. Security Checklist     -- quick audit table
//  11. Summary & Interview    -- Q&A for interviews
//
// =====================================================================================

// =====================================================================================
//  SECTION 1: ProGuard / R8  --  Code Shrinking, Obfuscation & Optimization
// =====================================================================================
//
//  ProGuard was the original tool; R8 is Google's drop-in replacement shipped with
//  Android Gradle Plugin 3.4+. R8 is faster and produces smaller output while being
//  fully compatible with ProGuard rule files.
//
//  THREE PILLARS:
//  +------------------+-------------------------------------------------------+
//  | Pillar           | What It Does                                          |
//  +------------------+-------------------------------------------------------+
//  | Shrinking        | Removes unused classes, fields, methods, attributes.  |
//  |                  | Tree-shakes your code AND library dependencies.       |
//  +------------------+-------------------------------------------------------+
//  | Obfuscation      | Renames classes/methods/fields to short meaningless   |
//  |                  | names (a, b, c...). Makes reverse engineering harder. |
//  +------------------+-------------------------------------------------------+
//  | Optimization     | Inlines methods, removes dead branches, merges        |
//  |                  | classes, simplifies control flow. R8 also performs     |
//  |                  | Kotlin-specific optimizations (e.g., removing null    |
//  |                  | checks that the compiler proves unnecessary).         |
//  +------------------+-------------------------------------------------------+
//
//  ENABLING R8 (build.gradle):
//  ---------------------------
//  // android {
//  //     buildTypes {
//  //         release {
//  //             minifyEnabled true          // enables shrinking + obfuscation
//  //             shrinkResources true        // removes unused resources
//  //             proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'),
//  //                           'proguard-rules.pro'
//  //         }
//  //     }
//  // }
//
//  WHAT OBFUSCATION LOOKS LIKE:
//  ----------------------------
//  Before:  com.karas.trysome.network.ApiService.fetchUser(userId: String)
//  After:   a.b.c.d.a(String)
//
//  The mapping file (build/outputs/mapping/release/mapping.txt) lets you
//  de-obfuscate stack traces. ALWAYS archive it with every release.
//
//  -keep RULES & WHEN YOU NEED THEM:
//  ----------------------------------
//  -keep rules tell R8 "do NOT rename or remove this". You need them when code
//  is accessed by name at runtime -- reflection, serialization, JNI.
//
//  COMMON -keep RULES (proguard-rules.pro examples):
//  --------------------------------------------------
//  // # Keep data classes used with Gson / Moshi / Kotlin Serialization
//  // -keep class com.karas.trysome.model.** { *; }
//  //
//  // # Keep classes with @SerializedName (Gson)
//  // -keepclassmembers class * {
//  //     @com.google.gson.annotations.SerializedName <fields>;
//  // }
//  //
//  // # Keep classes used via reflection
//  // -keep class com.karas.trysome.reflect.** { *; }
//  //
//  // # Keep JNI methods
//  // -keepclasseswithmembernames class * {
//  //     native <methods>;
//  // }
//  //
//  // # Keep Parcelable implementations
//  // -keep class * implements android.os.Parcelable {
//  //     public static final ** CREATOR;
//  // }
//  //
//  // # Keep enums (used by name in serialization)
//  // -keepclassmembers enum * {
//  //     public static **[] values();
//  //     public static ** valueOf(java.lang.String);
//  // }

/**
 * Demonstrates what obfuscation does conceptually.
 *
 * Before R8:
 *   class UserRepository { fun fetchUser(id: String): User }
 *
 * After R8 (obfuscated):
 *   class a { fun b(p0: String): c }
 *
 * Without -keep rules, Gson/Moshi would fail because field names no longer
 * match JSON keys. Reflection-based frameworks would throw NoSuchMethodException.
 */
object ProGuardR8Demo {

    data class UserProfile(
        val id: String,
        val name: String,
        val email: String
    )

    fun showObfuscationConcept() {
        val original = UserProfile("42", "Alice", "alice@example.com")
        // In an obfuscated build, field names become a, b, c.
        // Gson would serialize as {"a":"42","b":"Alice","c":"alice@example.com"}
        // unless we use @SerializedName or -keep rules.
        println("  Original field names: id=${original.id}, name=${original.name}")
        println("  After obfuscation these become: a=${original.id}, b=${original.name}")
        println("  Solution: use @SerializedName or -keep rules for serialized classes")
    }
}


// =====================================================================================
//  SECTION 2: Root / Jailbreak Detection
// =====================================================================================
//
//  WHY IT MATTERS:
//  ---------------
//  On a rooted device, any app can gain superuser access and:
//    - Read other apps' private data directories
//    - Hook/modify app behavior at runtime (Xposed/Frida)
//    - Bypass SSL pinning, biometric auth, license checks
//    - Tamper with the OS itself
//
//  DETECTION METHODS:
//  +----------------------------+--------------------------------------------+
//  | Method                     | Details                                    |
//  +----------------------------+--------------------------------------------+
//  | Check for 'su' binary      | Look in /system/bin/su, /system/xbin/su,  |
//  |                            | /sbin/su, etc.                             |
//  +----------------------------+--------------------------------------------+
//  | Check for Magisk           | Look for magisk binary, MagiskManager app  |
//  |                            | (com.topjohnwu.magisk)                     |
//  +----------------------------+--------------------------------------------+
//  | Build tags                 | ro.build.tags == "test-keys" indicates a   |
//  |                            | non-release (potentially rooted) build     |
//  +----------------------------+--------------------------------------------+
//  | Superuser APK              | Check for Superuser.apk, su.apk, etc.     |
//  +----------------------------+--------------------------------------------+
//  | RootBeer library           | Open-source lib that combines 10+ checks   |
//  +----------------------------+--------------------------------------------+
//  | SafetyNet / Play Integrity | Google's server-side attestation (see      |
//  |                            | migration note below)                      |
//  +----------------------------+--------------------------------------------+
//
//  SAFETYNET --> PLAY INTEGRITY API:
//  ---------------------------------
//  SafetyNet Attestation API is deprecated. Google replaced it with the
//  Play Integrity API which provides:
//    - Device integrity (MEETS_DEVICE_INTEGRITY, MEETS_BASIC_INTEGRITY)
//    - App integrity  (PLAY_RECOGNIZED)
//    - Account integrity (LICENSED)
//
//  LIMITATIONS:
//  A determined attacker CAN bypass any client-side root check.
//  Magisk Hide / Zygisk DenyList can hide root from specific apps.
//  Root detection is a speed bump, not a wall. Always combine with
//  server-side validation (Play Integrity tokens verified on your backend).

/**
 * Conceptual root detection logic.
 *
 * In a real Android app you would use java.io.File to check paths and
 * Runtime.exec("which su") to look for the su binary. Here we simulate
 * the concept with plain Kotlin strings.
 *
 * Real-world recommendation: use the RootBeer library
 *   implementation 'com.scottyab:rootbeer-lib:0.1.0'
 */
object RootDetectionDemo {

    // Common paths where 'su' binary is found on rooted devices
    private val suPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su"
    )

    // Known root management packages
    private val rootPackages = listOf(
        "com.topjohnwu.magisk",
        "eu.chainfire.supersu",
        "com.noshufou.android.su",
        "com.koushikdutta.superuser"
    )

    /**
     * Simulates checking for root indicators.
     * Returns a list of detected root indicators (empty = likely not rooted).
     */
    fun checkRootIndicators(
        existingPaths: List<String> = emptyList(), // simulate file system
        installedPackages: List<String> = emptyList(),
        buildTags: String = "release-keys"
    ): List<String> {
        val indicators = mutableListOf<String>()

        // Check 1: su binary in known paths
        for (path in suPaths) {
            if (path in existingPaths) {
                indicators.add("su binary found at $path")
            }
        }

        // Check 2: Root management packages installed
        for (pkg in rootPackages) {
            if (pkg in installedPackages) {
                indicators.add("Root package installed: $pkg")
            }
        }

        // Check 3: Build tags
        if (buildTags.contains("test-keys")) {
            indicators.add("Build uses test-keys (non-release build)")
        }

        return indicators
    }

    fun demonstrate() {
        println("  --- Clean device ---")
        val clean = checkRootIndicators()
        println("  Root indicators found: ${clean.size} (${if (clean.isEmpty()) "PASS" else "FAIL"})")

        println("  --- Rooted device (simulated) ---")
        val rooted = checkRootIndicators(
            existingPaths = listOf("/system/bin/su", "/system/xbin/su"),
            installedPackages = listOf("com.topjohnwu.magisk"),
            buildTags = "test-keys"
        )
        rooted.forEach { println("    WARNING: $it") }
        println("  Root indicators found: ${rooted.size} (${if (rooted.isEmpty()) "PASS" else "FAIL"})")
    }
}


// =====================================================================================
//  SECTION 3: EncryptedSharedPreferences
// =====================================================================================
//
//  Part of AndroidX Security library:
//    implementation "androidx.security:security-crypto:1.1.0-alpha06"
//
//  HOW IT WORKS:
//  +------------------------------------------------------+
//  |  EncryptedSharedPreferences                          |
//  |                                                      |
//  |  Key Encryption:   AES256-SIV (deterministic)        |
//  |                    - Same key name always encrypts    |
//  |                      to same ciphertext (needed for   |
//  |                      lookups)                         |
//  |                    - But reveals nothing about the    |
//  |                      plaintext key name               |
//  |                                                      |
//  |  Value Encryption: AES256-GCM (authenticated)        |
//  |                    - Each value gets unique IV        |
//  |                    - Provides confidentiality AND     |
//  |                      integrity (tamper detection)     |
//  |                                                      |
//  |  Master Key:       Stored in Android KeyStore         |
//  |                    (hardware-backed on modern devices) |
//  +------------------------------------------------------+
//
//  USAGE PATTERN (Android-specific, shown in comments):
//  ----------------------------------------------------
//  // val masterKey = MasterKey.Builder(context)
//  //     .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
//  //     .build()
//  //
//  // val encryptedPrefs = EncryptedSharedPreferences.create(
//  //     context,
//  //     "secret_prefs",           // file name
//  //     masterKey,
//  //     EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
//  //     EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
//  // )
//  //
//  // // Write (same API as regular SharedPreferences!)
//  // encryptedPrefs.edit()
//  //     .putString("auth_token", "eyJhbGciOiJIUzI1NiJ9...")
//  //     .apply()
//  //
//  // // Read
//  // val token = encryptedPrefs.getString("auth_token", null)
//
//  WHEN TO USE:
//  - Auth tokens, refresh tokens, session IDs
//  - User credentials (though prefer not storing passwords at all)
//  - Sensitive user preferences (PIN, biometric enrollment flag)
//  - API keys that must live on-device
//
//  WHEN NOT TO USE:
//  - Large datasets (use SQLCipher instead)
//  - Binary data / files (use EncryptedFile instead)
//  - Data that changes very frequently (SharedPreferences writes are slow)

/**
 * Demonstrates the concept of encrypting key-value pairs.
 * In production, use EncryptedSharedPreferences from AndroidX Security.
 */
object EncryptedPrefsDemo {

    /**
     * Simulates how EncryptedSharedPreferences encrypts keys and values.
     * Real implementation uses AES256-SIV for keys and AES256-GCM for values
     * backed by Android KeyStore master key.
     */
    fun demonstrateConcept() {
        val key = "auth_token"
        val value = "eyJhbGciOiJIUzI1NiJ9.eyJ1c2VyIjoiYWxpY2UifQ"

        // Simulate key encryption (hash as stand-in for AES256-SIV)
        val encryptedKey = sha256Hex(key).take(16)
        // Simulate value encryption (Base64 as stand-in for AES256-GCM)
        val encryptedValue = Base64.getEncoder().encodeToString(value.toByteArray())

        println("  Plain key:       $key")
        println("  Encrypted key:   $encryptedKey...")
        println("  Plain value:     ${value.take(30)}...")
        println("  Encrypted value: ${encryptedValue.take(30)}...")
        println("  On disk, an attacker sees only the encrypted forms.")
    }
}


// =====================================================================================
//  SECTION 4: Android KeyStore
// =====================================================================================
//
//  The Android KeyStore system provides HARDWARE-BACKED key storage.
//
//  ARCHITECTURE:
//  +---------------------------------------------------+
//  |  Your App                                         |
//  |  +---------------------------------------------+ |
//  |  | KeyStore API (java.security.KeyStore)        | |
//  |  +---------------------+-----------------------+ |
//  |                        |                          |
//  |  +---------------------v-----------------------+ |
//  |  | Android KeyStore Provider                    | |
//  |  +---------------------+-----------------------+ |
//  |                        |                          |
//  +------------------------|--------------------------+
//                           |
//  +------------------------v--------------------------+
//  |  TEE (Trusted Execution Environment)              |
//  |  or StrongBox (dedicated secure element)          |
//  |                                                   |
//  |  - Keys generated HERE and NEVER leave            |
//  |  - Crypto operations happen INSIDE the TEE        |
//  |  - Even a rooted device cannot extract keys       |
//  |  - StrongBox = separate chip (Titan M on Pixel)   |
//  +---------------------------------------------------+
//
//  KEY PROPERTIES:
//  +---------------------------+--------------------------------------------+
//  | Property                  | Meaning                                    |
//  +---------------------------+--------------------------------------------+
//  | Non-exportable            | Private key material cannot be extracted   |
//  | User-auth-required        | Key usable only after biometric/PIN auth  |
//  | Time-bound                | Key valid only for N seconds after auth   |
//  | Invalidate on enrollment  | Key invalidated if new biometric enrolled |
//  | StrongBox-backed          | Key stored in dedicated secure element    |
//  +---------------------------+--------------------------------------------+
//
//  KEY GENERATION (Android-specific, shown in comments):
//  -----------------------------------------------------
//  // val keyGenerator = KeyGenerator.getInstance(
//  //     KeyProperties.KEY_ALGORITHM_AES,
//  //     "AndroidKeyStore"
//  // )
//  //
//  // val spec = KeyGenParameterSpec.Builder(
//  //     "my_secret_key",
//  //     KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
//  // )
//  //     .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
//  //     .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
//  //     .setUserAuthenticationRequired(true)   // require biometric
//  //     .setUserAuthenticationValidityDurationSeconds(30)
//  //     .setIsStrongBoxBacked(true)            // use StrongBox if available
//  //     .build()
//  //
//  // keyGenerator.init(spec)
//  // val secretKey = keyGenerator.generateKey()
//
//  USE CASES:
//  - Encrypting local data (EncryptedSharedPreferences uses it internally)
//  - Signing authentication challenges (FIDO2 / passkeys)
//  - Binding crypto operations to biometric auth
//  - Protecting API tokens with hardware-level security

/**
 * Demonstrates KeyStore concepts using the standard JVM KeyStore API.
 *
 * On Android, you would use "AndroidKeyStore" provider which stores keys
 * in the TEE/StrongBox hardware. Here we use the default JVM keystore
 * purely to illustrate the API shape.
 */
object KeyStoreDemo {

    fun demonstrateConcept() {
        println("  Android KeyStore provides hardware-backed key storage:")
        println("  - Keys are generated INSIDE the TEE (Trusted Execution Environment)")
        println("  - Private key material NEVER leaves the secure hardware")
        println("  - Crypto operations are performed inside the TEE")
        println("  - Even root access cannot extract the key material")
        println()
        println("  Key types supported:")
        println("    AES (symmetric)  -- for encryption/decryption")
        println("    RSA (asymmetric) -- for signing/encryption")
        println("    EC  (asymmetric) -- for signing (ECDSA)")
        println()
        println("  StrongBox (Titan M, Samsung Knox) provides an additional")
        println("  physically separate secure element for highest security.")
    }
}


// =====================================================================================
//  SECTION 5: Biometric Authentication
// =====================================================================================
//
//  The BiometricPrompt API (AndroidX Biometric library) provides a unified
//  interface for fingerprint, face, and iris authentication.
//
//  AUTHENTICATION LEVELS:
//  +------------------------------+------------------------------------------+
//  | Level                        | What It Means                            |
//  +------------------------------+------------------------------------------+
//  | BIOMETRIC_STRONG (Class 3)   | Meets Android CDD strong biometric      |
//  |                              | requirements. Hardware-backed, spoof     |
//  |                              | resistant. Required for CryptoObject.    |
//  +------------------------------+------------------------------------------+
//  | BIOMETRIC_WEAK (Class 2)     | Meets basic biometric requirements.     |
//  |                              | Cannot be used with CryptoObject.       |
//  +------------------------------+------------------------------------------+
//  | DEVICE_CREDENTIAL            | PIN, pattern, or password. Fallback     |
//  |                              | option when biometric is unavailable.   |
//  +------------------------------+------------------------------------------+
//
//  CryptoObject:
//  -------------
//  CryptoObject BINDS a biometric authentication to a cryptographic operation.
//  Without it, an attacker could bypass the BiometricPrompt UI and still call
//  your code. With CryptoObject, the KEY itself is locked until biometric auth
//  succeeds -- the TEE enforces this.
//
//  Flow:
//  +--------+     +------------------+     +--------+     +----------+
//  | User   | --> | BiometricPrompt  | --> |  TEE   | --> | Crypto   |
//  | finger |     | (system UI)      |     | verify |     | unlocked |
//  +--------+     +------------------+     +--------+     +----------+
//
//  BIOMETRIC PROMPT SETUP (Android-specific, shown in comments):
//  -------------------------------------------------------------
//  // val promptInfo = BiometricPrompt.PromptInfo.Builder()
//  //     .setTitle("Authenticate")
//  //     .setSubtitle("Use your fingerprint to access your account")
//  //     .setNegativeButtonText("Cancel")
//  //     .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
//  //     .build()
//  //
//  // val biometricPrompt = BiometricPrompt(
//  //     activity,
//  //     executor,
//  //     object : BiometricPrompt.AuthenticationCallback() {
//  //         override fun onAuthenticationSucceeded(result: AuthenticationResult) {
//  //             val cipher = result.cryptoObject?.cipher
//  //             // Use the unlocked cipher to decrypt sensitive data
//  //         }
//  //
//  //         override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
//  //             // Handle error (e.g., too many attempts, hardware unavailable)
//  //         }
//  //
//  //         override fun onAuthenticationFailed() {
//  //             // Biometric did not match -- user can retry
//  //         }
//  //     }
//  // )
//  //
//  // // Bind to CryptoObject for strong security
//  // val cipher = getInitializedCipherFromKeyStore()
//  // biometricPrompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))

/**
 * Illustrates the concept of biometric authentication levels.
 * Real implementation uses BiometricPrompt from AndroidX Biometric library.
 */
object BiometricDemo {

    enum class AuthLevel(val description: String) {
        BIOMETRIC_STRONG("Class 3 -- hardware-backed, spoof-resistant, supports CryptoObject"),
        BIOMETRIC_WEAK("Class 2 -- basic biometric, NO CryptoObject support"),
        DEVICE_CREDENTIAL("PIN / pattern / password fallback")
    }

    fun demonstrateConcept() {
        println("  Biometric Authentication Levels:")
        AuthLevel.entries.forEach { level ->
            println("    ${level.name}: ${level.description}")
        }
        println()
        println("  Best practice: always use BIOMETRIC_STRONG + CryptoObject")
        println("  to bind authentication to a cryptographic operation.")
        println("  This prevents UI-level bypasses by attackers with root access.")
    }
}


// =====================================================================================
//  SECTION 6: Secure Networking
// =====================================================================================
//
//  DEFENSE IN DEPTH FOR NETWORK COMMUNICATION:
//
//  +-----------------------------------------------------------------------+
//  | Layer               | Defense                                         |
//  +---------------------+-------------------------------------------------+
//  | Transport           | TLS 1.2+ (Android 7.0+ enforces by default)    |
//  | Cleartext blocking  | android:usesCleartextTraffic="false"            |
//  | Certificate pinning | Pin server cert hash in OkHttp / network config |
//  | Network sec config  | res/xml/network_security_config.xml             |
//  | Mutual TLS (mTLS)   | Client certificate for high-security APIs      |
//  +---------------------+-------------------------------------------------+
//
//  NETWORK SECURITY CONFIG (res/xml/network_security_config.xml):
//  --------------------------------------------------------------
//  // <?xml version="1.0" encoding="utf-8"?>
//  // <network-security-config>
//  //     <!-- Block all cleartext (HTTP) traffic -->
//  //     <base-config cleartextTrafficPermitted="false">
//  //         <trust-anchors>
//  //             <certificates src="system" />
//  //         </trust-anchors>
//  //     </base-config>
//  //
//  //     <!-- Pin certificates for your API domain -->
//  //     <domain-config>
//  //         <domain includeSubdomains="true">api.example.com</domain>
//  //         <pin-set expiration="2025-12-31">
//  //             <pin digest="SHA-256">AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=</pin>
//  //             <pin digest="SHA-256">BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=</pin>
//  //         </pin-set>
//  //     </domain-config>
//  // </network-security-config>
//
//  OkHttp SECURE SETUP (reference, shown in comments):
//  ----------------------------------------------------
//  // val client = OkHttpClient.Builder()
//  //     .certificatePinner(
//  //         CertificatePinner.Builder()
//  //             .add("api.example.com", "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
//  //             .add("api.example.com", "sha256/BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=")
//  //             .build()
//  //     )
//  //     .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))  // TLS 1.2+ only
//  //     .build()
//  //
//  // See CertificatePinning.kt for a deep dive into certificate pinning.

/**
 * Demonstrates secure networking concepts.
 */
object SecureNetworkingDemo {

    data class SecurityCheck(val name: String, val enabled: Boolean, val note: String)

    fun auditNetworkSecurity(): List<SecurityCheck> {
        return listOf(
            SecurityCheck("TLS 1.2+", true, "Enforced by default on Android 7.0+"),
            SecurityCheck("Cleartext blocked", true, "android:usesCleartextTraffic=\"false\""),
            SecurityCheck("Certificate pinning", true, "Pin at least 2 certs (primary + backup)"),
            SecurityCheck("Network security config", true, "Centralized XML-based network policy"),
            SecurityCheck("Cert transparency", false, "Optional but recommended for public APIs")
        )
    }

    fun demonstrate() {
        println("  Network Security Audit:")
        auditNetworkSecurity().forEach { check ->
            val status = if (check.enabled) "PASS" else "WARN"
            println("    [$status] ${check.name} -- ${check.note}")
        }
    }
}


// =====================================================================================
//  SECTION 7: Data at Rest Encryption
// =====================================================================================
//
//  Android provides File-Based Encryption (FBE) since Android 7.0, and full
//  disk encryption (FDE) on older devices. However, these protect data only
//  when the device is LOCKED. Once the user unlocks the device, all app data
//  is accessible. App-level encryption adds defense-in-depth.
//
//  SOLUTIONS:
//  +-------------------------+----------------------------------------------+
//  | Solution                | Use Case                                     |
//  +-------------------------+----------------------------------------------+
//  | SQLCipher               | Encrypt Room / SQLite databases. Transparent |
//  |                         | encryption layer. AES-256 in CBC mode.       |
//  +-------------------------+----------------------------------------------+
//  | EncryptedFile           | AndroidX Security library. Encrypts files    |
//  |                         | with AES256-GCM. Streaming read/write.       |
//  +-------------------------+----------------------------------------------+
//  | Google Tink             | General-purpose crypto library. Supports     |
//  |                         | AEAD, MAC, digital signatures, hybrid enc.  |
//  |                         | Key management built in.                     |
//  +-------------------------+----------------------------------------------+
//  | EncryptedSharedPrefs    | Key-value pairs (see Section 3 above).      |
//  +-------------------------+----------------------------------------------+
//
//  SQLCipher SETUP (reference):
//  ----------------------------
//  // implementation "net.zetetic:android-database-sqlcipher:4.5.4"
//  // implementation "androidx.sqlite:sqlite-ktx:2.3.1"
//  //
//  // val passphrase = SQLiteDatabase.getBytes("user_password".toCharArray())
//  // val factory = SupportFactory(passphrase)
//  // val db = Room.databaseBuilder(context, AppDatabase::class.java, "encrypted.db")
//  //     .openHelperFactory(factory)
//  //     .build()
//
//  EncryptedFile SETUP (reference):
//  ---------------------------------
//  // val masterKey = MasterKey.Builder(context)
//  //     .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
//  //     .build()
//  //
//  // val encryptedFile = EncryptedFile.Builder(
//  //     context,
//  //     File(context.filesDir, "secret.txt"),
//  //     masterKey,
//  //     EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
//  // ).build()
//  //
//  // // Write
//  // encryptedFile.openFileOutput().use { it.write("sensitive data".toByteArray()) }
//  //
//  // // Read
//  // val data = encryptedFile.openFileInput().bufferedReader().readText()

/**
 * Demonstrates why app-level encryption matters beyond OS-level FBE/FDE.
 */
object DataAtRestDemo {

    fun demonstrate() {
        println("  Why app-level encryption matters:")
        println("    FDE/FBE protects data when device is LOCKED.")
        println("    Once unlocked, all app data is readable by:")
        println("      - Root exploits")
        println("      - ADB backup extraction")
        println("      - Malware with elevated privileges")
        println()
        println("  Recommended encryption layers:")
        println("    1. EncryptedSharedPreferences for key-value data")
        println("    2. SQLCipher for database encryption")
        println("    3. EncryptedFile for file encryption")
        println("    4. Tink for custom cryptographic operations")
    }
}


// =====================================================================================
//  SECTION 8: Code Tampering Detection
// =====================================================================================
//
//  Attackers can decompile your APK, modify it, and redistribute it.
//  Tampering detection helps identify if the app has been modified.
//
//  METHODS:
//  +-------------------------------+------------------------------------------+
//  | Method                        | What It Checks                           |
//  +-------------------------------+------------------------------------------+
//  | APK signature verification    | Verify the signing certificate matches   |
//  |                               | your known certificate hash at runtime.  |
//  +-------------------------------+------------------------------------------+
//  | Installer verification        | Check that the app was installed from    |
//  |                               | Google Play (com.android.vending) and    |
//  |                               | not sideloaded.                          |
//  +-------------------------------+------------------------------------------+
//  | Checksum verification         | Compute hash of classes.dex at runtime   |
//  |                               | and compare with known-good value.       |
//  +-------------------------------+------------------------------------------+
//  | Play Integrity API            | Server-side attestation that the app     |
//  |                               | binary is the original Play version.     |
//  +-------------------------------+------------------------------------------+
//
//  APK SIGNATURE CHECK (Android-specific, shown in comments):
//  ----------------------------------------------------------
//  // fun verifySignature(context: Context): Boolean {
//  //     val packageInfo = context.packageManager.getPackageInfo(
//  //         context.packageName,
//  //         PackageManager.GET_SIGNING_CERTIFICATES
//  //     )
//  //     val signatures = packageInfo.signingInfo.apkContentsSigners
//  //     val certHash = MessageDigest.getInstance("SHA-256")
//  //         .digest(signatures[0].toByteArray())
//  //     val expected = "your_known_sha256_cert_hash_here"
//  //     return certHash.toHexString() == expected
//  // }
//
//  INSTALLER CHECK (Android-specific, shown in comments):
//  ------------------------------------------------------
//  // fun wasInstalledFromPlayStore(context: Context): Boolean {
//  //     val installer = context.packageManager
//  //         .getInstallSourceInfo(context.packageName)
//  //         .installingPackageName
//  //     return installer == "com.android.vending"
//  // }
//
//  LIMITATIONS:
//  - All client-side checks can be bypassed with Frida/Xposed hooks
//  - Determined attacker can patch out the verification code itself
//  - Best combined with server-side attestation (Play Integrity)
//  - Obfuscation (R8) makes tampering harder but not impossible

/**
 * Demonstrates code tampering detection concepts.
 */
object TamperDetectionDemo {

    /**
     * Simulates computing a hash of "app binary" to detect modification.
     * In a real app, you would hash the APK's classes.dex file.
     */
    fun verifyIntegrity(appContent: String, expectedHash: String): Boolean {
        val actualHash = sha256Hex(appContent)
        return actualHash == expectedHash
    }

    fun demonstrate() {
        val originalContent = "original_app_bytecode_v1.0"
        val originalHash = sha256Hex(originalContent)

        println("  Original app hash: ${originalHash.take(32)}...")

        // Verify unmodified app
        val isOriginal = verifyIntegrity(originalContent, originalHash)
        println("  Unmodified app verification: ${if (isOriginal) "PASS" else "FAIL"}")

        // Simulate tampered app
        val tamperedContent = "modified_app_bytecode_v1.0_cracked"
        val isTampered = verifyIntegrity(tamperedContent, originalHash)
        println("  Tampered app verification:   ${if (isTampered) "PASS" else "FAIL"}")
    }
}


// =====================================================================================
//  SECTION 9: OWASP Mobile Top 10
// =====================================================================================
//
//  The OWASP Mobile Top 10 is the definitive list of mobile security risks.
//  Every Android developer should know these.
//
//  +------+------------------------------+--------------------------------------+
//  | #    | Risk                         | Android-Specific Context             |
//  +------+------------------------------+--------------------------------------+
//  | M1   | Improper Platform Usage      | Misusing intents (implicit when      |
//  |      |                              | explicit needed), exported           |
//  |      |                              | components without permissions,      |
//  |      |                              | insecure ContentProviders.           |
//  +------+------------------------------+--------------------------------------+
//  | M2   | Insecure Data Storage        | Storing secrets in plain             |
//  |      |                              | SharedPreferences, world-readable    |
//  |      |                              | files, unencrypted databases,        |
//  |      |                              | logging sensitive data to Logcat.    |
//  +------+------------------------------+--------------------------------------+
//  | M3   | Insecure Communication       | Using HTTP instead of HTTPS, not    |
//  |      |                              | pinning certificates, ignoring TLS  |
//  |      |                              | errors, trusting all certificates.  |
//  +------+------------------------------+--------------------------------------+
//  | M4   | Insecure Authentication      | Weak biometric implementation       |
//  |      |                              | (no CryptoObject), client-side-only |
//  |      |                              | auth checks, hardcoded credentials. |
//  +------+------------------------------+--------------------------------------+
//  | M5   | Insufficient Cryptography    | Using deprecated algorithms (MD5,   |
//  |      |                              | SHA1, DES), hardcoded keys, ECB     |
//  |      |                              | mode, insufficient key length.      |
//  +------+------------------------------+--------------------------------------+
//  | M6   | Insecure Authorization       | Client-side role checks without     |
//  |      |                              | server enforcement, missing         |
//  |      |                              | per-request auth tokens.            |
//  +------+------------------------------+--------------------------------------+
//  | M7   | Client Code Quality          | Buffer overflows in native code,    |
//  |      |                              | format string vulnerabilities,      |
//  |      |                              | type confusion in WebView JS        |
//  |      |                              | interfaces.                         |
//  +------+------------------------------+--------------------------------------+
//  | M8   | Code Tampering               | Repackaged APKs, hooking with       |
//  |      |                              | Frida/Xposed, patching smali code,  |
//  |      |                              | no integrity verification.          |
//  +------+------------------------------+--------------------------------------+
//  | M9   | Reverse Engineering          | Unobfuscated code, exposed API      |
//  |      |                              | keys, readable business logic,      |
//  |      |                              | no R8/ProGuard.                     |
//  +------+------------------------------+--------------------------------------+
//  | M10  | Extraneous Functionality     | Debug flags left enabled, hidden    |
//  |      |                              | admin endpoints, test credentials,  |
//  |      |                              | verbose logging in release builds.  |
//  +------+------------------------------+--------------------------------------+

/**
 * Enumerates the OWASP Mobile Top 10 risks with Android-specific context.
 */
object OwaspMobileTop10 {

    data class Risk(
        val id: String,
        val name: String,
        val androidContext: String,
        val mitigation: String
    )

    val risks = listOf(
        Risk("M1", "Improper Platform Usage",
            "Misusing intents, exported components, insecure ContentProviders",
            "Use explicit intents, set exported=false, enforce permissions"),
        Risk("M2", "Insecure Data Storage",
            "Plain SharedPreferences, world-readable files, Logcat leaks",
            "Use EncryptedSharedPreferences, avoid logging PII"),
        Risk("M3", "Insecure Communication",
            "HTTP traffic, no cert pinning, trusting all certificates",
            "Enforce TLS, pin certificates, use network security config"),
        Risk("M4", "Insecure Authentication",
            "No CryptoObject with biometrics, client-side-only checks",
            "Use BiometricPrompt + CryptoObject, server-side verification"),
        Risk("M5", "Insufficient Cryptography",
            "MD5/SHA1/DES, hardcoded keys, ECB mode",
            "Use AES-256-GCM, Android KeyStore, proper IV generation"),
        Risk("M6", "Insecure Authorization",
            "Client-side role checks, missing per-request tokens",
            "Server-side authorization, OAuth2 scopes, RBAC"),
        Risk("M7", "Client Code Quality",
            "Buffer overflows in JNI, WebView JS interface issues",
            "Code review, static analysis, memory-safe languages"),
        Risk("M8", "Code Tampering",
            "Repackaged APKs, Frida/Xposed hooks",
            "Signature verification, Play Integrity, root detection"),
        Risk("M9", "Reverse Engineering",
            "Unobfuscated code, exposed API keys, readable logic",
            "R8 obfuscation, NDK for sensitive logic, key rotation"),
        Risk("M10", "Extraneous Functionality",
            "Debug flags, hidden endpoints, test credentials in release",
            "CI/CD checks, lint rules, pre-release security review")
    )

    fun printOverview() {
        println("  OWASP Mobile Top 10:")
        risks.forEach { risk ->
            println("    [${risk.id}] ${risk.name}")
            println("         Context:    ${risk.androidContext}")
            println("         Mitigation: ${risk.mitigation}")
        }
    }
}


// =====================================================================================
//  SECTION 10: Security Checklist
// =====================================================================================
//
//  Use this checklist when reviewing an Android app for security:
//
//  +----+-------------------------------------------+--------+
//  | #  | Check                                     | Status |
//  +----+-------------------------------------------+--------+
//  |  1 | R8/ProGuard enabled for release builds    | [ ]    |
//  |  2 | Mapping file archived for each release    | [ ]    |
//  |  3 | No hardcoded API keys or secrets          | [ ]    |
//  |  4 | Sensitive data in EncryptedSharedPrefs    | [ ]    |
//  |  5 | Database encrypted (SQLCipher)            | [ ]    |
//  |  6 | HTTPS enforced (no cleartext)             | [ ]    |
//  |  7 | Certificate pinning implemented           | [ ]    |
//  |  8 | BiometricPrompt with CryptoObject         | [ ]    |
//  |  9 | Root/jailbreak detection                  | [ ]    |
//  | 10 | APK signature verification                | [ ]    |
//  | 11 | Play Integrity API integrated             | [ ]    |
//  | 12 | No sensitive data in Logcat               | [ ]    |
//  | 13 | WebView: JS disabled or tightly scoped    | [ ]    |
//  | 14 | Exported components have permissions      | [ ]    |
//  | 15 | Backup rules defined (android:allowBackup)| [ ]    |
//  | 16 | Debug mode disabled in release            | [ ]    |
//  | 17 | ProGuard keeps for serialized models      | [ ]    |
//  | 18 | Network security config in place          | [ ]    |
//  | 19 | Secrets stored in Android KeyStore        | [ ]    |
//  | 20 | OWASP MASVS compliance reviewed           | [ ]    |
//  +----+-------------------------------------------+--------+

/**
 * A programmatic security checklist that can be extended for automated auditing.
 */
object SecurityChecklist {

    data class CheckItem(
        val id: Int,
        val description: String,
        val category: String,
        val passed: Boolean? = null // null = not yet evaluated
    )

    val items = listOf(
        CheckItem(1, "R8/ProGuard enabled for release builds", "Build"),
        CheckItem(2, "Mapping file archived for each release", "Build"),
        CheckItem(3, "No hardcoded API keys or secrets", "Secrets"),
        CheckItem(4, "Sensitive data in EncryptedSharedPreferences", "Storage"),
        CheckItem(5, "Database encrypted (SQLCipher)", "Storage"),
        CheckItem(6, "HTTPS enforced (no cleartext traffic)", "Network"),
        CheckItem(7, "Certificate pinning implemented", "Network"),
        CheckItem(8, "BiometricPrompt with CryptoObject", "Auth"),
        CheckItem(9, "Root/jailbreak detection", "Integrity"),
        CheckItem(10, "APK signature verification", "Integrity"),
        CheckItem(11, "Play Integrity API integrated", "Integrity"),
        CheckItem(12, "No sensitive data in Logcat", "Logging"),
        CheckItem(13, "WebView: JS disabled or tightly scoped", "WebView"),
        CheckItem(14, "Exported components have permissions", "Components"),
        CheckItem(15, "Backup rules defined", "Data"),
        CheckItem(16, "Debug mode disabled in release", "Build"),
        CheckItem(17, "ProGuard keeps for serialized models", "Build"),
        CheckItem(18, "Network security config in place", "Network"),
        CheckItem(19, "Secrets stored in Android KeyStore", "Secrets"),
        CheckItem(20, "OWASP MASVS compliance reviewed", "Compliance")
    )

    fun printChecklist() {
        println("  Security Checklist (${items.size} items):")
        val byCategory = items.groupBy { it.category }
        byCategory.forEach { (category, checks) ->
            println("    [$category]")
            checks.forEach { check ->
                val status = when (check.passed) {
                    true -> "PASS"
                    false -> "FAIL"
                    null -> "TODO"
                }
                println("      #${check.id.toString().padStart(2)}  [$status] ${check.description}")
            }
        }
    }
}


// =====================================================================================
//  SECTION 11: Summary & Interview Tips
// =====================================================================================
//
//  QUICK REFERENCE:
//  +----------------------------+------------------------------------------------+
//  | Topic                      | Key Takeaway                                   |
//  +----------------------------+------------------------------------------------+
//  | ProGuard/R8                | Shrink + obfuscate + optimize. Keep rules for  |
//  |                            | serialization/reflection. R8 is the default.   |
//  +----------------------------+------------------------------------------------+
//  | Root Detection             | Speed bump, not a wall. Combine with Play      |
//  |                            | Integrity. RootBeer for client-side checks.    |
//  +----------------------------+------------------------------------------------+
//  | EncryptedSharedPrefs       | AES256-SIV for keys, AES256-GCM for values.   |
//  |                            | Master key in KeyStore. Drop-in replacement.   |
//  +----------------------------+------------------------------------------------+
//  | Android KeyStore           | Hardware-backed (TEE/StrongBox). Keys never    |
//  |                            | leave hardware. Bind to biometric auth.        |
//  +----------------------------+------------------------------------------------+
//  | BiometricPrompt            | Use BIOMETRIC_STRONG + CryptoObject. The TEE   |
//  |                            | enforces auth, not just the UI.                |
//  +----------------------------+------------------------------------------------+
//  | Secure Networking          | TLS 1.2+, no cleartext, pin certificates,      |
//  |                            | network security config XML.                   |
//  +----------------------------+------------------------------------------------+
//  | Data at Rest               | SQLCipher for DB, EncryptedFile for files,     |
//  |                            | Tink for custom crypto. FBE is not enough.     |
//  +----------------------------+------------------------------------------------+
//  | Tampering Detection        | Signature check + installer check + Play       |
//  |                            | Integrity. All client-side is bypassable.      |
//  +----------------------------+------------------------------------------------+
//  | OWASP Mobile Top 10       | Know all 10. M2 (Insecure Storage) and M3      |
//  |                            | (Insecure Communication) are most common.      |
//  +----------------------------+------------------------------------------------+
//
//  INTERVIEW Q&A:
//  ==============
//
//  Q: What is the difference between ProGuard and R8?
//  A: R8 is Google's replacement for ProGuard, built into Android Gradle Plugin.
//     It's faster, produces smaller output, and supports the same keep-rule syntax.
//     R8 also performs Kotlin-specific optimizations. ProGuard is effectively legacy.
//
//  Q: How does EncryptedSharedPreferences work under the hood?
//  A: It uses a master key stored in Android KeyStore. Keys are encrypted with
//     AES256-SIV (deterministic, allows lookups) and values with AES256-GCM
//     (authenticated encryption with unique IVs). It's a drop-in replacement
//     for regular SharedPreferences.
//
//  Q: Why is CryptoObject important with BiometricPrompt?
//  A: Without CryptoObject, biometric auth is just a UI gate -- an attacker with
//     root can call your success callback directly. CryptoObject binds the auth
//     to a cryptographic key in the TEE; the key is ONLY unlocked after genuine
//     biometric verification at the hardware level.
//
//  Q: Can root detection stop a determined attacker?
//  A: No. Client-side root detection is a speed bump. Magisk Hide / Zygisk can
//     hide root from specific apps. Always combine with server-side attestation
//     (Play Integrity API) and design your security model assuming the client
//     may be compromised.
//
//  Q: What's the difference between TEE and StrongBox?
//  A: TEE (Trusted Execution Environment) is a secure area in the main processor.
//     StrongBox is a SEPARATE dedicated secure element (e.g., Titan M on Pixel).
//     StrongBox provides stronger isolation because it has its own CPU, memory,
//     and storage, making side-channel attacks much harder.
//
//  Q: How do you protect against APK reverse engineering?
//  A: 1) Enable R8 obfuscation. 2) Move sensitive logic to server side.
//     3) Use NDK (C/C++) for critical algorithms (harder to decompile).
//     4) Implement integrity checks. 5) Use Play App Signing.
//     Remember: obfuscation raises the bar but never fully prevents RE.
//
//  Q: What is certificate pinning and why is it important?
//  A: Certificate pinning ensures your app only communicates with servers
//     presenting a specific certificate (or public key hash), preventing
//     man-in-the-middle attacks even if a malicious CA cert is installed.
//     Use OkHttp CertificatePinner or network security config XML.
//
//  Q: Name three things you would check in a security code review.
//  A: 1) Sensitive data not logged to Logcat or stored in plain text.
//     2) All network calls use HTTPS with certificate pinning.
//     3) Exported components (Activities, Services, BroadcastReceivers,
//        ContentProviders) are protected with permissions.


// =====================================================================================
//  Utility Function
// =====================================================================================

/**
 * Computes SHA-256 hash of the input string and returns it as a hexadecimal string.
 * Used throughout the demos for illustrative purposes.
 */
fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val hashBytes = digest.digest(input.toByteArray())
    return hashBytes.joinToString("") { "%02x".format(it) }
}


// =====================================================================================
//  MAIN FUNCTION -- Runnable Demonstrations
// =====================================================================================

fun main() {
    println("=" .repeat(70))
    println("  ANDROID SECURITY OVERVIEW -- Interactive Demonstrations")
    println("=".repeat(70))

    // --- Section 1: ProGuard / R8 ---
    println()
    println("--- Section 1: ProGuard / R8 ---")
    ProGuardR8Demo.showObfuscationConcept()

    // --- Section 2: Root Detection ---
    println()
    println("--- Section 2: Root / Jailbreak Detection ---")
    RootDetectionDemo.demonstrate()

    // --- Section 3: EncryptedSharedPreferences ---
    println()
    println("--- Section 3: EncryptedSharedPreferences ---")
    EncryptedPrefsDemo.demonstrateConcept()

    // --- Section 4: Android KeyStore ---
    println()
    println("--- Section 4: Android KeyStore ---")
    KeyStoreDemo.demonstrateConcept()

    // --- Section 5: Biometric Authentication ---
    println()
    println("--- Section 5: Biometric Authentication ---")
    BiometricDemo.demonstrateConcept()

    // --- Section 6: Secure Networking ---
    println()
    println("--- Section 6: Secure Networking ---")
    SecureNetworkingDemo.demonstrate()

    // --- Section 7: Data at Rest Encryption ---
    println()
    println("--- Section 7: Data at Rest Encryption ---")
    DataAtRestDemo.demonstrate()

    // --- Section 8: Code Tampering Detection ---
    println()
    println("--- Section 8: Code Tampering Detection ---")
    TamperDetectionDemo.demonstrate()

    // --- Section 9: OWASP Mobile Top 10 ---
    println()
    println("--- Section 9: OWASP Mobile Top 10 ---")
    OwaspMobileTop10.printOverview()

    // --- Section 10: Security Checklist ---
    println()
    println("--- Section 10: Security Checklist ---")
    SecurityChecklist.printChecklist()

    // --- Bonus: Cryptographic Hash Demo ---
    println()
    println("--- Bonus: Cryptographic Concepts ---")
    println("  SHA-256 demonstration:")
    val testInputs = listOf("password", "password1", "Password")
    testInputs.forEach { input ->
        val hash = sha256Hex(input)
        println("    \"$input\" -> ${hash.take(32)}...")
    }
    println("  Notice: tiny input changes produce completely different hashes (avalanche effect).")

    println()
    println("  Base64 encoding (NOT encryption!):")
    val secret = "api_key_12345"
    val encoded = Base64.getEncoder().encodeToString(secret.toByteArray())
    val decoded = String(Base64.getDecoder().decode(encoded))
    println("    Original: $secret")
    println("    Base64:   $encoded")
    println("    Decoded:  $decoded")
    println("    WARNING: Base64 is encoding, NOT encryption. Anyone can decode it.")

    println()
    println("=".repeat(70))
    println("  END OF SECURITY OVERVIEW")
    println("  Remember: security is defense-in-depth. No single measure is enough.")
    println("=".repeat(70))
}
