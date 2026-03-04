package com.karas.trysome.learning.themes_to_repeat.android_api

/**
 * ============================================================
 *  CHECKING CONNECTION STATUS
 * ============================================================
 *
 * Key classes:
 *   ConnectivityManager — system service for network state
 *   NetworkCallback     — listener for real-time connectivity changes
 *   NetworkCapabilities — describes what a network can do
 *
 * Evolution:
 *   OLD (deprecated API 29): getActiveNetworkInfo()?.isConnected
 *   NEW (API 23+): getActiveNetwork() + getNetworkCapabilities()
 *   BEST: Register NetworkCallback for reactive updates
 *
 * NetworkCapabilities constants:
 *   NET_CAPABILITY_INTERNET    — network can reach the internet
 *   NET_CAPABILITY_VALIDATED   — network has been validated (actually works)
 *   TRANSPORT_WIFI             — connected via WiFi
 *   TRANSPORT_CELLULAR         — connected via mobile data
 *   TRANSPORT_ETHERNET         — connected via ethernet
 *   TRANSPORT_VPN              — connected via VPN
 *
 * Required permission:
 *   <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE"/>
 *
 * Best practice:
 *   Use NetworkCallback (reactive) instead of polling.
 *   Always check NET_CAPABILITY_VALIDATED, not just INTERNET.
 *   INTERNET means the network claims to have internet;
 *   VALIDATED means it was actually tested and works.
 *
 * Interview one-liner:
 *   "Use ConnectivityManager.getActiveNetwork() with getNetworkCapabilities() to
 *    check current state, or register a NetworkCallback for real-time changes.
 *    Always check NET_CAPABILITY_VALIDATED — not just INTERNET — to confirm
 *    the connection actually works."
 */

// ---- ONE-TIME CHECK (modern way, API 23+) ----

/*
fun isNetworkAvailable(context: Context): Boolean {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as ConnectivityManager

    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

fun isWifi(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val capabilities = cm.getNetworkCapabilities(network) ?: return false
    return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
}
*/


// ---- REACTIVE APPROACH WITH NetworkCallback (recommended) ----

/*
class NetworkMonitor(context: Context) {

    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as ConnectivityManager

    // StateFlow for observing in ViewModel/UI
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {

        // Called when a network becomes available
        override fun onAvailable(network: Network) {
            _isConnected.value = true
        }

        // Called when a network loses internet capability
        override fun onLost(network: Network) {
            _isConnected.value = false
        }

        // Called when network capabilities change
        override fun onCapabilitiesChanged(
            network: Network,
            capabilities: NetworkCapabilities
        ) {
            val hasInternet = capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED
            )
            _isConnected.value = hasInternet
        }
    }

    fun start() {
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, networkCallback)
    }

    fun stop() {
        connectivityManager.unregisterNetworkCallback(networkCallback)
    }
}
*/


// ---- USAGE IN VIEWMODEL ----

/*
class MainViewModel(
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isConnected

    init {
        viewModelScope.launch {
            isOnline.collect { connected ->
                if (!connected) {
                    // Show offline banner
                }
            }
        }
    }
}
*/


// ---- DEPRECATED WAY (pre-API 29) — don't use, but know for interviews ----

/*
// OLD — deprecated in API 29:
fun isConnectedLegacy(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val activeNetwork = cm.activeNetworkInfo  // deprecated
    return activeNetwork?.isConnectedOrConnecting == true
}
*/
