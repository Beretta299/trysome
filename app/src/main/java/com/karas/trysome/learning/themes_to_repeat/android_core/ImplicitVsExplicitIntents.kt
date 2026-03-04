package com.karas.trysome.learning.themes_to_repeat.android_core

/**
 * ============================================================
 *  Q8: IMPLICIT vs EXPLICIT INTENTS
 * ============================================================
 *
 * Explicit Intent:
 *   - Specify EXACTLY which component (class) to start
 *   - Used for navigation within your own app
 *   - Safe — you control the target
 *   - Example: Intent(this, ProfileActivity::class.java)
 *
 * Implicit Intent:
 *   - Declare an ACTION you want performed, system finds a matching component
 *   - System checks all apps' intent filters in their manifests
 *   - If multiple apps match — user sees a chooser dialog
 *   - If none match — CRASHES with ActivityNotFoundException
 *   - Example: Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com"))
 *
 * Comparison:
 *   +------------+-----------------+----------------------------+
 *   |            | Explicit        | Implicit                   |
 *   +------------+-----------------+----------------------------+
 *   | Target     | Specific class  | Action/category/data       |
 *   | Use case   | Within your app | Cross-app communication    |
 *   | Security   | Safe            | Can be intercepted         |
 *   | Failure    | Low risk        | Can crash if no handler    |
 *   +------------+-----------------+----------------------------+
 *
 * Security note (Android 11+, API 30):
 *   Must declare which apps you want to query in <queries> in manifest.
 *   Package visibility restrictions — can't discover all apps anymore.
 *
 * Interview one-liner:
 *   "Explicit intents target a specific component by class name — used inside your app.
 *    Implicit intents declare an action and let the system resolve which app handles it —
 *    used for cross-app interactions like sharing, opening URLs, or sending emails."
 */

// Explicit:
// val intent = Intent(this, ProfileActivity::class.java)
// intent.putExtra("userId", 123)
// startActivity(intent)

// Implicit:
// val intent = Intent(Intent.ACTION_SEND).apply {
//     type = "text/plain"
//     putExtra(Intent.EXTRA_TEXT, "Hello!")
// }
// startActivity(Intent.createChooser(intent, "Share via"))
