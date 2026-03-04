package com.karas.trysome.learning.themes_to_repeat.android_core

/**
 * ============================================================
 *  Q4: FOREGROUND SERVICE vs BACKGROUND SERVICE
 * ============================================================
 *
 * Foreground Service:
 *   - MUST show a persistent notification (mandatory)
 *   - Tells system: "the user is aware this work is happening"
 *   - System almost never kills it — high priority
 *   - Use cases: music playback, GPS navigation, file download, ongoing call
 *   - Since Android 14: must declare foregroundServiceType in manifest
 *
 * Background Service:
 *   - No notification required — invisible to user
 *   - System CAN kill it anytime when memory is low
 *   - Since Android 8 (Oreo): heavy restrictions — stopped ~1 min after app goes to background
 *   - Since Android 12: can't start foreground services from background (with exceptions)
 *
 * Modern replacements for background services:
 *   +-------------------------+---------------------+------------------+
 *   | Need                    | Old way             | Modern way       |
 *   +-------------------------+---------------------+------------------+
 *   | One-time background task| Background Service  | WorkManager      |
 *   | Periodic task           | AlarmManager+Service| WorkManager      |
 *   | User-visible ongoing    | Foreground Service  | Foreground Svc   |
 *   | Short immediate task    | Service             | Coroutines       |
 *   | Exact timing            | AlarmManager        | AlarmManager     |
 *   +-------------------------+---------------------+------------------+
 *
 * Interview one-liner:
 *   "A foreground service must display a persistent notification, has high priority,
 *    and the system won't kill it. A background service is invisible and can be killed
 *    freely — since Android 8+ they're heavily restricted and mostly replaced by WorkManager."
 */

// Example foreground service:
// class MusicService : Service() {
//     override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//         val notification = buildNotification()
//         startForeground(NOTIFICATION_ID, notification)  // mandatory
//         return START_STICKY
//     }
// }
