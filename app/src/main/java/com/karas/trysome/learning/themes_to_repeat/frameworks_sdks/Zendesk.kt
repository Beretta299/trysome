package com.karas.trysome.learning.themes_to_repeat.frameworks_sdks

/**
 * ============================================================
 *  ZENDESK — Customer Support & Ticketing SDK
 * ============================================================
 *
 * What is Zendesk?
 *   A customer service platform providing ticketing, live chat,
 *   help center (knowledge base), and messaging — all embeddable in your app.
 *
 * SDK flavors (Android):
 *
 *   1. Zendesk Messaging SDK (modern, recommended)
 *      - Persistent conversations (like chat apps)
 *      - Bot integration (Answer Bot)
 *      - Rich messages (carousels, quick replies)
 *      - Proactive messages from agents
 *
 *   2. Support SDK (classic)
 *      - Ticket-based: user submits a ticket, gets email replies
 *      - Help Center: browse/search knowledge base articles
 *      - Request list: view submitted tickets and status
 *
 *   3. Chat SDK (classic, being replaced by Messaging)
 *      - Real-time live chat with agents
 *      - Typing indicators, file attachments
 *      - Pre-chat form, offline form
 *
 * User identity:
 *   Anonymous — no login required, Zendesk assigns a visitor ID
 *   Authenticated (JWT) — your backend generates a JWT token,
 *     SDK uses it to identify the user. More secure, persists across devices.
 *
 * Help Center:
 *   - Articles organized in Sections and Categories
 *   - Full-text search within the app
 *   - Users can submit tickets if article doesn't help
 *   - Content managed in Zendesk admin dashboard
 *
 * Push notifications:
 *   - Zendesk sends pushes when agent replies to a conversation
 *   - Integrates with FCM
 *   - Must register device token with Zendesk SDK
 *
 * Interview one-liner:
 *   "Zendesk provides in-app customer support via messaging (persistent chat with bots),
 *    ticketing (submit and track requests), and help center (searchable knowledge base).
 *    Users can be anonymous or authenticated via JWT."
 */

// ---- MESSAGING SDK INITIALIZATION ----

/*
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        Zendesk.initialize(
            this,
            "CHANNEL_KEY",   // from Zendesk admin
        )
    }
}
*/


// ---- SHOWING MESSAGING ----

/*
// Open messaging conversation:
fun openMessaging(context: Context) {
    Zendesk.instance.messaging.showMessaging(context)
}

// With authentication (JWT):
fun authenticateUser(jwtToken: String) {
    Zendesk.instance.loginUser(jwtToken) { result ->
        when (result) {
            is ZendeskResult.Success -> { /* authenticated */ }
            is ZendeskResult.Failure -> { /* handle error */ }
        }
    }
}

fun logoutUser() {
    Zendesk.instance.logoutUser { result -> }
}
*/


// ---- SUPPORT SDK (classic tickets) ----

/*
// Initialize Support SDK:
Support.initialize(
    Zendesk.instance,
    Identity.createAnonymous("user_name", "user@email.com")
)

// Show Help Center:
HelpCenterActivity.builder()
    .withArticlesForCategoryIds(listOf(123L, 456L))
    .show(context)

// Show ticket creation:
RequestActivity.builder()
    .withRequestSubject("Payment Issue")
    .withTags(listOf("android", "payment"))
    .show(context)

// Show user's tickets:
RequestListActivity.builder()
    .show(context)
*/


// ---- PUSH NOTIFICATIONS ----

/*
class MyFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        // Register with Zendesk
        PushNotifications.register(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // Check if it's a Zendesk notification
        val intent = PushNotifications.getIntent(message.data)
        if (intent != null) {
            // It's a Zendesk notification — show it
            showZendeskNotification(intent)
        }
    }
}
*/
