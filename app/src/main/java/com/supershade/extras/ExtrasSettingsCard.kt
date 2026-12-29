package com.supershade.extras

import androidx.compose.foundation.background
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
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

/** Miniatura de una forma con el color activo del usuario. */
@Composable
private fun ShapePreview(shape: MiIconShape, accent: Color, size: Dp) {
    val tint = when {
        shape.isHollow -> accent
        accent.luminance() > 0.52f -> Color.Black
        else -> Color.White
    }
    MiShapeBox(shape, accent, size) {
        Icon(Icons.Default.Wifi, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.45f * shape.glyphScale))
    }
}

/** Fila que muestra la forma actual y abre la lista completa. */
@Composable
private fun ShapePickerRow(accent: Color) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable { open = true },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Quick settings icon shape")
            Text(UiExtras.miShape.label, style = MaterialTheme.typography.bodySmall)
        }
        // La miniatura sigue el "Tamaño del control".
        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            ShapePreview(UiExtras.miShape, accent, (40 * UiExtras.miIconScale).dp)
        }
    }
    if (!open) return
    val listState = rememberLazyListState(UiExtras.miShape.ordinal)
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Quick settings icon shape") },
        text = {
            LazyColumn(state = listState, modifier = Modifier.heightIn(max = 440.dp)) {
                items(MiIconShape.entries, key = { it.id }) { shape ->
                    val select = {
                        UiExtras.updateMiShape(context, shape)
                        open = false
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable(onClick = select).padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RadioButton(selected = UiExtras.miShape == shape, onClick = select)
                        Text(shape.label, modifier = Modifier.weight(1f))
                        ShapePreview(shape, accent, 40.dp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Cancelar") } },
    )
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

            ShapePickerRow(accent)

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
                valueRange = 0.7f..1.4f,
                steps = 13,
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
