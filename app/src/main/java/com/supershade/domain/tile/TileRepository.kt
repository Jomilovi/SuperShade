package com.supershade.domain.tile

import android.app.AlarmManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Handler
import android.telephony.TelephonyManager
import androidx.compose.runtime.snapshotFlow
import com.supershade.extras.UiExtras
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.app.NotificationManager
import com.supershade.settings.ShadeSettings
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TileRepository(
    private val context: Context,
    private val governor: StatusBarGovernor,
    private val settings: ShadeSettings? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val componentToId: Map<String, String> =
        TILE_COMPONENTS.entries.associate { (id, comp) -> comp to id }

    private val _tiles = MutableStateFlow<List<TileDefinition>>(
        DEFAULT_TILES.map { id ->
            val canonical = canonicalTileId(id)
            val (label, capability) = KNOWN_TILES[canonical]
                ?: KNOWN_TILES[id]
                ?: (humanizeTileLabel(canonical) to TileCapability.SETTINGS_INTENT)
            TileDefinition(
                id = canonical,
                label = label,
                isActive = false,
                capability = capability,
                componentName = TILE_COMPONENTS[canonical] ?: TILE_COMPONENTS[id],
                settingsAction = TILE_SETTINGS_ACTIONS[canonical] ?: TILE_SETTINGS_ACTIONS[id],
                subtitle = null,
            )
        }
    )
    val tiles: StateFlow<List<TileDefinition>> = _tiles.asStateFlow()

    @Volatile private var torchEnabled = false
    @Volatile private var cachedWifiSsid: String? = null
    @Volatile private var cachedWifiConnected = false
    @Volatile private var mobileDataCustomName: String = ""

    init {
        // Track torch state without polling so the flashlight tile stays accurate
        try {
            val cm = context.getSystemService(CameraManager::class.java)
            cm.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    torchEnabled = enabled
                    _tiles.value = _tiles.value.map { tile ->
                        if (tile.id.lowercase().contains("flashlight")) tile.copy(isActive = enabled)
                        else tile
                    }
                }
            }, Handler(Looper.getMainLooper()))
        } catch (e: Exception) {}

        try {
            val filter = android.content.IntentFilter().apply {
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
                addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
                addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(android.bluetooth.BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
                addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
                addAction(android.bluetooth.BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                addAction(android.content.Intent.ACTION_AIRPLANE_MODE_CHANGED)
                addAction(LocationManager.MODE_CHANGED_ACTION)
                addAction(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
                addAction(android.media.AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction("android.media.VOLUME_CHANGED_ACTION")
                addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            }
            val receiver = object : android.content.BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: android.content.Intent?) {
                    val action = intent?.action
                    scope.launch {
                        when (action) {
                            WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                                val state = intent?.getIntExtra(WifiManager.EXTRA_WIFI_STATE, WifiManager.WIFI_STATE_UNKNOWN)
                                if (state == WifiManager.WIFI_STATE_DISABLED || state == WifiManager.WIFI_STATE_DISABLING) {
                                    cachedWifiSsid = null
                                    cachedWifiConnected = false
                                } else {
                                    refreshWifiSnapshot(clearWhenDisconnected = false)
                                }
                            }
                            WifiManager.NETWORK_STATE_CHANGED_ACTION ->
                                refreshWifiSnapshot(clearWhenDisconnected = true)
                        }
                        updateActiveStates()
                    }
                }
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        } catch (e: Exception) {}

        registerWifiNetworkCallback()

        try {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
                false,
                object : android.database.ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        scope.launch { updateActiveStates() }
                    }
                }
            )
        } catch (e: Exception) {}

        scope.launch {
            refreshWifiSnapshot(clearWhenDisconnected = false)
            loadTiles()
        }

        settings?.enabledTiles
            ?.onEach { loadTiles() }
            ?.launchIn(scope)

        settings?.mobileDataCustomName
            ?.onEach { name ->
                mobileDataCustomName = name.trim()
                updateActiveStates()
            }
            ?.launchIn(scope)

        // El nombre de la SIM se actualiza al editarlo en los ajustes.
        snapshotFlow { UiExtras.simName }
            .onEach { updateActiveStates() }
            .launchIn(scope)

        governor.isCommanderConnected
            .onEach { connected ->
                if (connected) {
                    refreshWifiSnapshot(clearWhenDisconnected = false)
                    loadTiles()
                }
            }
            .launchIn(scope)
    }

    /** Public reload entry-point — callers can trigger a fresh fetch. */
    fun reload() {
        scope.launch { loadTiles() }
    }

    fun setTileActiveOptimistic(id: String, active: Boolean) {
        _tiles.value = _tiles.value.map { tile ->
            if (tile.id == id) tile.copy(isActive = active) else tile
        }
    }

    fun refreshActiveStates() {
        scope.launch {
            refreshWifiSnapshot(clearWhenDisconnected = false)
            updateActiveStates()
        }
    }

    private fun updateActiveStates() {
        _tiles.value = _tiles.value.map { tile ->
            tile.copy(
                isActive = queryTileActiveState(tile.id),
                label = queryTileDynamicLabel(tile.id, tile.label),
                subtitle = queryTileSubtitle(tile.id),
            )
        }
    }

    private suspend fun loadTiles() {
        val userConfigured = try { settings?.enabledTiles?.first() ?: emptyList() } catch (_: Exception) { emptyList() }
        val configured = if (userConfigured.isNotEmpty()) {
            userConfigured
        } else {
            val raw = governor.getCurrentTiles()
            if (raw.isNotBlank()) raw.split(",").map { it.trim() }
            else DEFAULT_TILES
        }
        // El botón de datos móviles siempre debe existir para su tarjeta de conectividad.
        val hasCell = configured.any { canonicalTileId(componentToId[it] ?: it) == "cell" }
        val tokens = if (hasCell) configured else listOf("cell") + configured

        _tiles.value = tokens.map { token ->
            val id = componentToId[token] ?: token
            val canonical = canonicalTileId(id)
            val known = KNOWN_TILES[id] ?: KNOWN_TILES[canonical]
            val componentName = when {
                TILE_COMPONENTS.containsKey(id) -> TILE_COMPONENTS[id]
                TILE_COMPONENTS.containsKey(canonical) -> TILE_COMPONENTS[canonical]
                token.startsWith("custom(") && token.endsWith(")") -> token.substring(7, token.length - 1).trim()
                token.contains("/") -> token
                else -> null
            }

            var customIcon: androidx.compose.ui.graphics.ImageBitmap? = null
            // Load real app/service icon if componentName is available
            if (componentName != null) {
                try {
                    val cn = android.content.ComponentName.unflattenFromString(componentName)
                    if (cn != null) {
                        val pm = context.packageManager
                        val serviceInfo = pm.getServiceInfo(cn, 0)
                        val iconDrawable = serviceInfo.loadIcon(pm) ?: pm.getApplicationIcon(cn.packageName)
                        customIcon = drawableToImageBitmap(iconDrawable)
                    }
                } catch (_: Exception) {
                    try {
                        val pkg = if (id.startsWith("custom(") && id.contains("/")) {
                            id.substringAfter("custom(").substringBefore("/")
                        } else if (id.contains("/")) id.substringBefore("/") else null
                        if (pkg != null) {
                            val pm = context.packageManager
                            customIcon = drawableToImageBitmap(pm.getApplicationIcon(pkg))
                        }
                    } catch (_: Exception) {}
                }
            }

            // Resolve friendly label: KNOWN_TILES -> PackageManager ServiceInfo -> humanizeTileLabel
            val label = when {
                known != null -> known.first
                componentName != null -> {
                    try {
                        val cn = android.content.ComponentName.unflattenFromString(componentName)
                        if (cn != null) {
                            val pm = context.packageManager
                            val serviceInfo = pm.getServiceInfo(cn, 0)
                            val loaded = serviceInfo.loadLabel(pm).toString()
                            if (loaded.isNotBlank() && !loaded.contains(".") && !loaded.endsWith("TileService") && !loaded.endsWith("Service")) {
                                loaded
                            } else {
                                humanizeTileLabel(if (loaded.isNotBlank()) loaded else componentName)
                            }
                        } else humanizeTileLabel(id)
                    } catch (_: Exception) {
                        humanizeTileLabel(id)
                    }
                }
                else -> humanizeTileLabel(id)
            }

            val capability = known?.second ?: TileCapability.FULL_TOGGLE
            val isActive = queryTileActiveState(id)
            TileDefinition(
                id = canonical,
                label = queryTileDynamicLabel(canonical, label),
                isActive = isActive,
                capability = capability,
                componentName = componentName,
                settingsAction = TILE_SETTINGS_ACTIONS[canonical] ?: TILE_SETTINGS_ACTIONS[id],
                subtitle = queryTileSubtitle(canonical),
                customIcon = customIcon,
            )
        }
    }

    private fun drawableToImageBitmap(drawable: android.graphics.drawable.Drawable): androidx.compose.ui.graphics.ImageBitmap? {
        return try {
            val d = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                drawable is android.graphics.drawable.AdaptiveIconDrawable
            ) {
                drawable.foreground ?: drawable
            } else {
                drawable
            }
            val width = d.intrinsicWidth.takeIf { it > 0 } ?: 96
            val height = d.intrinsicHeight.takeIf { it > 0 } ?: 96
            val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            d.setBounds(0, 0, canvas.width, canvas.height)
            d.draw(canvas)
            bitmap.asImageBitmap()
        } catch (_: Exception) { null }
    }

    fun setTileActive(id: String, active: Boolean) {
        val target = canonicalTileId(id)
        _tiles.value = _tiles.value.map {
            if (canonicalTileId(it.id) == target) it.copy(
                isActive = active,
                label = queryTileDynamicLabel(it.id, it.label),
                subtitle = queryTileSubtitle(it.id),
            ) else it
        }
    }

    private fun queryTileSubtitle(id: String): String? {
        val key = id.lowercase()
        return try {
            when {
                key.contains("wifi") || key.contains("internet") -> {
                    val appContext = context.applicationContext
                    val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    if (wm?.isWifiEnabled != true) "Apagado"
                    else if (isWifiConnected() || cachedWifiConnected) "Conectado"
                    else "Encendido · Sin conexión"
                }
                key.contains("bt") || key.contains("bluetooth") -> {
                    val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                    if (bm?.adapter?.isEnabled == true) {
                        bluetoothStatus()
                    } else "Apagado"
                }
                key.contains("mute") || key.contains("volume") || key.contains("sound") -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                    when (am?.ringerMode) {
                        android.media.AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                        android.media.AudioManager.RINGER_MODE_SILENT  -> "Mute"
                        android.media.AudioManager.RINGER_MODE_NORMAL  -> "Sound"
                        else -> null
                    }
                }
                key.contains("rotation") || key.contains("rotationlock") -> {
                    val auto = Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
                    if (auto) "Auto rotate" else "Portrait"
                }
                key.contains("battery") || key.contains("batterymode") -> {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    if (pm?.isPowerSaveMode == true) "Power saving" else null
                }
                key.contains("flashlight") -> {
                    if (torchEnabled) "On" else null
                }
                key.contains("hotspot") -> {
                    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    val isAp = try {
                        val m = wm?.javaClass?.getDeclaredMethod("isWifiApEnabled")
                        m?.isAccessible = true
                        (m?.invoke(wm) as? Boolean) == true
                    } catch (_: Exception) { false }
                    if (isAp) "Active" else null
                }
                key.contains("dnd") -> {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    when (nm?.currentInterruptionFilter) {
                        NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Priority only"
                        NotificationManager.INTERRUPTION_FILTER_ALARMS   -> "Alarms only"
                        NotificationManager.INTERRUPTION_FILTER_NONE     -> "Silent"
                        else -> null
                    }
                }
                key.contains("alarm") -> {
                    val am = context.getSystemService(AlarmManager::class.java)
                    val next = am?.nextAlarmClock
                    if (next != null)
                        com.supershade.util.ClockFormat.time(Date(next.triggerTime))
                    else null
                }
                key.contains("caffeinate") || key.contains("caffeine") -> {
                    val timeout = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000)
                    when {
                        timeout >= 1_800_000 -> "30m"
                        timeout >= 600_000   -> "10m"
                        timeout >= 300_000   -> "5m"
                        timeout >= 120_000   -> "2m"
                        else                 -> "30s"
                    }
                }
                key.contains("powermenu") || key.contains("power_menu") -> "Power"
                key.contains("screenshot") -> "Capture"
                else -> null
            }
        } catch (_: Exception) { null }
    }

    private fun queryTileDynamicLabel(id: String, fallback: String): String {
        val key = id.lowercase()
        return when {
            key.contains("wifi") || key.contains("internet") -> {
                val staticLabel = KNOWN_TILES[canonicalTileId(id)]?.first
                    ?: humanizeTileLabel(canonicalTileId(id))
                val connected = isWifiConnected() || cachedWifiConnected
                if (!queryTileActiveState(id) || !connected) {
                    staticLabel
                } else {
                    val appContext = context.applicationContext
                    val currentSsid = appContext.connectedWifiSsid()
                    if (currentSsid != null) {
                        cachedWifiSsid = currentSsid
                        cachedWifiConnected = true
                    }
                    cachedWifiSsid ?: staticLabel
                }
            }
            canonicalTileId(id) == "cell" || key.contains("cellular") || key.contains("mobile") || key == "data" -> {
                val staticLabel = KNOWN_TILES[canonicalTileId(id)]?.first ?: fallback
                // Nombre propio de la SIM; si no hay, el de la operadora.
                UiExtras.simName.trim()
                    .ifBlank { mobileDataCustomName }
                    .ifBlank { carrierName() }
                    .ifBlank { staticLabel }
            }
            key.contains("bt") || key.contains("bluetooth") -> {
                if (queryTileActiveState(id)) queryBluetoothConnectedDeviceName() ?: "Bluetooth" else "Bluetooth"
            }
            else -> fallback
        }
    }

    private fun carrierName(): String = try {
        val telephony = context.getSystemService(TelephonyManager::class.java)
        telephony?.simOperatorName?.takeIf { it.isNotBlank() }
            ?: telephony?.networkOperatorName.orEmpty()
    } catch (_: Exception) { "" }

    private fun isWifiConnected(): Boolean = try {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = connectivity?.activeNetwork
        val activeNetworkUsesWifi = activeNetwork != null &&
            connectivity?.getNetworkCapabilities(activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (activeNetworkUsesWifi) {
            true
        } else {
            @Suppress("DEPRECATION")
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            wifiManager?.connectionInfo?.supplicantState == android.net.wifi.SupplicantState.COMPLETED
        }
    } catch (_: Exception) { false }

    private fun refreshWifiSnapshot(clearWhenDisconnected: Boolean) {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wifiManager?.isWifiEnabled != true) {
            cachedWifiSsid = null
            cachedWifiConnected = false
            return
        }

        val connected = isWifiConnected()
        val currentSsid = if (connected) context.applicationContext.connectedWifiSsid() else null
        if (connected && currentSsid != null) {
            cachedWifiSsid = currentSsid
            cachedWifiConnected = true
            return
        }

        if (connected) {
            // SSID may be temporarily hidden while Android refreshes capabilities/permissions.
            cachedWifiConnected = true
            scope.launch { fetchWifiNameViaShizuku() }
        } else if (clearWhenDisconnected) {
            cachedWifiConnected = false
            cachedWifiSsid = null
        }
    }

    /** Android oculta el SSID a apps en segundo plano; Shizuku permite leerlo igualmente. */
    private suspend fun fetchWifiNameViaShizuku() {
        if (!governor.canRunPrivileged) return
        val output = governor.runShellOutput("cmd", "wifi", "status")
        val name = Regex("Wifi is connected to \"(.+)\"").find(output)?.groupValues?.get(1) ?: return
        if (name == cachedWifiSsid) return
        cachedWifiSsid = name
        cachedWifiConnected = true
        updateActiveStates()
    }

    private fun registerWifiNetworkCallback() {
        try {
            val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivity.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    scope.launch {
                        refreshWifiSnapshot(clearWhenDisconnected = false)
                        updateActiveStates()
                    }
                }

                override fun onCapabilitiesChanged(network: android.net.Network, capabilities: NetworkCapabilities) {
                    scope.launch {
                        refreshWifiSnapshot(clearWhenDisconnected = false)
                        updateActiveStates()
                    }
                }

                override fun onLost(network: android.net.Network) {
                    scope.launch {
                        refreshWifiSnapshot(clearWhenDisconnected = true)
                        updateActiveStates()
                    }
                }
            })
        } catch (_: Exception) {}
    }

    /** "Conectado · 80 %" con un dispositivo enlazado; nada si solo está encendido. */
    private fun bluetoothStatus(): String? {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
            context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return "Sin permiso"
        val device = connectedBluetoothDevice() ?: return null
        val battery = try {
            device.javaClass.getMethod("getBatteryLevel").invoke(device) as? Int
        } catch (_: Exception) { null }
        return if (battery != null && battery in 0..100) "Conectado · $battery %" else "Conectado"
    }

    private fun queryBluetoothConnectedDeviceName(): String? = try {
        @Suppress("MissingPermission")
        connectedBluetoothDevice()?.name
    } catch (_: Exception) { null }

    private fun connectedBluetoothDevice(): android.bluetooth.BluetoothDevice? = try {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = manager?.adapter?.takeIf { it.isEnabled } ?: return null
        @Suppress("MissingPermission")
        adapter.bondedDevices?.firstNotNullOfOrNull { device ->
            val connected = try {
                device.javaClass.getMethod("isConnected").invoke(device) as? Boolean == true
            } catch (_: Exception) { false }
            device.takeIf { connected && !it.name.isNullOrBlank() }
        }
    } catch (_: Exception) { null }

    private fun queryTileActiveState(id: String): Boolean {
        val key = id.lowercase()
        return try {
            when {
                key.contains("wifi") || key.contains("internet") -> {
                    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    wm?.isWifiEnabled == true
                }
                key.contains("bt") || key.contains("bluetooth") -> {
                    val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                    bm?.adapter?.isEnabled == true
                }
                key.contains("dark") || key.contains("uimodenight") -> {
                    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                }
                key.contains("rotation") || key.contains("rotationlock") -> {
                    Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
                }
                key.contains("airplane") -> {
                    Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
                }
                key.contains("location") -> {
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    lm?.isLocationEnabled == true
                }
                key.contains("nfc") -> {
                    val nfc = NfcAdapter.getDefaultAdapter(context)
                    nfc?.isEnabled == true
                }
                key.contains("dnd") || key.contains("donotdisturb") -> {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    (nm?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL) != NotificationManager.INTERRUPTION_FILTER_ALL
                }
                key.contains("battery") || key.contains("batterymode") -> {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    pm?.isPowerSaveMode == true
                }
                key.contains("flashlight") -> torchEnabled
                key.contains("cell") || key.contains("cellular") || key.contains("data") -> {
                    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
                    try { tm?.isDataEnabled == true } catch (_: Exception) { false }
                }
                key.contains("hotspot") -> {
                    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    try {
                        val m = wm?.javaClass?.getDeclaredMethod("isWifiApEnabled")
                        m?.isAccessible = true
                        (m?.invoke(wm) as? Boolean) == true
                    } catch (_: Exception) { false }
                }
                key.contains("mute") || key.contains("sound") -> {
                    val am = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                    am?.ringerMode == android.media.AudioManager.RINGER_MODE_NORMAL
                }
                key.contains("sync") -> {
                    android.content.ContentResolver.getMasterSyncAutomatically()
                }
                key.contains("reducebright") || key.contains("extradim") -> {
                    Settings.Secure.getInt(context.contentResolver, "reduce_bright_colors_activated", 0) == 1
                }
                key.contains("bluelight") || key.contains("eyecomfort") -> {
                    Settings.System.getInt(context.contentResolver, "blue_light_filter", 0) == 1 ||
                    Settings.Secure.getInt(context.contentResolver, "night_display_activated", 0) == 1
                }
                key.contains("aod") || key.contains("alwayson") -> {
                    Settings.Secure.getInt(context.contentResolver, "aod_mode", 0) == 1 ||
                    Settings.Secure.getInt(context.contentResolver, "doze_always_on", 0) == 1
                }
                key.contains("caffeinate") || key.contains("caffeine") -> {
                    val timeout = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000)
                    timeout > 30000
                }
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }
}
