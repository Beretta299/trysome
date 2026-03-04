package com.karas.trysome.learning.themes_to_repeat.frameworks_sdks

/**
 * ============================================================
 *  INTERCOM — In-App Messaging & Customer Support SDK
 * ============================================================
 *
 * What is Intercom?
 *   A customer messaging platform that provides in-app chat, help center,
 *   push notifications, and product tours directly inside your app.
 *
 * Key features:
 *
 *   1. Messenger — in-app chat
 *      - Real-time messaging with support agents
 *      - Bot conversations (automated flows)
 *      - Rich messages (images, buttons, carousels)
 *      - Conversation history persists
 *
 *   2. Help Center — self-service articles
 *      - Searchable knowledge base inside the app
 *      - Users can find answers without contacting support
 *      - Articles managed in Intercom dashboard
 *
 *   3. User Identity — tracking users
 *      - Identified users (logged in) — registered with userId or email
 *      - Unidentified users (anonymous) — tracked by device
 *      - Custom attributes: plan, subscription, device info
 *      - Events: track user actions for targeting
 *
 *   4. Push Notifications
 *      - Intercom can send push notifications for new messages
 *      - Integrates with FCM (Firebase Cloud Messaging)
 *      - Must forward FCM tokens to Intercom SDK
 *
 *   5. Carousels & Product Tours
 *      - Onboarding flows shown to new users
 *      - Targeted based on user attributes/events
 *      - Configured in Intercom dashboard (no code changes)
 *
 * Integration flow:
 *   1. Add SDK dependency
 *   2. Initialize with API key + App ID in Application.onCreate()
 *   3. Register user (identified or unidentified)
 *   4. Present messenger/help center when needed
 *   5. Handle push notifications
 *
 * Interview one-liner:
 *   "Intercom provides in-app messaging (chat with support or bots), a help center
 *    for self-service articles, and push notifications. Users can be identified
 *    (with userId) or anonymous. Configuration is mostly done in the dashboard."
 */

// ---- INITIALIZATION ----

/*
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        Intercom.initialize(this, "API_KEY", "APP_ID")
    }
}
*/


// ---- USER REGISTRATION ----

/*
// Identified user (after login):
fun registerUser(userId: String, email: String, name: String) {
    val registration = Registration.create()
        .withUserId(userId)
        .withEmail(email)

    Intercom.client().registerIdentifiedUser(registration)

    // Update user attributes:
    val userAttributes = UserAttributes.Builder()
        .withName(name)
        .withCustomAttribute("plan", "premium")
        .withCustomAttribute("signup_date", "2024-01-15")
        .build()

    Intercom.client().updateUser(userAttributes)
}

// Unidentified user (before login):
fun registerAnonymous() {
    Intercom.client().registerUnidentifiedUser()
}

// Logout:
fun logout() {
    Intercom.client().logout()
}
*/


// ---- PRESENTING UI ----

/*
// Open messenger (chat):
Intercom.client().displayMessenger()

// Open help center:
Intercom.client().displayHelpCenter()

// Open specific help center collection:
Intercom.client().displayHelpCenterCollections(listOf("collection_id_1"))

// Show message composer with pre-filled text:
Intercom.client().displayMessageComposer("I need help with my order")
*/


// ---- TRACKING EVENTS ----

/*
// Track custom events for targeting:
Intercom.client().logEvent("purchased_item", mapOf(
    "item_name" to "Premium Plan",
    "price" to 9.99,
    "currency" to "USD"
))

// Intercom dashboard can then target users who "purchased_item"
*/


// ---- PUSH NOTIFICATIONS (FCM) ----

/*
class MyFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        Intercom.client().sendTokenToIntercom(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (Intercom.client().isIntercomPush(message.data)) {
            Intercom.client().handlePush(application, message.data)
        } else {
            // Handle your own push notification
        }
    }
}
*/


// ---- UNREAD CONVERSATION COUNT ----

/*
// Observe unread count to show badge:
Intercom.client().addUnreadConversationCountListener { count ->
    updateBadge(count)  // show "3" on chat icon
}
*/
