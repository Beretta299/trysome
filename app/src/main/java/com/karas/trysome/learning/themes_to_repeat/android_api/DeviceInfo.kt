package com.karas.trysome.learning.themes_to_repeat.android_api

/**
 * ============================================================
 *  RETRIEVING DEVICE INFORMATION
 * ============================================================
 *
 * Main sources of device information in Android:
 *
 * 1. Build class — static device info (no permissions needed)
 *    Build.MODEL          — "Pixel 7"
 *    Build.MANUFACTURER   — "Google"
 *    Build.BRAND          — "google"
 *    Build.DEVICE         — "panther"
 *    Build.PRODUCT        — "panther"
 *    Build.HARDWARE       — "tensor"
 *    Build.VERSION.SDK_INT     — 34 (API level)
 *    Build.VERSION.RELEASE     — "14" (user-visible version)
 *    Build.VERSION.CODENAME    — "REL" (or preview name)
 *
 * 2. Settings.Secure — unique identifiers
 *    ANDROID_ID — 64-bit hex string, unique per app+device combination
 *                 Resets on factory reset. Different per app since Android 8.
 *
 * 3. TelephonyManager — phone/network info (needs permissions)
 *    IMEI — READ_PHONE_STATE permission, RESTRICTED since Android 10 (Q)
 *           Non-resettable identifiers are heavily limited for privacy.
 *
 * 4. DisplayMetrics — screen info
 *    density, densityDpi, widthPixels, heightPixels
 *
 * 5. PackageManager — app info
 *    getInstalledPackages(), getPackageInfo()
 *    Note: Android 11+ package visibility restrictions
 *
 * Privacy restrictions timeline:
 *   Android 6  — runtime permissions for phone state
 *   Android 8  — ANDROID_ID is per-app (not per-device)
 *   Android 10 — IMEI/serial number restricted to device owner apps
 *   Android 11 — package visibility restrictions (need <queries>)
 *   Android 12 — Bluetooth/WiFi MAC address randomization
 *
 * Best practice for analytics:
 *   Use ANDROID_ID or Firebase Installation ID.
 *   NEVER use IMEI, MAC address, or hardware serial for tracking.
 *
 * Interview one-liner:
 *   "Use Build class for static device info (model, OS version) without permissions.
 *    For unique identification, use ANDROID_ID (per-app since Android 8). Hardware
 *    identifiers like IMEI are restricted since Android 10 for privacy."
 */

// ---- BUILD CLASS (no permissions needed) ----

/*
fun getDeviceInfo(): Map<String, String> {
    return mapOf(
        "model" to Build.MODEL,                    // "Pixel 7"
        "manufacturer" to Build.MANUFACTURER,       // "Google"
        "brand" to Build.BRAND,                     // "google"
        "apiLevel" to Build.VERSION.SDK_INT.toString(),  // "34"
        "osVersion" to Build.VERSION.RELEASE,       // "14"
        "device" to Build.DEVICE,                   // "panther"
        "hardware" to Build.HARDWARE                // "tensor"
    )
}
*/


// ---- ANDROID_ID ----

/*
fun getAndroidId(context: Context): String {
    return Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ANDROID_ID
    )
    // Returns: 64-bit hex string like "9c3f2a1b5d7e8f0c"
    // Unique per app signing key + device combination (Android 8+)
    // Resets on factory reset
}
*/


// ---- DISPLAY METRICS ----

/*
fun getScreenInfo(context: Context): Map<String, Any> {
    val metrics = context.resources.displayMetrics
    return mapOf(
        "widthPx" to metrics.widthPixels,       // 1080
        "heightPx" to metrics.heightPixels,      // 2400
        "density" to metrics.density,             // 2.75
        "densityDpi" to metrics.densityDpi        // 440
    )
}

// Modern way (API 30+):
fun getScreenInfoModern(activity: Activity) {
    val windowMetrics = activity.windowManager.currentWindowMetrics
    val bounds = windowMetrics.bounds
    val width = bounds.width()
    val height = bounds.height()
}
*/


// ---- TELEPHONY MANAGER (restricted) ----

/*
// Requires: <uses-permission android:name="android.permission.READ_PHONE_STATE"/>
// WARNING: getImei() throws SecurityException on Android 10+ for non-owner apps
fun getPhoneInfo(context: Context): String? {
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    return try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            tm.imei  // only works below Android 10
        } else {
            null  // restricted — use ANDROID_ID instead
        }
    } catch (e: SecurityException) {
        null
    }
}
*/


// ---- PACKAGE MANAGER ----

/*
// Check if an app is installed (Android 11+ needs <queries> in manifest)
fun isAppInstalled(context: Context, packageName: String): Boolean {
    return try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}

// Get your own app version
fun getAppVersion(context: Context): String {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return info.versionName ?: "unknown"
}
*/
