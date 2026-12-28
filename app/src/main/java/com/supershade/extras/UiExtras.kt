package com.supershade.extras

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Forma de los iconos rápidos del estilo Control Center. */
enum class MiIconShape(val id: String, val label: String) {
    EMBLEM("emblem", "Emblem"),
    CIRCLE("circle", "Circle"),
    ROUNDED("rounded", "Rounded"),
    SQUARE("square", "Square"),
}

/** Personalización añadida en este fork. Se guarda aparte para no alterar los ajustes originales. */
object UiExtras {
    private const val PREFS = "ui_extras"

    var spanish by mutableStateOf(true)
        private set
    var pureBlack by mutableStateOf(true)
        private set
    var swipeUpClose by mutableStateOf(true)
        private set
    var simName by mutableStateOf("")
        private set
    var hideFeedHeader by mutableStateOf(false)
        private set

    var headsUpEnabled by mutableStateOf(true)
        private set
    var headsUpHideFullscreen by mutableStateOf(false)
        private set
    var headsUpColorChip by mutableStateOf(false)
        private set
    var headsUpNoChip by mutableStateOf(false)
        private set
    var headsUpSeconds by mutableStateOf(5)
        private set

    var miStyle by mutableStateOf(true)
        private set
    var miTitle by mutableStateOf("")
        private set
    var miShape by mutableStateOf(MiIconShape.EMBLEM)
        private set
    var miColumns by mutableStateOf(4)
        private set
    var miRows by mutableStateOf(2)
        private set
    var miBigColumns by mutableStateOf(2)
        private set
    var miBigRows by mutableStateOf(2)
        private set
    var miIconScale by mutableStateOf(1f)
        private set

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        miStyle = p.getBoolean("mi_style", true)
        miTitle = p.getString("mi_title", "").orEmpty()
        miShape = MiIconShape.entries.firstOrNull { it.id == p.getString("mi_shape", null) } ?: MiIconShape.EMBLEM
        miColumns = p.getInt("mi_columns", 4).coerceIn(3, 5)
        miRows = p.getInt("mi_rows", 2).coerceIn(1, 4)
        miBigColumns = p.getInt("mi_big_columns", 2).coerceIn(1, 2)
        miBigRows = p.getInt("mi_big_rows", 2).coerceIn(1, 3)
        miIconScale = p.getFloat("mi_icon_scale", 1f).coerceIn(0.8f, 1.3f)
        spanish = p.getBoolean("spanish", true)
        pureBlack = p.getBoolean("pure_black", true)
        swipeUpClose = p.getBoolean("swipe_up_close", true)
        simName = p.getString("sim_name", "").orEmpty()
        hideFeedHeader = p.getBoolean("hide_feed_header", false)
        headsUpEnabled = p.getBoolean("heads_up_enabled", true)
        headsUpHideFullscreen = p.getBoolean("heads_up_hide_fullscreen", false)
        headsUpColorChip = p.getBoolean("heads_up_color_chip", false)
        headsUpNoChip = p.getBoolean("heads_up_no_chip", false)
        headsUpSeconds = p.getInt("heads_up_seconds", 5).coerceIn(2, 15)
    }

    fun updateSpanish(context: Context, value: Boolean) {
        spanish = value
        edit(context) { putBoolean("spanish", value) }
    }

    fun updatePureBlack(context: Context, value: Boolean) {
        pureBlack = value
        edit(context) { putBoolean("pure_black", value) }
    }

    fun updateSwipeUpClose(context: Context, value: Boolean) {
        swipeUpClose = value
        edit(context) { putBoolean("swipe_up_close", value) }
    }

    fun updateHideFeedHeader(context: Context, value: Boolean) {
        hideFeedHeader = value
        edit(context) { putBoolean("hide_feed_header", value) }
    }

    fun updateSimName(context: Context, value: String) {
        simName = value
        edit(context) { putString("sim_name", value) }
    }

    fun updateHeadsUpEnabled(context: Context, value: Boolean) {
        headsUpEnabled = value
        edit(context) { putBoolean("heads_up_enabled", value) }
    }

    fun updateHeadsUpHideFullscreen(context: Context, value: Boolean) {
        headsUpHideFullscreen = value
        edit(context) { putBoolean("heads_up_hide_fullscreen", value) }
    }

    fun updateHeadsUpColorChip(context: Context, value: Boolean) {
        headsUpColorChip = value
        edit(context) { putBoolean("heads_up_color_chip", value) }
    }

    fun updateHeadsUpNoChip(context: Context, value: Boolean) {
        headsUpNoChip = value
        edit(context) { putBoolean("heads_up_no_chip", value) }
    }

    fun updateHeadsUpSeconds(context: Context, value: Int) {
        headsUpSeconds = value.coerceIn(2, 15)
        edit(context) { putInt("heads_up_seconds", headsUpSeconds) }
    }

    fun updateMiStyle(context: Context, value: Boolean) {
        miStyle = value
        edit(context) { putBoolean("mi_style", value) }
    }

    fun updateMiTitle(context: Context, value: String) {
        miTitle = value
        edit(context) { putString("mi_title", value) }
    }

    fun updateMiShape(context: Context, value: MiIconShape) {
        miShape = value
        edit(context) { putString("mi_shape", value.id) }
    }

    fun updateMiGrid(context: Context, rows: Int, columns: Int) {
        miRows = rows
        miColumns = columns
        edit(context) { putInt("mi_rows", rows).putInt("mi_columns", columns) }
    }

    fun updateMiBigGrid(context: Context, rows: Int, columns: Int) {
        miBigRows = rows
        miBigColumns = columns
        edit(context) { putInt("mi_big_rows", rows).putInt("mi_big_columns", columns) }
    }

    fun updateMiIconScale(context: Context, value: Float) {
        miIconScale = value.coerceIn(0.8f, 1.3f)
        edit(context) { putFloat("mi_icon_scale", miIconScale) }
    }

    private fun edit(context: Context, block: android.content.SharedPreferences.Editor.() -> Unit) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply(block).apply()
    }
}
