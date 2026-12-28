package com.supershade.ui.shade.mi

import android.content.Intent
import com.supershade.extras.ShapeStyle
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.Canvas
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.supershade.R
import com.supershade.domain.tile.TileDefinition
import com.supershade.domain.tile.canonicalTileId
import com.supershade.domain.tile.humanizeTileLabel
import com.supershade.extras.MiIconShape
import com.supershade.extras.UiExtras
import com.supershade.i18n.Text
import com.supershade.ui.shade.tileIcon
import com.supershade.ui.theme.LocalShadeColorCustomization
import kotlin.math.roundToInt

/* Colores del panel. El estado activo nunca es fijo: sale de los selectores de la app. */
private val SubtitleGray = Color(0xFF8E8E93)

@Composable
private fun inactiveColor(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF1C1C1E) else Color(0xFFE5E5EA)

@Composable
private fun activeContentColor(): Color =
    LocalShadeColorCustomization.current.activeControlText ?: MaterialTheme.colorScheme.onPrimary

@Composable
private fun shapeFill(shape: MiIconShape, active: Boolean): Color = when {
    active -> MaterialTheme.colorScheme.primary
    shape.isHollow -> SubtitleGray.copy(alpha = 0.6f)
    else -> inactiveColor()
}

/** Fondo vectorial con la forma elegida. [color] es el color que el usuario tiene configurado. */
@Composable
fun MiShapeBox(
    shape: MiIconShape,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    gap: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (shape.style == ShapeStyle.EMBLEM) {
            if (gap) {
                Image(painterResource(R.drawable.ic_mi_emblem_gap), null, Modifier.fillMaxSize())
            }
            Image(
                painter = painterResource(R.drawable.ic_mi_emblem),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.fillMaxSize(),
            )
        } else if (shape.style != ShapeStyle.NONE) {
            val outline = remember(shape) { PathParser().parsePathString(shape.path).toPath() }
            val detail = remember(shape) { PathParser().parsePathString(shape.detail).toPath() }
            val solid = remember(shape) { PathParser().parsePathString(shape.solidDetail).toPath() }
            if (shape.path.contains("M20,8")) outline.fillType = PathFillType.EvenOdd
            Canvas(Modifier.fillMaxSize()) {
                val factor = this.size.minDimension / 48f
                scale(factor, factor, pivot = Offset.Zero) {
                    drawShape(shape.style, outline, color)
                    if (shape.detail.isNotEmpty()) {
                        drawPath(detail, Color.Black.copy(alpha = 0.42f), style = Stroke(1.8f, cap = StrokeCap.Round))
                    }
                    if (shape.solidDetail.isNotEmpty()) drawPath(solid, Color.Black.copy(alpha = 0.6f))
                }
            }
        }
        Box(
            Modifier.offset(size * (shape.glyphDx / 48f), size * (shape.glyphDy / 48f)),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

private fun DrawScope.drawShape(style: ShapeStyle, path: Path, color: Color) {
    when (style) {
        ShapeStyle.OUTLINE -> drawPath(path, color, style = Stroke(2.5f))
        ShapeStyle.DASH -> drawPath(
            path,
            color,
            style = Stroke(2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4.99f))),
        )
        ShapeStyle.HALO -> {
            drawPath(path, color.copy(alpha = color.alpha * 0.3f))
            drawPath(path, color, style = Stroke(2.5f))
        }
        ShapeStyle.GRADIENT -> drawPath(
            path,
            Brush.verticalGradient(
                listOf(lerp(color, Color.White, 0.38f), color, lerp(color, Color.Black, 0.35f)),
                startY = 3f,
                endY = 45f,
            ),
        )
        else -> drawPath(path, color)
    }
}

/** Tamaño del icono interior según la forma. */
private fun glyphSize(shape: MiIconShape, base: Float): Dp =
    (base * if (shape == MiIconShape.NONE) 1.25f else shape.glyphScale).dp

