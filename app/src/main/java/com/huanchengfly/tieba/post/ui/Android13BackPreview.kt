package com.huanchengfly.tieba.post.ui

import android.os.Build
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.composed
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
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

// Hit testing decides ownership on the initial down. Keep it for the entire
// gesture, even if the finger leaves the media bounds or the pager moves.
private class SwipeTarget { var excluded = false }
private val LocalSwipeTarget = staticCompositionLocalOf<SwipeTarget?> { null }

internal fun Modifier.excludeSwipeBack(enabled: Boolean = true): Modifier = if (!enabled) this else composed {
    val target = LocalSwipeTarget.current ?: return@composed this
    pointerInput(target) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            target.excluded = true
        }
    }
}

@Composable
internal fun SwipeBackHost(
    dispatcher: NavigationEventDispatcher,
    entry: NavBackStackEntry?,
    preview: Boolean,
    slideEasing: Easing,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val target = remember { SwipeTarget() }
    CompositionLocalProvider(LocalSwipeTarget provides target) {
        Box(Modifier.fillMaxSize().swipeBack(dispatcher, entry, preview, slideEasing, target, onBack)) {
            content()
        }
    }
}

private class EdgeBackInput : NavigationEventInput() {
    fun start(event: NavigationEvent) = dispatchOnBackStarted(event)
    fun move(event: NavigationEvent) = dispatchOnBackProgressed(event)
    fun cancel() = dispatchOnBackCancelled()
    fun finish() = dispatchOnBackCompleted()
}

@Composable
private fun Modifier.swipeBack(
    dispatcher: NavigationEventDispatcher,
    entry: NavBackStackEntry?,
    preview: Boolean,
    slideEasing: Easing,
    target: SwipeTarget,
    onBack: () -> Unit,
): Modifier {
    if (entry == null) return this
    val legacyEdges = preview && Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU
    val input = remember(dispatcher) { EdgeBackInput() }
    DisposableEffect(dispatcher, input) {
        dispatcher.addInput(input)
        onDispose { dispatcher.removeInput(input) }
    }
    val screenDensity = LocalDensity.current
    // MIUI intercepts the outer ~20dp in a separate window, even with exclusions.
    val edge = with(screenDensity) { 44.dp.toPx() }
    // Android limits system gesture exclusions to 200dp per vertical edge.
    val halfHeight = with(screenDensity) { 100.dp.toPx() }
    val surface = if (!legacyEdges) this else this
        .systemGestureExclusion {
            val mid = it.size.height / 2f
            Rect(0f, mid - halfHeight, edge, mid + halfHeight)
        }
        .systemGestureExclusion {
            val mid = it.size.height / 2f
            val right = it.size.width.toFloat()
            Rect(right - edge, mid - halfHeight, right, mid + halfHeight)
        }
    return surface.pointerInput(input, entry, preview, edge, slideEasing) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (entry.lifecycle.currentState != Lifecycle.State.RESUMED) return@awaitEachGesture
            target.excluded = false
            awaitPointerEvent(PointerEventPass.Final)
            if (target.excluded) return@awaitEachGesture
            val right = legacyEdges && down.position.x >= size.width - edge
            val side = if (right) NavigationEvent.EDGE_RIGHT else NavigationEvent.EDGE_LEFT
            val direction = if (right) -1f else 1f
            val velocity = VelocityTracker()
            velocity.addPosition(down.uptimeMillis, down.position)
            val slop = viewConfiguration.touchSlop * 0.75f
            var active = false
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull() ?: break
                    if (change.id != down.id || change.isConsumed) break
                    val delta = change.position - down.position
                    val travel = direction * delta.x
                    velocity.addPosition(change.uptimeMillis, change.position)
                    if (!active) {
                        if (!change.pressed || entry.lifecycle.currentState != Lifecycle.State.RESUMED) break
                        when (swipeIntent(travel, delta.y, slop,
                            change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis)) {
                            SwipeIntent.Wait -> continue
                            SwipeIntent.Ignore -> break
                            SwipeIntent.Back -> Unit
                        }
                        if (preview) input.start(NavigationEvent(side, 0f, down.position.x, down.position.y))
                        active = true
                    }
                    change.consume()
                    if (!change.pressed) {
                        val speed = velocity.calculateVelocity().x * direction
                        if (shouldFinishBack(travel, size.width, speed, screenDensity.density)) {
                            active = false
                            if (preview) input.finish() else onBack()
                        }
                        break
                    }
                    if (!preview) continue
                    val progress = slideEasing.seekFraction((travel - slop) / size.width)
                    input.move(NavigationEvent(side, progress, change.position.x, change.position.y))
                }
            } finally {
                if (active && preview) input.cancel()
            }
        }
    }
}

internal enum class SwipeIntent { Wait, Ignore, Back }

internal fun swipeIntent(dx: Float, dy: Float, slop: Float, longPress: Boolean): SwipeIntent = when {
    longPress -> SwipeIntent.Ignore
    abs(dx) <= slop && abs(dy) <= slop -> SwipeIntent.Wait
    dx > slop && dx >= 1.85f * abs(dy) -> SwipeIntent.Back
    else -> SwipeIntent.Ignore
}

internal fun shouldFinishBack(travel: Float, width: Int, speed: Float, density: Float): Boolean {
    val distance = minOf(width * 0.14f, 56f * density)
    val fling = 400f * density
    if (speed <= -fling || travel < 12f * density) return false
    return travel >= distance || speed >= fling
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
