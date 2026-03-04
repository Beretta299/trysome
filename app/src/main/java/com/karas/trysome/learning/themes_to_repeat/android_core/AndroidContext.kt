package com.karas.trysome.learning.themes_to_repeat.android_core

/**
 * ============================================================
 *  Q10: CONTEXT IN ANDROID
 * ============================================================
 *
 * What is Context?
 *   An abstract class that provides access to application-specific resources
 *   and classes. It's the "bridge" between your code and the Android system.
 *   Almost everything in Android needs a Context.
 *
 * Context hierarchy:
 *   Context (abstract)
 *   ├── ContextWrapper
 *   │   ├── Application        ← app-wide, singleton, lives as long as the process
 *   │   ├── Activity            ← tied to a screen, destroyed on config change
 *   │   ├── Service             ← tied to a service lifecycle
 *   │   └── ContextThemeWrapper
 *   │       └── Activity        ← Activity also extends this (has theme info)
 *
 * Two main types:
 *
 *   1. Application Context — applicationContext
 *      - Lives as long as the app process
 *      - Safe to hold long-term references
 *      - Does NOT have theme/UI info
 *      - Use for: singletons, repositories, database, SharedPreferences
 *
 *   2. Activity Context — this (inside Activity)
 *      - Tied to Activity lifecycle — destroyed on rotation/finish
 *      - HAS theme/UI information
 *      - Use for: inflating views, dialogs, toasts, starting activities
 *      - DANGER: holding a reference to it causes memory leaks
 *
 * When to use which:
 *   +---------------------------+--------------+------------------+
 *   | Operation                 | Application  | Activity         |
 *   +---------------------------+--------------+------------------+
 *   | Start an Activity         | Yes*         | Yes              |
 *   | Show a Dialog             | No           | Yes              |
 *   | Inflate a layout          | Yes (no theme)| Yes (with theme)|
 *   | Access resources          | Yes          | Yes              |
 *   | SharedPreferences         | Yes          | Yes              |
 *   | Start a Service           | Yes          | Yes              |
 *   | Send a Broadcast          | Yes          | Yes              |
 *   | Register BroadcastReceiver| Yes          | Yes              |
 *   | Database / Room           | Yes          | Avoid            |
 *   | Singleton / Repository    | Yes          | NEVER            |
 *   +---------------------------+--------------+------------------+
 *   * Starting Activity from Application context requires FLAG_ACTIVITY_NEW_TASK
 *
 * Common use cases (interview answer — "name two"):
 *   1. Starting activities/services: context.startActivity(intent)
 *   2. Accessing resources: context.getString(R.string.app_name)
 *   3. Getting system services: context.getSystemService(CONNECTIVITY_SERVICE)
 *   4. Accessing SharedPreferences: context.getSharedPreferences("prefs", MODE_PRIVATE)
 *   5. Inflating views: LayoutInflater.from(context).inflate(...)
 *
 * Memory leak danger:
 *   If a long-lived object (singleton, static field, background thread) holds
 *   a reference to an Activity context, the Activity can't be garbage collected
 *   even after it's destroyed → MEMORY LEAK.
 *
 *   Fix: Use applicationContext for anything that outlives an Activity.
 *
 * Interview one-liner:
 *   "Context provides access to application resources and system services. There
 *    are two main types: Application context (long-lived, safe for singletons)
 *    and Activity context (has theme info, but can cause memory leaks if held
 *    by long-lived objects)."
 */

// ---- MEMORY LEAK EXAMPLE (BAD) ----

/*
// WRONG — singleton holds Activity context → memory leak!
object Analytics {
    private lateinit var context: Context

    fun init(context: Context) {
        this.context = context  // if Activity is passed, it leaks!
    }
}

// CORRECT — use Application context
object Analytics {
    private lateinit var context: Context

    fun init(context: Context) {
        this.context = context.applicationContext  // safe!
    }
}
*/


// ---- ACCESSING RESOURCES ----

/*
// Strings
val appName = context.getString(R.string.app_name)

// Colors
val color = ContextCompat.getColor(context, R.color.primary)

// Drawables
val icon = ContextCompat.getDrawable(context, R.drawable.ic_launcher)

// Dimensions
val padding = context.resources.getDimensionPixelSize(R.dimen.padding)
*/


// ---- SYSTEM SERVICES ----

/*
// Connectivity
val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
        as ConnectivityManager

// Notifications
val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
        as NotificationManager

// Alarm
val alarmManager = context.getSystemService(Context.ALARM_SERVICE)
        as AlarmManager

// Vibrator
val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE)
        as Vibrator
*/


// ---- HILT / DI AND CONTEXT ----

/*
// In Hilt, you get context via qualifiers:
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "db").build()
    }

    // @ActivityContext — use only in ActivityComponent scoped dependencies
}
*/
