package com.karas.trysome.learning.design_patterns.structural

/**
 * =====================================================
 * FACADE PATTERN
 * =====================================================
 *
 * PROBLEM: A complex subsystem has many classes with intricate interactions.
 * Clients need a simple way to use it without understanding all the details.
 *
 * SOLUTION: Provide a unified, simplified interface to the subsystem.
 * The facade delegates to the appropriate subsystem components internally.
 *
 * ANALOGY: A hotel concierge — you say "I need a restaurant reservation,
 * airport transfer, and theater tickets." The concierge handles all the
 * complex coordination behind the scenes.
 *
 * ANDROID: Retrofit is a facade over OkHttp + converters + call adapters.
 * MediaPlayer is a facade over complex audio/video decoding subsystems.
 */

// =====================================================
// 1. COMPLEX SUBSYSTEM — Multiple interacting components
// =====================================================

// Subsystem: User authentication
class AuthManager {
    private var currentUser: String? = null

    fun login(username: String, password: String): Boolean {
        println("  [Auth] Validating credentials for $username...")
        currentUser = username
        return true
    }

    fun isLoggedIn(): Boolean = currentUser != null
    fun getCurrentUser(): String? = currentUser

    fun logout() {
        println("  [Auth] Logging out ${currentUser}...")
        currentUser = null
    }
}

// Subsystem: Database operations
class DatabaseManager {
    private val data = mutableMapOf<String, String>()

    fun connect() {
        println("  [DB] Connecting to database...")
    }

    fun save(key: String, value: String) {
        data[key] = value
        println("  [DB] Saved: $key = $value")
    }

    fun load(key: String): String? {
        val value = data[key]
        println("  [DB] Loaded: $key = $value")
        return value
    }

    fun disconnect() {
        println("  [DB] Disconnecting...")
    }
}

// Subsystem: Analytics tracking
class AnalyticsManager {
    fun track(event: String, data: Map<String, String> = emptyMap()) {
        println("  [Analytics] Event: $event, data: $data")
    }
}

// Subsystem: Push notification registration
class PushManager {
    fun registerDevice(userId: String) {
        println("  [Push] Registering device for user $userId")
    }

    fun unregisterDevice() {
        println("  [Push] Unregistering device")
    }
}

// =====================================================
// 2. FACADE — Simplified interface
// =====================================================

/**
 * The facade provides simple methods that orchestrate
 * the complex interactions between subsystems.
 */
class AppFacade(
    private val auth: AuthManager = AuthManager(),
    private val db: DatabaseManager = DatabaseManager(),
    private val analytics: AnalyticsManager = AnalyticsManager(),
    private val push: PushManager = PushManager()
) {
    /**
     * Login: coordinates auth, database, analytics, and push registration.
     * Client just calls one method instead of managing 4 subsystems.
     */
    fun login(username: String, password: String): Boolean {
        println("AppFacade: Starting login flow...")

        // 1. Connect to database
        db.connect()

        // 2. Authenticate
        val success = auth.login(username, password)
        if (!success) {
            analytics.track("login_failed", mapOf("username" to username))
            return false
        }

        // 3. Save session
        db.save("session_user", username)

        // 4. Track analytics
        analytics.track("login_success", mapOf("username" to username))

        // 5. Register for push notifications
        push.registerDevice(username)

        println("AppFacade: Login complete!\n")
        return true
    }

    fun logout() {
        println("AppFacade: Starting logout flow...")
        val user = auth.getCurrentUser() ?: return

        analytics.track("logout", mapOf("username" to user))
        push.unregisterDevice()
        auth.logout()
        db.disconnect()

        println("AppFacade: Logout complete!\n")
    }

    fun getUserProfile(): String {
        return if (auth.isLoggedIn()) {
            val user = auth.getCurrentUser()!!
            analytics.track("profile_viewed")
            "Profile: $user"
        } else {
            "Not logged in"
        }
    }
}

// =====================================================
// 3. PRACTICAL EXAMPLE — Media playback facade
// =====================================================

// Complex media subsystem components
class AudioDecoder {
    fun decode(file: String): String {
        println("  [Audio] Decoding $file...")
        return "decoded_audio_data"
    }
}

class VideoDecoder {
    fun decode(file: String): String {
        println("  [Video] Decoding $file...")
        return "decoded_video_data"
    }
}

class AudioRenderer {
    fun render(data: String) = println("  [Audio] Playing audio...")
}

class VideoRenderer {
    fun render(data: String) = println("  [Video] Rendering video...")
}

class SubtitleLoader {
    fun load(file: String): String? {
        println("  [Subs] Loading subtitles for $file...")
        return "subtitle_data"
    }
}

// Facade — simple play/pause/stop interface
class MediaPlayerFacade {
    private val audioDecoder = AudioDecoder()
    private val videoDecoder = VideoDecoder()
    private val audioRenderer = AudioRenderer()
    private val videoRenderer = VideoRenderer()
    private val subtitleLoader = SubtitleLoader()

    fun play(file: String) {
        println("MediaPlayer: Playing $file")
        val audio = audioDecoder.decode(file)
        val video = videoDecoder.decode(file)
        subtitleLoader.load(file)
        audioRenderer.render(audio)
        videoRenderer.render(video)
        println("MediaPlayer: Playback started\n")
    }

    fun stop() {
        println("MediaPlayer: Stopped")
    }
}

/**
 * ANDROID USE CASES:
 *
 * 1. Retrofit: Facade over OkHttp, Gson/Moshi converters, RxJava/Coroutine adapters
 * 2. MediaPlayer: Facade over audio/video decoding, rendering, buffering
 * 3. Glide/Coil: Facade over HTTP fetching, caching, decoding, transformation
 * 4. WorkManager: Facade over JobScheduler, AlarmManager, BroadcastReceiver
 *
 * INTERVIEW TIP:
 * Q: "What's the difference between Adapter and Facade?"
 * A: Adapter converts ONE interface to ANOTHER (1:1 mapping).
 *    Facade simplifies a COMPLEX SUBSYSTEM into a simple interface (many:1).
 *    Adapter wraps ONE object, Facade coordinates MANY objects.
 */

fun main() {
    println("=== App Facade ===")
    val app = AppFacade()
    app.login("alice", "password123")
    println(app.getUserProfile())
    app.logout()

    println("=== Media Player Facade ===")
    val player = MediaPlayerFacade()
    player.play("movie.mp4")
    player.stop()
}
