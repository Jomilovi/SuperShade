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

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        spanish = p.getBoolean("spanish", true)
        pureBlack = p.getBoolean("pure_black", true)
        swipeUpClose = p.getBoolean("swipe_up_close", true)
        simName = p.getString("sim_name", "").orEmpty()
        hideFeedHeader = p.getBoolean("hide_feed_header", false)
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

    private fun edit(context: Context, block: android.content.SharedPreferences.Editor.() -> Unit) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply(block).apply()
    }
}
