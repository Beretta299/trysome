package com.karas.trysome.learning.themes_to_repeat.android_api

/**
 * ============================================================
 *  ANDROID NOTIFICATIONS
 * ============================================================
 *
 * Core concept:
 *   Notifications are messages displayed outside the app's UI.
 *   Since Android 8 (Oreo, API 26), every notification MUST belong to a channel.
 *
 * Key components:
 *   1. NotificationChannel — category of notifications (required API 26+)
 *   2. NotificationCompat.Builder — builds the notification
 *   3. NotificationManager — system service that shows/cancels notifications
 *   4. PendingIntent — action to perform when notification is tapped
 *
 * Importance levels (channel property):
 *   IMPORTANCE_HIGH    — sound + heads-up popup
 *   IMPORTANCE_DEFAULT — sound, no popup
 *   IMPORTANCE_LOW     — no sound, appears in shade
 *   IMPORTANCE_MIN     — no sound, no visual interruption
 *
 * PendingIntent:
 *   A token given to another app (system) to perform an action on your behalf.
 *   Flags (API 31+, must specify mutability):
 *     FLAG_IMMUTABLE  — the intent can't be modified (preferred, more secure)
 *     FLAG_MUTABLE    — needed when intent needs to be modified (e.g., reply action)
 *     FLAG_UPDATE_CURRENT — update existing PendingIntent with new extras
 *     FLAG_ONE_SHOT   — can only be used once
 *
 * Android 13+ (API 33):
 *   Must request POST_NOTIFICATIONS runtime permission.
 *
 * Interview one-liner:
 *   "Since Android 8, notifications require a channel that defines importance level
 *    and behavior. You build them with NotificationCompat.Builder, attach a PendingIntent
 *    for tap actions, and since Android 13 you need POST_NOTIFICATIONS runtime permission."
 */

// ---- STEP 1: CREATE NOTIFICATION CHANNEL (do once, e.g., in Application.onCreate) ----

/*
fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            "messages_channel",                     // unique ID
            "Messages",                              // user-visible name
            NotificationManager.IMPORTANCE_HIGH      // importance level
        ).apply {
            description = "Notifications for new messages"
            enableLights(true)
            lightColor = Color.BLUE
            enableVibration(true)
        }

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }
}
*/


// ---- STEP 2: BUILD AND SHOW NOTIFICATION ----

/*
fun showNotification(context: Context) {
    // PendingIntent — what happens when user taps the notification
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_IMMUTABLE  // required API 31+
    )

    // Build the notification
    val notification = NotificationCompat.Builder(context, "messages_channel")
        .setSmallIcon(R.drawable.ic_notification)       // required
        .setContentTitle("New Message")                  // title
        .setContentText("You have a new message from Alice")  // body
        .setPriority(NotificationCompat.PRIORITY_HIGH)   // for pre-Oreo devices
        .setContentIntent(pendingIntent)                 // tap action
        .setAutoCancel(true)                             // dismiss on tap
        .build()

    // Show it
    NotificationManagerCompat.from(context).notify(1001, notification)
}
*/


// ---- NOTIFICATION STYLES ----

/*
// Big Text Style — expandable text
NotificationCompat.Builder(context, channelId)
    .setStyle(NotificationCompat.BigTextStyle()
        .bigText("This is a very long message that will be shown when expanded...")
        .setBigContentTitle("Expanded Title")
    )

// Inbox Style — multiple lines (like email list)
NotificationCompat.Builder(context, channelId)
    .setStyle(NotificationCompat.InboxStyle()
        .addLine("Message from Alice")
        .addLine("Message from Bob")
        .addLine("Message from Charlie")
        .setBigContentTitle("3 new messages")
    )

// Big Picture Style — shows an image
NotificationCompat.Builder(context, channelId)
    .setStyle(NotificationCompat.BigPictureStyle()
        .bigPicture(bitmap)
        .bigLargeIcon(null as Bitmap?)  // hide large icon when expanded
    )
*/


// ---- ACTION BUTTONS ----

/*
val replyIntent = PendingIntent.getBroadcast(context, 0, replyIntent, PendingIntent.FLAG_MUTABLE)
val replyAction = NotificationCompat.Action.Builder(
    R.drawable.ic_reply, "Reply", replyIntent
).build()

NotificationCompat.Builder(context, channelId)
    .addAction(replyAction)
*/


// ---- REQUESTING PERMISSION (Android 13+) ----

/*
// In Activity or Fragment:
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED
    ) {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_CODE_NOTIFICATION
        )
    }
}
*/
