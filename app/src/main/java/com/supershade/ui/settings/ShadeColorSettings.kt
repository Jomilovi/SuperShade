package com.supershade.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import com.supershade.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.supershade.ui.theme.ShadeColorCustomization
import com.supershade.ui.theme.ShadeColorTarget

@Composable
fun ShadeColorSettings(
    colors: ShadeColorCustomization,
    onColorChange: (ShadeColorTarget, Color?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingTarget by remember { mutableStateOf<ShadeColorTarget?>(null) }
    val targets = listOf(
        ShadeColorTarget.PANEL_BACKGROUND to "Fondo general del panel",
        ShadeColorTarget.NOTIFICATION_BACKGROUND to "Fondo de tarjetas de notificación",
        ShadeColorTarget.ACTIVE_CONTROL to "Controles y botones activos",
        ShadeColorTarget.ACTIVE_CONTROL_TEXT to "Texto de controles activos",
        ShadeColorTarget.GENERAL_TEXT to "Texto general",
        ShadeColorTarget.BRIGHTNESS_SLIDER to "Deslizador de brillo",
        ShadeColorTarget.NOTIFICATION_TEXT to "Texto de notificaciones",
        ShadeColorTarget.DISMISS_ACTION_BACKGROUND to "Fondo de acción al descartar",
    )
    val colorScheme = MaterialTheme.colorScheme
    fun defaultColor(target: ShadeColorTarget): Color = when (target) {
        ShadeColorTarget.PANEL_BACKGROUND -> colorScheme.background
        ShadeColorTarget.NOTIFICATION_BACKGROUND -> colorScheme.surfaceContainer
        ShadeColorTarget.ACTIVE_CONTROL -> colorScheme.primary
        ShadeColorTarget.ACTIVE_CONTROL_TEXT -> colorScheme.onPrimary
        ShadeColorTarget.GENERAL_TEXT, ShadeColorTarget.NOTIFICATION_TEXT -> colorScheme.onSurface
        ShadeColorTarget.BRIGHTNESS_SLIDER -> colorScheme.primary
        ShadeColorTarget.DISMISS_ACTION_BACKGROUND -> Color(0xFFE53935)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        targets.forEach { (target, label) ->
            val color = colors.colorFor(target)
            val previewColor = color ?: defaultColor(target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingTarget = target }
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        color?.toHex() ?: "Usar color del tema",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .size(30.dp)
                        .background(previewColor, CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
            }
        }
    }

    editingTarget?.let { target ->
        ColorPickerDialog(
            initialColor = colors.colorFor(target) ?: defaultColor(target),
            onDismiss = { editingTarget = null },
            onApply = { onColorChange(target, it); editingTarget = null },
            onReset = { onColorChange(target, null); editingTarget = null },
            showOpacity = true,
        )
    }
}

private fun Color.toHex(): String = "#%08X".format(toArgbInt())

private fun Color.toArgbInt(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(),
    (red * 255).toInt(),
    (green * 255).toInt(),
    (blue * 255).toInt(),
)
