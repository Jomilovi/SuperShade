package com.supershade.extras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.supershade.i18n.Text
import kotlin.math.roundToInt

@Composable
fun ExtrasSettingsCard() {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Personalization", style = MaterialTheme.typography.titleMedium)
            Toggle("Spanish language", UiExtras.spanish) { UiExtras.updateSpanish(context, it) }
            Toggle("Pure black AMOLED", UiExtras.pureBlack) { UiExtras.updatePureBlack(context, it) }
            Toggle("Swipe up anywhere to close", UiExtras.swipeUpClose) { UiExtras.updateSwipeUpClose(context, it) }
            Toggle("Hide notification toolbar", UiExtras.hideFeedHeader) { UiExtras.updateHideFeedHeader(context, it) }
            OutlinedTextField(
                value = UiExtras.simName,
                onValueChange = { UiExtras.updateSimName(context, it.take(24)) },
                label = { Text("SIM card name") },
                placeholder = { Text("Leave empty to use the carrier name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun HeadsUpSettingsCard() {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val on = UiExtras.headsUpEnabled
            Text("Heads-up notifications", style = MaterialTheme.typography.titleMedium)
            Toggle("Use heads-up", on) { UiExtras.updateHeadsUpEnabled(context, it) }
            Toggle("Hide in full screen", UiExtras.headsUpHideFullscreen, on) {
                UiExtras.updateHeadsUpHideFullscreen(context, it)
            }
            Toggle("Colorize heads-up app tag", UiExtras.headsUpColorChip, on && !UiExtras.headsUpNoChip) {
                UiExtras.updateHeadsUpColorChip(context, it)
            }
            Toggle("Disable heads-up app tag", UiExtras.headsUpNoChip, on) {
                UiExtras.updateHeadsUpNoChip(context, it)
            }
            Text("Time on screen: ${UiExtras.headsUpSeconds} s")
            Slider(
                value = UiExtras.headsUpSeconds.toFloat(),
                onValueChange = { UiExtras.updateHeadsUpSeconds(context, it.roundToInt()) },
                valueRange = 2f..15f,
                steps = 12,
                enabled = on,
            )
        }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
