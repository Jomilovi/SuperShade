package com.supershade.ui.shade.mi

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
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

/** Fondo con la forma elegida (emblema, círculo, cuadrado redondeado o cuadrado). */
@Composable
fun MiShapeBox(
    shape: MiIconShape,
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (shape == MiIconShape.EMBLEM) {
            Image(
                painter = painterResource(R.drawable.ic_mi_emblem),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val clip = when (shape) {
                MiIconShape.CIRCLE -> CircleShape
                MiIconShape.ROUNDED -> RoundedCornerShape(size * 0.3f)
                else -> RoundedCornerShape(4.dp)
            }
            Box(Modifier.fillMaxSize().clip(clip).background(color))
        }
        content()
    }
}

@Composable
fun MiHeader(
    batteryPct: Int,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit,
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
        IconButton(onClick = onOpenThemes) { Icon(Icons.Default.Palette, "Themes", tint = tint) }
        IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, "Settings", tint = tint) }
        IconButton(onClick = onOpenEdit) { Icon(Icons.Default.Edit, "Edit", tint = tint) }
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
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        QuickIcon(tile, { onTileClick(tile) }, { onTileLongClick(tile) })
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
            .height(72.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Switch),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TileGlyph(tile, content, 24.dp)
            Column(Modifier.weight(1f)) {
                // El título se reduce de 15 sp a 12 sp antes de recortarse; nunca se desliza.
                var size by remember(title, UiExtras.spanish) { mutableFloatStateOf(15f) }
                Text(
                    text = title,
                    fontSize = size.sp,
                    lineHeight = (size + 3).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = content,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (it.hasVisualOverflow && size > 12f) size -= 0.5f },
                )
                Text(
                    text = tile.subtitle ?: if (active) "On" else "Off",
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = if (active) content.copy(alpha = 0.8f) else SubtitleGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hasSubmenu) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(28.dp).clickable(onClick = onLongClick),
                contentAlignment = Alignment.BottomEnd,
            ) {
                androidx.compose.foundation.Canvas(Modifier.padding(7.dp).size(8.dp)) {
                    val path = androidx.compose.ui.graphics.Path().apply {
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
private fun QuickIcon(tile: TileDefinition, onClick: () -> Unit, onLongClick: () -> Unit) {
    val scale = UiExtras.miIconScale
    val active = tile.isActive
    val content = if (active) activeContentColor() else MaterialTheme.colorScheme.onSurface
    val label = tile.label.ifBlank { humanizeTileLabel(tile.id) }
    MiShapeBox(
        shape = UiExtras.miShape,
        color = if (active) MaterialTheme.colorScheme.primary else inactiveColor(),
        size = (54 * scale).dp,
        modifier = Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Switch)
            .semantics {
                contentDescription = label
                stateDescription = if (active) "Active" else "Off"
            },
    ) {
        TileGlyph(tile, content, (24 * scale).dp)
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
            color = if (isAuto) MaterialTheme.colorScheme.primary else inactiveColor(),
            size = 46.dp,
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
                color = if (isAuto) activeContentColor() else MaterialTheme.colorScheme.onSurface,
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

/** Barra inferior: tocar o deslizar hacia arriba cierra el panel. */
@Composable
fun MiHandle(onClose: () -> Unit) {
    val close by rememberUpdatedState(onClose)
    Box(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clickable { close() }
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -24.dp.toPx()) close() },
                ) { event, amount ->
                    event.consume()
                    total += amount
                }
            }
            .semantics { contentDescription = "Close panel" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(110.dp).height(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface))
    }
}
