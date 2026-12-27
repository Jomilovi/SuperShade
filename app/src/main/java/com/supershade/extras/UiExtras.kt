package com.supershade.extras

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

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

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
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

    private fun edit(context: Context, block: android.content.SharedPreferences.Editor.() -> Unit) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply(block).apply()
    }
}
