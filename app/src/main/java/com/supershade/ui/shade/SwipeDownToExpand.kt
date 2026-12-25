package com.supershade.ui.shade

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange

/** Indica si la lista de notificaciones todavía puede desplazarse hacia arriba. */
val LocalFeedCanScrollUp = compositionLocalOf<() -> Boolean> { { false } }

/**
 * Expande la notificación al deslizarla hacia abajo. Solo actúa con la lista en el tope,
 * para no impedir que se pueda volver a subir.
 */
fun Modifier.swipeDownToExpand(expanded: Boolean, onExpand: () -> Unit): Modifier = composed {
    val canScrollUp = LocalFeedCanScrollUp.current
    val isExpanded by rememberUpdatedState(expanded)
    val expand by rememberUpdatedState(onExpand)
    pointerInput(canScrollUp) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (isExpanded || canScrollUp()) return@awaitEachGesture
            val start = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                if (overSlop > 0f) change.consume()
            }
            if (start != null) {
                expand()
                drag(start.id) { if (it.positionChange().y != 0f) it.consume() }
            }
        }
    }
}
