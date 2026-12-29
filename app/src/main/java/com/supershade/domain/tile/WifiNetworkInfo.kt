package com.supershade.domain.tile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.location.LocationManager
import android.os.Build

/** Android only exposes the connected Wi-Fi SSID with precise location. */
fun Context.hasWifiNetworkNamePermission(): Boolean =
    checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

fun Context.wifiNetworkNameAccessHint(): String? {
    if (!hasWifiNetworkNamePermission()) return "Permission needed"
    val locationManager = getSystemService(LocationManager::class.java)
    if (locationManager?.isLocationEnabled != true) return "Turn on Location"
    return null
}

@Suppress("DEPRECATION")
fun Context.connectedWifiInfo(): WifiInfo? {
    if (!hasWifiNetworkNamePermission()) return null

    val wifiManager = getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return null
    if (!wifiManager.isWifiEnabled) return null

    return try {
        // NetworkCapabilities.transportInfo llega con el SSID oculto; WifiManager sí lo entrega.
        wifiManager.connectionInfo
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    }
}

fun Context.connectedWifiSsid(): String? {
    val ssid = connectedWifiInfo()?.ssid?.removeSurrounding("\"") ?: return null
    return ssid.takeIf { it.isNotBlank() && it != WifiManager.UNKNOWN_SSID }
}
