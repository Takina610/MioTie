package com.huanchengfly.tieba.post.ui

import android.os.Build
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventInput
import kotlin.math.abs

// Android 13 delivers the completed system back event, but no animation progress.
// Feed edge drags into the same dispatcher as system back, preserving child handlers.
private class EdgeBackInput : NavigationEventInput() {
    fun start(event: NavigationEvent) = dispatchOnBackStarted(event)
    fun move(event: NavigationEvent) = dispatchOnBackProgressed(event)
    fun cancel() = dispatchOnBackCancelled()
    fun finish() = dispatchOnBackCompleted()
}

@Composable
internal fun Modifier.android13BackPreview(
    dispatcher: NavigationEventDispatcher,
    enabled: Boolean,
    slideEasing: Easing,
): Modifier {
    if (!enabled || Build.VERSION.SDK_INT != Build.VERSION_CODES.TIRAMISU) return this
    val input = remember(dispatcher) { EdgeBackInput() }
    DisposableEffect(dispatcher, input) {
        dispatcher.addInput(input)
        onDispose { dispatcher.removeInput(input) }
    }
    val density = LocalDensity.current
    // MIUI intercepts the outer ~20dp in a separate window, even with exclusions.
    val edge = with(density) { 44.dp.toPx() }
    // Android limits system gesture exclusions to 200dp per vertical edge.
    val halfHeight = with(density) { 100.dp.toPx() }
    return this
        .systemGestureExclusion {
            val mid = it.size.height / 2f
            Rect(0f, mid - halfHeight, edge, mid + halfHeight)
        }
        .systemGestureExclusion {
            val mid = it.size.height / 2f
            val right = it.size.width.toFloat()
            Rect(right - edge, mid - halfHeight, right, mid + halfHeight)
        }
        .pointerInput(input, edge, slideEasing) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val left = down.position.x <= edge
                if (!left && down.position.x < size.width - edge) return@awaitEachGesture
                val side = if (left) NavigationEvent.EDGE_LEFT else NavigationEvent.EDGE_RIGHT
                val direction = if (left) 1f else -1f
                val velocity = VelocityTracker()
                velocity.addPosition(down.uptimeMillis, down.position)
                val slop = viewConfiguration.touchSlop
                var active = false
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                        if (change.id != down.id || change.isConsumed) break
                        val delta = change.position - down.position
                        val travel = direction * delta.x
                        velocity.addPosition(change.uptimeMillis, change.position)
                        if (!active) {
                            if (!change.pressed || travel < -slop) break
                            if (abs(delta.y) > slop && abs(delta.y) > travel) break
                            if (travel <= slop) continue
                            input.start(NavigationEvent(side, 0f, down.position.x, down.position.y))
                            active = true
                        }
                        change.consume()
                        if (!change.pressed) {
                            val speed = velocity.calculateVelocity().x * direction
                            val fling = 600.dp.toPx()
                            if (speed > fling || (speed > -fling && travel > size.width * 0.28f)) {
                                active = false
                                input.finish()
                            }
                            break
                        }
                        val progress = slideEasing.seekFraction((travel - slop) / size.width)
                        input.move(NavigationEvent(side, progress, change.position.x, change.position.y))
                    }
                } finally {
                    if (active) input.cancel()
                }
            }
        }
}

// NavHost seeks the animation timeline. Invert the monotone slide easing so the
// page travels by the finger distance, while normal navigation keeps its spring.
private fun Easing.seekFraction(distance: Float): Float {
    if (distance <= 0f || distance >= 1f) return distance.coerceIn(0f, 1f)
    var low = 0f
    var high = 1f
    repeat(12) {
        val mid = (low + high) / 2f
        if (transform(mid) < distance) low = mid else high = mid
    }
    return (low + high) / 2f
}