@Composable
fun MiHeader(
    batteryPct: Int,
    isEditing: Boolean,
    onOpenEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var time by remember { mutableStateOf(com.supershade.util.ClockFormat.hourMinute(java.util.Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            time = com.supershade.util.ClockFormat.hourMinute(java.util.Date())
            kotlinx.coroutines.delay(5_000L)
        }
    }
    val tint = MaterialTheme.colorScheme.onSurface
    Row(
        modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = UiExtras.miTitle.ifBlank { "Control Center" },
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (batteryPct > 0) "$time · $batteryPct%" else time,
                fontSize = 12.sp,
                color = SubtitleGray,
            )
        }
        IconButton(onClick = onOpenEdit) {
            Icon(if (isEditing) Icons.Default.Check else Icons.Default.Edit, "Edit", tint = tint)
        }
    }
}

/** Tarjetas grandes, cuadrícula de iconos y barra de brillo. */
@Composable
fun MiControlPanel(
    tiles: List<TileDefinition>,
    brightness: Int,
    onBrightnessChange: (Int) -> Unit,
    onTileClick: (TileDefinition) -> Unit,
    onTileLongClick: (TileDefinition) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bigCols = UiExtras.miBigColumns
    val bigCount = bigCols * UiExtras.miBigRows
    val priority = listOf("cell", "wifi", "bt", "hotspot")
    // Primero los cuatro controles principales; los huecos se completan con el resto.
    val main = priority.mapNotNull { id -> tiles.firstOrNull { canonicalTileId(it.id) == id } }
    val ordered = main + tiles.filterNot { it in main }
    val big = ordered.take(bigCount)
    val small = ordered.drop(big.size)

    val cols = UiExtras.miColumns
    val pageSize = cols * UiExtras.miRows
    var showAll by remember { mutableStateOf(false) }
    val visible = if (showAll) small else small.take(pageSize)

    Column(
        modifier.fillMaxWidth().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        big.chunked(bigCols).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { tile ->
                    BigCard(tile, { onTileClick(tile) }, { onTileLongClick(tile) }, Modifier.weight(1f))
                }
                repeat(bigCols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        visible.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { tile ->
                    BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        QuickIcon(tile, maxWidth, { onTileClick(tile) }, { onTileLongClick(tile) })
                    }
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (small.size > pageSize) {
            Box(Modifier.fillMaxWidth().clickable { showAll = !showAll }, contentAlignment = Alignment.Center) {
                Icon(
                    if (showAll) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (showAll) "Show less" else "Show more",
                    tint = SubtitleGray,
                )
            }
        }
        MiBrightnessBar(brightness, onBrightnessChange)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BigCard(
    tile: TileDefinition,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier,
) {
    val active = tile.isActive
    val background = if (active) MaterialTheme.colorScheme.primary else inactiveColor()
    val content = if (active) activeContentColor() else MaterialTheme.colorScheme.onSurface
    val hasSubmenu = canonicalTileId(tile.id) in setOf("wifi", "bt", "hotspot")
    val title = tile.label.ifBlank { humanizeTileLabel(tile.id) }
    Box(
        modifier
            .height(if (UiExtras.miBigColumns >= 3) 84.dp else 72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Switch),
    ) {
        val compact = UiExtras.miBigColumns >= 3
        val isBluetooth = canonicalTileId(tile.id) == "bt"
        val status = tile.subtitle ?: when {
            !active -> "Off"
            isBluetooth -> null
            else -> "On"
        }
        val texts: @Composable (Modifier) -> Unit = { textModifier ->
            Column(textModifier, horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start) {
                // El título se reduce de 15 sp a 12 sp antes de recortarse; nunca se desliza.
                var size by remember(title, UiExtras.spanish, compact) { mutableFloatStateOf(if (compact) 12f else 15f) }
                Text(
                    text = title,
                    fontSize = size.sp,
                    lineHeight = (size + 3).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = content,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (it.hasVisualOverflow && size > 11f) size -= 0.5f },
                )
                if (status != null) {
                    Text(
                        text = status,
                        fontSize = if (compact) 10.sp else 11.5.sp,
                        lineHeight = 14.sp,
                        color = if (active) content.copy(alpha = 0.8f) else SubtitleGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (compact) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                TileGlyph(tile, content, 22.dp)
                texts(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.fillMaxSize().padding(start = 12.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TileGlyph(tile, content, 24.dp)
                texts(Modifier.weight(1f))
            }
        }
        if (hasSubmenu) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(28.dp).clickable(onClick = onLongClick),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Canvas(Modifier.padding(7.dp).size(8.dp)) {
                    val path = Path().apply {
                        moveTo(size.width, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path, content.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickIcon(tile: TileDefinition, maxSize: Dp, onClick: () -> Unit, onLongClick: () -> Unit) {
    // El icono nunca se sale de su celda, aunque haya 5 columnas y el tamaño al máximo.
    val scale = minOf(UiExtras.miIconScale, maxSize.value / 56f)
    val active = tile.isActive
    val shape = UiExtras.miShape
    val content = when {
        !active -> MaterialTheme.colorScheme.onSurface
        shape.isHollow -> MaterialTheme.colorScheme.primary
        else -> activeContentColor()
    }
    val label = tile.label.ifBlank { humanizeTileLabel(tile.id) }
    MiShapeBox(
        shape = shape,
        color = shapeFill(shape, active),
        size = (56 * scale).dp,
        gap = active,
        modifier = Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Switch)
            .semantics {
                contentDescription = label
                stateDescription = if (active) "Active" else "Off"
            },
    ) {
        TileGlyph(tile, content, glyphSize(shape, 24 * scale))
    }
}

@Composable
private fun TileGlyph(tile: TileDefinition, tint: Color, size: Dp) {
    val icon = tileIcon(tile.id, tile.isActive, tile.subtitle)
    val custom = tile.customIcon
    if (icon == Icons.Filled.Widgets && custom != null) {
        Image(custom, null, Modifier.size(size), colorFilter = ColorFilter.tint(tint))
    } else {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun MiBrightnessBar(brightness: Int, onChange: (Int) -> Unit) {
    val context = LocalContext.current
    fun readAuto() = try {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE) ==
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    } catch (_: Exception) { false }
    var isAuto by remember { mutableStateOf(readAuto()) }
    var value by remember { mutableFloatStateOf(brightness.toFloat()) }
    var width by remember { mutableFloatStateOf(1f) }
    val change by rememberUpdatedState(onChange)
    LaunchedEffect(brightness) { value = brightness.toFloat() }

    fun setFromX(x: Float) {
        val next = (1f + (x / width).coerceIn(0f, 1f) * 254f).roundToInt()
        value = next.toFloat()
        isAuto = false
        change(next)
    }

    val custom = LocalShadeColorCustomization.current.brightnessSlider
    val fill = custom ?: MaterialTheme.colorScheme.primary
    val onFill = if (fill.luminance() > 0.52f) Color.Black else Color.White
    val fraction = ((value - 1f) / 254f).coerceIn(0f, 1f)

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MiShapeBox(
            shape = UiExtras.miShape,
            color = shapeFill(UiExtras.miShape, isAuto),
            size = (48 * UiExtras.miIconScale).dp,
            gap = isAuto,
            modifier = Modifier.clickable {
                if (Settings.System.canWrite(context)) {
                    val mode = if (isAuto) Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                    else Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                    try {
                        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
                        isAuto = !isAuto
                    } catch (_: Exception) {}
                } else {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {}
                }
            },
        ) {
            Text(
                text = "A",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = when {
                    !isAuto -> MaterialTheme.colorScheme.onSurface
                    UiExtras.miShape.isHollow -> MaterialTheme.colorScheme.primary
                    else -> activeContentColor()
                },
            )
        }
        Box(
            Modifier
                .weight(1f)
                .height(46.dp)
                .clip(CircleShape)
                .background(inactiveColor())
                .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
                .semantics {
                    contentDescription = "Screen brightness"
                    progressBarRangeInfo = ProgressBarRangeInfo(value, 1f..255f)
                    setProgress { target ->
                        value = target.coerceIn(1f, 255f)
                        change(value.roundToInt())
                        true
                    }
                }
                .pointerInput(Unit) { detectTapGestures { setFromX(it.x) } }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { event, _ ->
                        event.consume()
                        setFromX(event.position.x)
                    }
                },
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(fill))
            Icon(
                Icons.Default.LightMode,
                contentDescription = null,
                tint = if (fraction > 0.12f) onFill else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(20.dp),
            )
        }
    }
}
