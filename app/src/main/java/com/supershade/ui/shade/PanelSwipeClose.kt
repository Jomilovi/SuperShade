package com.supershade.ui.shade

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Cierra el panel deslizando hacia arriba cuando no hay contenido que desplazar.
 * Observa en la pasada inicial: hasta superar el umbral de toque no consume nada (los toques
 * y los gestos horizontales siguen llegando a los hijos); después el gesto es solo del panel.
 * Al soltar, el panel siempre se cierra o vuelve a su sitio.
 */
internal suspend fun AwaitPointerEventScope.trackSwipeUpToClose(
    down: PointerInputChange,
    offset: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    closeDistancePx: Float,
    flingVelocityPx: Float,
    screenHeightPx: Float,
    onThreshold: () -> Unit,
    onClose: () -> Unit,
) {
    val tracker = VelocityTracker()
    var finger = Offset.Zero
    var dragging = false
    var pastThreshold = false
    var panel = 0f
    tracker.addPosition(down.uptimeMillis, finger)
    try {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            val delta = change.positionChangeIgnoreConsumed()
            finger += delta
            tracker.addPosition(change.uptimeMillis, finger)

            if (!dragging && change.pressed) {
                val slop = viewConfiguration.touchSlop
                if (-finger.y > slop && -finger.y > abs(finger.x)) {
                    dragging = true
                    panel = (finger.y + slop).coerceAtMost(0f)
                } else if (abs(finger.x) > slop || finger.y > slop) {
                    // Gesto horizontal o hacia abajo: es de los hijos.
                    break
                }
            } else if (dragging) {
                panel = (panel + delta.y).coerceAtMost(0f)
            }

            if (dragging) {
                change.consume()
                val target = panel
                scope.launch { offset.snapTo(target) }
                val beyond = panel < -closeDistancePx
                if (beyond && !pastThreshold) onThreshold()
                pastThreshold = beyond
            }
            if (!change.pressed) break
        }
    } finally {
        if (dragging) {
            val velocity = tracker.calculateVelocity().y
            val close = panel < -closeDistancePx ||
                (velocity < -flingVelocityPx && panel < -closeDistancePx * 0.15f)
            scope.launch {
                if (close) {
                    offset.animateTo(
                        targetValue = -screenHeightPx,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 480f),
                        initialVelocity = velocity.coerceAtMost(0f),
                    )
                    onClose()
                } else {
                    offset.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 460f))
                }
            }
        }
    }
}

/** Red de seguridad: si nadie terminó el gesto, el panel no queda a medio camino. */
internal suspend fun settlePanelIfStuck(
    offset: Animatable<Float, AnimationVector1D>,
    isOpen: () -> Boolean,
) {
    delay(250L)
    if (isOpen() && !offset.isRunning && offset.value < 0f) {
        offset.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 460f))
    }
}
