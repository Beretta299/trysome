package com.karas.trysome.learning.themes_to_repeat.android_api

/**
 * ============================================================
 *  OTHER NATIVE ANDROID FEATURES
 * ============================================================
 *
 * This file covers commonly asked native Android APIs:
 *   1. Runtime Permissions
 *   2. BroadcastReceiver
 *   3. ContentProvider
 *   4. SharedPreferences / DataStore
 *   5. Sensors
 *
 * Interview one-liner:
 *   "Android provides system APIs through Context and system services. Key native
 *    features include runtime permissions (API 23+), BroadcastReceivers for system
 *    events, ContentProviders for cross-app data sharing, and DataStore as the
 *    modern replacement for SharedPreferences."
 */


// ==============================
//  1. RUNTIME PERMISSIONS
// ==============================

/**
 * Since Android 6 (API 23), dangerous permissions must be requested at runtime.
 *
 * Permission types:
 *   Normal — granted automatically (INTERNET, ACCESS_NETWORK_STATE)
 *   Dangerous — must ask user (CAMERA, LOCATION, READ_CONTACTS)
 *   Special — need separate flow (SYSTEM_ALERT_WINDOW, WRITE_SETTINGS)
 *
 * Flow:
 *   1. Check: ContextCompat.checkSelfPermission()
 *   2. Explain: shouldShowRequestPermissionRationale() — show why you need it
 *   3. Request: ActivityCompat.requestPermissions() or registerForActivityResult()
 *   4. Handle: onRequestPermissionsResult() or callback
 *
 * Modern way — Activity Result API:
 */

/*
// In Activity or Fragment:
private val cameraPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
) { isGranted ->
    if (isGranted) {
        openCamera()
    } else {
        showPermissionDeniedMessage()
    }
}

fun requestCamera() {
    when {
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED -> {
            openCamera()  // already granted
        }
        shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
            showRationaleDialog()  // explain why you need it
        }
        else -> {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
}
*/


// ==============================
//  2. BROADCAST RECEIVER
// ==============================

/**
 * Receives system-wide or app-wide broadcast messages.
 *
 * Common system broadcasts:
 *   ACTION_BOOT_COMPLETED — device finished booting
 *   ACTION_BATTERY_LOW — battery is low
 *   ACTION_AIRPLANE_MODE_CHANGED — airplane mode toggled
 *   ACTION_POWER_CONNECTED/DISCONNECTED — charger state
 *
 * Two registration types:
 *   Static — in AndroidManifest.xml (survives app death, limited since Android 8)
 *   Dynamic — in code with registerReceiver() (only while component is alive)
 *
 * Android 8+ restriction:
 *   Most implicit broadcasts can't be received via static registration.
 *   Must use dynamic registration or explicit broadcasts.
 */

/*
// Dynamic registration:
class MainActivity : AppCompatActivity() {
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            println("Battery level: $level%")
        }
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(batteryReceiver)  // always unregister!
    }
}

// Sending a local broadcast (within your app):
// Use LocalBroadcastManager (deprecated) or better: SharedFlow / EventBus
*/


// ==============================
//  3. CONTENT PROVIDER
// ==============================

/**
 * Mechanism for sharing structured data between apps.
 * Uses URI-based addressing: content://authority/path/id
 *
 * Examples:
 *   ContactsContract — access contacts
 *   MediaStore — access photos, videos, audio
 *   CalendarContract — access calendar events
 *
 * Operations: query(), insert(), update(), delete() via ContentResolver
 */

/*
// Reading contacts:
fun getContacts(context: Context): List<String> {
    val contacts = mutableListOf<String>()
    val cursor = context.contentResolver.query(
        ContactsContract.Contacts.CONTENT_URI,
        arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
        null, null, null
    )
    cursor?.use {
        while (it.moveToNext()) {
            contacts.add(it.getString(0))
        }
    }
    return contacts
}
*/


// ==============================
//  4. SHARED PREFERENCES / DATASTORE
// ==============================

/**
 * SharedPreferences — key-value storage (XML file on disk)
 *   Simple but has issues: not type-safe, blocking I/O on main thread,
 *   no error signaling, no transactional API.
 *
 * DataStore (modern replacement):
 *   Preferences DataStore — key-value (like SharedPrefs but better)
 *   Proto DataStore — typed objects using Protocol Buffers
 *   Benefits: coroutine-based, Flow API, type safety, no blocking I/O
 */

/*
// SharedPreferences (old way):
val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
prefs.edit().putString("username", "Alice").apply()  // async
val name = prefs.getString("username", "default")

// DataStore (modern way):
val Context.dataStore by preferencesDataStore(name = "settings")
val USERNAME_KEY = stringPreferencesKey("username")

// Write:
suspend fun saveUsername(context: Context, name: String) {
    context.dataStore.edit { prefs ->
        prefs[USERNAME_KEY] = name
    }
}

// Read (returns Flow):
fun getUsername(context: Context): Flow<String> {
    return context.dataStore.data.map { prefs ->
        prefs[USERNAME_KEY] ?: "default"
    }
}
*/


// ==============================
//  5. SENSORS
// ==============================

/**
 * SensorManager provides access to device sensors.
 * Common sensors: accelerometer, gyroscope, light, proximity, step counter.
 */

/*
class SensorActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
}
*/
