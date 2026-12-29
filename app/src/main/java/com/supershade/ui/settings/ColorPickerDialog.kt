package com.supershade.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt

private val HueColors = List(7) { Color.hsv((it * 60f) % 360f, 1f, 1f) }

private fun Color.toHex6(): String = "%06X".format(toArgb() and 0xFFFFFF)

/**
 * Selector de color de la app: cuadro de saturación/brillo, barra de tono y código HEX
 * sincronizados. [onReset] añade la opción de volver al color del tema y [showOpacity]
 * conserva la transparencia en los colores que la admiten.
 */
@Composable
fun ColorPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onApply: (Color) -> Unit,
    onReset: (() -> Unit)? = null,
    showOpacity: Boolean = false,
) {
    // El color de partida se fija al abrir, aunque cambie el tema mientras tanto.
    val start = remember { initialColor }
    val startHsv = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(start.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(startHsv[0]) }
    var saturation by remember { mutableFloatStateOf(startHsv[1]) }
    var value by remember { mutableFloatStateOf(startHsv[2]) }
    var alpha by remember { mutableFloatStateOf(if (showOpacity) start.alpha else 1f) }
    var hex by remember { mutableStateOf(start.toHex6()) }

    val opaque = Color.hsv(hue.coerceIn(0f, 359.9f), saturation, value)
    val selected = opaque.copy(alpha = alpha)

    fun syncHex() {
        hex = Color.hsv(hue.coerceIn(0f, 359.9f), saturation, value).toHex6()
    }

    fun onHexTyped(raw: String) {
        val clean = raw.removePrefix("#").filter { it.isDigit() || it.uppercaseChar() in 'A'..'F' }
            .take(6).uppercase()
        hex = clean
        if (clean.length == 6) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(0xFF000000.toInt() or clean.toInt(16), hsv)
            // Los grises y el negro no tienen tono propio: se conserva el elegido.
            if (hsv[1] > 0f && hsv[2] > 0f) hue = hsv[0]
            saturation = hsv[1]
            value = hsv[2]
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black,
            border = BorderStroke(1.dp, Color(0xFF2C2C2E)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Selecciona un color", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .dragPosition { x, y ->
                                saturation = x
                                value = 1f - y
                                syncHex()
                            },
                    ) {
                        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue.coerceIn(0f, 359.9f), 1f, 1f))))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val center = Offset(saturation * size.width, (1f - value) * size.height)
                        drawCircle(Color.Black.copy(alpha = 0.6f), 11.dp.toPx(), center, style = Stroke(4.dp.toPx()))
                        drawCircle(Color.White, 11.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                    }
                    Canvas(
                        modifier = Modifier
                            .width(30.dp)
                            .fillMaxHeight()
                            .dragPosition { _, y ->
                                hue = y * 359.9f
                                syncHex()
                            },
                    ) {
                        drawRect(Brush.verticalGradient(HueColors))
                        val thumbHeight = 10.dp.toPx()
                        val top = (hue / 359.9f) * size.height - thumbHeight / 2f
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(-3.dp.toPx(), top.coerceIn(0f, size.height - thumbHeight)),
                            size = Size(size.width + 6.dp.toPx(), thumbHeight),
                            cornerRadius = CornerRadius(4.dp.toPx()),
                            style = Stroke(2.5.dp.toPx()),
                        )
                    }
                }

                if (showOpacity) {
                    Column {
                        Text("Opacidad: ${(alpha * 100).roundToInt()} %", color = Color.White, fontSize = 13.sp)
                        Slider(
                            value = alpha,
                            onValueChange = { alpha = it },
                            colors = SliderDefaults.colors(thumbColor = opaque, activeTrackColor = opaque),
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PreviewDot(start)
                    Text("→", color = Color.White, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 10.dp))
                    PreviewDot(selected)
                    Spacer(Modifier.weight(1f))
                    Text("#", color = Color.White, fontSize = 18.sp)
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.width(96.dp)) {
                        BasicTextField(
                            value = hex,
                            onValueChange = ::onHexTyped,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 18.sp),
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                autoCorrectEnabled = false,
                            ),
                        )
                        HorizontalDivider(color = Color(0xFF8E8E93))
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onReset != null) {
                        TextButton(onClick = onReset) { Text("Color del tema", color = Color(0xFFAEAEB2)) }
                    }
                    Spacer(Modifier.weight(1f))
                    // Sobre negro, un color muy oscuro no se leería: el botón pasa a blanco.
                    val applyColor = if (opaque.luminance() < 0.12f) Color.White else opaque
                    TextButton(onClick = { onApply(selected) }) {
                        Text("APLICAR", color = applyColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewDot(color: Color) {
    Box(
        Modifier
            .size(34.dp)
            .background(color, CircleShape)
            .border(1.dp, Color(0xFF48484A), CircleShape),
    )
}

/** Informa la posición (0..1 en cada eje) al tocar y mientras se arrastra. */
@Composable
private fun Modifier.dragPosition(onPosition: (x: Float, y: Float) -> Unit): Modifier {
    val report by rememberUpdatedState(onPosition)
    return pointerInput(Unit) {
        fun send(position: Offset) {
            report(
                (position.x / size.width).coerceIn(0f, 1f),
                (position.y / size.height).coerceIn(0f, 1f),
            )
        }
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            send(down.position)
            drag(down.id) {
                it.consume()
                send(it.position)
            }
        }
    }
}
