package com.huanchengfly.tieba.post.ui.glass

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.coroutines.coroutineContext

internal class SearchButtonBounds {
    var rect: Rect? = null
    var returning by mutableStateOf<SearchReturn?>(null)
}

internal class SearchReturn(val source: Rect?, val colors: GlassColors, initialWidth: Float) {
    val width = mutableFloatStateOf(initialWidth)
}
internal val LocalSearchButtonBounds = staticCompositionLocalOf { SearchButtonBounds() }

@Composable
internal fun searchBottomInsets(): WindowInsets =
    WindowInsets.systemBars.union(WindowInsets(bottom = IosSearchBottomMargin))
        .union(WindowInsets.ime.add(WindowInsets(bottom = 16.dp))).only(WindowInsetsSides.Bottom)

// Keep the shrinking capsule above both pages while the navigator crossfades them.
@Composable
internal fun BoxScope.SearchReturnLayer(button: SearchButtonBounds) {
    val motion = button.returning ?: return
    val width = motion.width
    LaunchedEffect(motion) {
        width.animateSearchWidth(0f, 220)
        if (button.returning === motion) button.returning = null
    }
    SearchOutline(
        widthProgress = { width.floatValue },
        source = motion.source,
        colors = motion.colors,
        returning = true,
        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .windowInsetsPadding(searchBottomInsets()).padding(horizontal = IosSearchHorizontalMargin)
            .height(IosSearchContentBottomPadding - 8.dp)
            .graphicsLayer { alpha = (width.floatValue * 6f).coerceIn(0f, 1f) },
    )
}

// Loading the landing page can delay a frame on first entry. Limit the time consumed
// by that frame so it cannot skip the entire expansion. Respect system animation scale.
internal suspend fun MutableFloatState.animateSearchWidth(target: Float, durationMillis: Int) {
    val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val start = floatValue
    if (scale <= 0f || start == target) {
        floatValue = target
        return
    }
    val duration = durationMillis * scale * 1_000_000f
    var previous = withFrameNanos { it }
    var elapsed = 0f
    while (elapsed < duration) {
        val frame = withFrameNanos { it }
        elapsed += (frame - previous).coerceAtMost(48_000_000L)
        previous = frame
        floatValue = lerp(start, target, FastOutSlowInEasing.transform((elapsed / duration).coerceAtMost(1f)))
    }
}

@Composable
internal fun SearchOutline(
    widthProgress: () -> Float,
    source: Rect?,
    colors: GlassColors,
    modifier: Modifier,
    returning: Boolean = false,
) {
    val density = LocalDensity.current
    val margin = with(density) { IosSearchHorizontalMargin.toPx() }
    val diameter = source?.let { minOf(it.width, it.height) } ?: with(density) { 56.dp.toPx() }
    val startX = source?.let { it.center.x - margin - diameter / 2f }
    val reveal = { if (returning) 0f else ((widthProgress() - 0.82f) / 0.18f).coerceIn(0f, 1f) }
    // Keep the editor and its IME connection at their final size. Only the outline and
    // magnifier move, so the glass surface never has to chase a resizing text layout.
    BoxWithConstraints(modifier.drawBehind {
        val progress = widthProgress()
        val alpha = 1f - reveal()
        if (alpha <= 0f) return@drawBehind
        val height = lerp(diameter, size.height, progress)
        val left = lerp(startX ?: (size.width - diameter), 0f, progress)
        val right = lerp((startX ?: (size.width - diameter)) + diameter,
            size.width - size.height - 11.dp.toPx(), progress)
        val top = size.height - height
        val radius = CornerRadius(height / 2f)
        val bounds = Size((right - left).coerceAtLeast(0f), height)
        val fill = if (colors.isDark) Color(0xFF303033) else Color.White
        drawRoundRect(fill, Offset(left, top), bounds, radius, alpha = alpha * 0.94f)
        drawRoundRect(colors.content, Offset(left, top), bounds, radius,
            alpha = alpha * 0.12f, style = Stroke(1.dp.toPx()))
    }) {
        val width = maxWidth
        val height = maxHeight
        SfIcon(
            SfSymbol.Search, null, size = 24.dp, tint = colors.content,
            modifier = Modifier.graphicsLayer {
                val progress = widthProgress()
                val start = startX ?: (width.toPx() - diameter)
                translationX = lerp(start + diameter / 2f, 21.dp.toPx(), progress) - size.width / 2f
                translationY = lerp(height.toPx() - diameter / 2f, height.toPx() / 2f, progress) - size.height / 2f
                scaleX = lerp(1f, 0.72f, progress)
                scaleY = scaleX
                alpha = 1f - reveal()
            },
        )
    }
}
