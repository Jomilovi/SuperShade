package com.supershade.extras

import android.content.Intent
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.supershade.domain.tile.connectedWifiSsid
import com.supershade.domain.tile.wifiNetworkNameAccessHint
import com.supershade.i18n.Text
import com.supershade.settings.ShadeSettings
import org.koin.compose.koinInject
import kotlinx.coroutines.delay

/** Fila con el nombre de la red Wi-Fi y de la tarjeta SIM. */
@Composable
fun NetworkLabels(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val settings = koinInject<ShadeSettings>()
    // Reutiliza el nombre de datos móviles que ya existía si no se define uno para la SIM.
    val mobileName by settings.mobileDataCustomName.collectAsState(initial = "")

    val wifi by produceState(initialValue = "") {
        while (true) {
            value = context.connectedWifiSsid()
                ?: context.wifiNetworkNameAccessHint()
                ?: "Wi-Fi Disconnected"
            delay(3_000L)
        }
    }
    val carrier by produceState(initialValue = "") {
        val telephony = context.getSystemService(TelephonyManager::class.java)
        while (true) {
            value = telephony?.simOperatorName?.takeIf { it.isNotBlank() }
                ?: telephony?.networkOperatorName.orEmpty()
            delay(10_000L)
        }
    }

    fun open(action: String) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            onDismiss()
        } catch (_: Exception) {}
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Label(Icons.Default.Wifi, wifi, Modifier.weight(1f, fill = false).clickable { open(Settings.ACTION_WIFI_SETTINGS) })
        val sim = UiExtras.simName.ifBlank { mobileName }.ifBlank { carrier }.ifBlank { "No SIM" }
        Label(Icons.Default.SimCard, sim, Modifier.padding(start = 12.dp).clickable { open(Settings.ACTION_WIRELESS_SETTINGS) })
    }
}

@Composable
private fun Label(icon: ImageVector, text: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
