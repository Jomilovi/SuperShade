package com.supershade.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import com.supershade.ui.shade.mi.MiShapeBox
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

/** Ajustes del estilo Control Center. [accent] es el color que el usuario tiene elegido. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MiControlSettingsCard(accent: Color) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Control Center style", style = MaterialTheme.typography.titleMedium)
            Toggle("Use Control Center style", UiExtras.miStyle) { UiExtras.updateMiStyle(context, it) }
            OutlinedTextField(
                value = UiExtras.miTitle,
                onValueChange = { UiExtras.updateMiTitle(context, it.take(24)) },
                label = { Text("Header title") },
                placeholder = { Text("Control Center") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Quick settings icon shape", modifier = Modifier.weight(1f))
                MiShapeBox(UiExtras.miShape, accent, 40.dp) {
                    Icon(
                        Icons.Default.Wifi,
                        contentDescription = null,
                        tint = if (accent.luminance() > 0.52f) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiIconShape.entries.forEach { shape ->
                    FilterChip(
                        selected = UiExtras.miShape == shape,
                        onClick = { UiExtras.updateMiShape(context, shape) },
                        label = { Text(shape.label) },
                    )
                }
            }

            GridPicker(
                title = "Controls grid (rows × columns)",
                options = listOf(1 to 4, 2 to 3, 2 to 4, 2 to 5, 3 to 4, 4 to 4),
                rows = UiExtras.miRows,
                columns = UiExtras.miColumns,
                accent = accent,
                cellWidth = 8.dp,
            ) { r, c -> UiExtras.updateMiGrid(context, r, c) }

            GridPicker(
                title = "Large tiles grid (rows × columns)",
                options = listOf(1 to 2, 2 to 1, 2 to 2, 3 to 1, 3 to 2, 3 to 3),
                rows = UiExtras.miBigRows,
                columns = UiExtras.miBigColumns,
                accent = accent,
                cellWidth = 18.dp,
            ) { r, c -> UiExtras.updateMiBigGrid(context, r, c) }

            Text("Control size: ${(UiExtras.miIconScale * 100).roundToInt()} %")
            Slider(
                value = UiExtras.miIconScale,
                onValueChange = { UiExtras.updateMiIconScale(context, it) },
                valueRange = 0.8f..1.3f,
                steps = 9,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GridPicker(
    title: String,
    options: List<Pair<Int, Int>>,
    rows: Int,
    columns: Int,
    accent: Color,
    cellWidth: Dp,
    onPick: (Int, Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(columns) {
                        Box(Modifier.size(cellWidth, 8.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                    }
                }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (r, c) ->
            FilterChip(
                selected = r == rows && c == columns,
                onClick = { onPick(r, c) },
                label = { Text("$r × $c") },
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
