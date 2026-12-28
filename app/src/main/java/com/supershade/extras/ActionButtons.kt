package com.supershade.extras

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supershade.i18n.Text
import kotlin.math.roundToInt
import androidx.compose.material3.Text as Material3Text

/**
 * Botón de acción de una notificación (Responder, Marcar como leído, etc.).
 * Los valores recibidos son los del tema; lo que el usuario haya elegido los sustituye.
 */
@Composable
fun NotificationActionButton(
    label: String,
    onClick: () -> Unit,
    shape: Shape,
    background: Color,
    textColor: Color,
    border: BorderStroke?,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val fill = UiExtras.actionBackground?.let { Color(it) } ?: background
    val content = UiExtras.actionTextColor?.let { Color(it) } ?: textColor
    val customColor = UiExtras.actionBorderColor?.let { Color(it) }
    val width = UiExtras.actionBorderWidth
    val borderWidth = when {
        width >= 0 -> width.dp
        border != null -> border.width
        customColor != null -> 1.dp
        else -> 0.dp
    }
    val borderBrush: Brush? = customColor?.let { SolidColor(it) }
        ?: border?.brush
        ?: if (width > 0) SolidColor(content.copy(alpha = 0.5f)) else null

    val surface = if (UiExtras.actionRelief) {
        Modifier.relief(shape, fill, customColor ?: content.copy(alpha = 0.35f), if (width >= 0) width else 1, pressed)
    } else {
        Modifier
            .clip(shape)
            .background(fill)
            .then(
                if (borderBrush != null && borderWidth > 0.dp) Modifier.border(borderWidth, borderBrush, shape)
                else Modifier
            )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val scale = if (pressed) 0.97f else 1f
                scaleX = scale
                scaleY = scale
            }
            .then(surface)
            .clip(shape)
            .clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (label.length > 12) 4.dp else 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Las etiquetas largas reducen la letra (hasta 9 sp) antes de recortarse.
        var fontSize by remember(label) { mutableFloatStateOf(11f) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(15.dp))
            Material3Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = fontSize.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                ),
                color = content,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (it.hasVisualOverflow && fontSize > 9f) fontSize -= 0.5f },
            )
        }
    }
}

/** Cápsula en alto relieve: sombra inferior, degradado vertical y borde biselado. Pulsada, se hunde. */
private fun Modifier.relief(shape: Shape, fill: Color, edge: Color, edgeDp: Int, pressed: Boolean): Modifier =
    this
        .drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            if (!pressed) {
                // La sombra solo se pinta fuera del botón para no ensuciar fondos translúcidos.
                val inside = Path().apply { addOutline(outline) }
                clipPath(inside, ClipOp.Difference) {
                    translate(top = 3.dp.toPx()) { drawOutline(outline, Color.Black.copy(alpha = 0.35f)) }
                    translate(top = 1.5.dp.toPx()) { drawOutline(outline, Color.Black.copy(alpha = 0.55f)) }
                }
            }
            val light = lerp(fill, Color.White, 0.16f).copy(alpha = fill.alpha)
            val dark = lerp(fill, Color.Black, 0.28f).copy(alpha = fill.alpha)
            val colors = if (pressed) listOf(dark, fill, light) else listOf(light, fill, dark)
            drawOutline(outline, Brush.verticalGradient(colors))
        }
        .drawWithContent {
            drawContent()
            if (edgeDp > 0) {
                val outline = shape.createOutline(size, layoutDirection, this)
                val inside = Path().apply { addOutline(outline) }
                val shine = lerp(edge, Color.White, 0.6f).copy(alpha = 0.85f)
                val shade = lerp(edge, Color.Black, 0.45f).copy(alpha = edge.alpha)
                val colors = if (pressed) listOf(shade, edge, shine.copy(alpha = 0.4f)) else listOf(shine, edge, shade)
                // El recorte deja visible solo la mitad interior del trazo.
                clipPath(inside) {
                    drawOutline(outline, Brush.verticalGradient(colors), style = Stroke((edgeDp * 2).dp.toPx()))
                }
            }
        }

private val SWATCHES = listOf(
    Color.Black, Color(0xFF1C1C1E), Color.White, Color(0xFF2575FC), Color(0xFF00BCD4),
    Color(0xFF10B981), Color(0xFF8B5CF6), Color(0xFFF59E0B), Color(0xFFF43F5E),
)

/** Ajustes de los botones de acción, con vista previa en vivo. */
@Composable
fun ActionButtonSettingsCard() {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Botones de las notificaciones", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Responder", "Marcar como leído", "Silenciar").forEach { label ->
                    NotificationActionButton(
                        label = label,
                        onClick = {},
                        shape = CircleShape,
                        background = MaterialTheme.colorScheme.surfaceContainerHigh,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        fontFamily = FontFamily.Default,
                        modifier = Modifier.weight(1f).height(38.dp),
                    )
                }
            }
            ColorRow("Color de fondo", UiExtras.actionBackground) { UiExtras.updateActionBackground(context, it) }
            ColorRow("Color del texto", UiExtras.actionTextColor) { UiExtras.updateActionTextColor(context, it) }
            ColorRow("Color del borde", UiExtras.actionBorderColor) { UiExtras.updateActionBorderColor(context, it) }
            Text("Grosor del borde (dp)")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(-1 to "Tema", 0 to "No", 1 to "1", 2 to "2", 3 to "3").forEach { (value, label) ->
                    FilterChip(
                        selected = UiExtras.actionBorderWidth == value,
                        onClick = { UiExtras.updateActionBorderWidth(context, value) },
                        label = { Text(label) },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Efecto alto relieve / futurista", modifier = Modifier.weight(1f))
                Switch(checked = UiExtras.actionRelief, onCheckedChange = { UiExtras.updateActionRelief(context, it) })
            }
        }
    }
}

@Composable
private fun ColorRow(title: String, value: Int?, onPick: (Int?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(value?.let { "#%08X".format(it) } ?: "Usar color del tema", style = MaterialTheme.typography.bodySmall)
        }
        Swatch(value?.let { Color(it) } ?: Color.Transparent)
    }
    if (!open) return

    val start = value?.let { Color(it) } ?: Color(0xFF2575FC)
    var rgb by remember { mutableStateOf("%06X".format(start.toArgb() and 0xFFFFFF)) }
    var alpha by remember { mutableFloatStateOf(start.alpha) }
    val parsed = rgb.takeIf { it.matches(Regex("[0-9a-fA-F]{6}")) }?.let {
        Color(0xFF000000.toInt() or it.toInt(16)).copy(alpha = alpha)
    }
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SWATCHES.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { color ->
                            Swatch(color, Modifier.clickable { rgb = "%06X".format(color.toArgb() and 0xFFFFFF) })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = rgb,
                        onValueChange = { rgb = it.removePrefix("#").take(6) },
                        label = { Text("Color HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Box(Modifier.width(10.dp))
                    Swatch(parsed ?: Color.Transparent)
                }
                Text("Opacidad: ${(alpha * 100).roundToInt()} %")
                Slider(value = alpha, onValueChange = { alpha = it })
                TextButton(onClick = { onPick(null); open = false }) { Text("Usar color del tema") }
            }
        },
        confirmButton = {
            TextButton(enabled = parsed != null, onClick = { onPick(parsed?.toArgb()); open = false }) { Text("Aplicar") }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun Swatch(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(32.dp)
            .background(color, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
    )
}
