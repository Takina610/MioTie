package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedSpinner
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun PullRefreshLogoIndicator(
    refreshing: Boolean,
    state: PullRefreshState,
    modifier: Modifier = Modifier,
) {
    val progress = state.progress
    // 仅手势下拉过的刷新才展开指示器;程序性刷新(进页预载/静默刷新)不显示,
    // 避免进入页面时顶部凭空悬一只刷新圆
    var gesturePulled by remember { mutableStateOf(false) }
    LaunchedEffect(progress, refreshing) {
        if (progress > 0f) gesturePulled = true
        else if (!refreshing) gesturePulled = false
    }
    if (progress <= 0f && (!refreshing || !gesturePulled)) return

    val reveal = if (refreshing) 1f else progress.coerceIn(0f, 1f)
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Box(Modifier.graphicsLayer {
            translationY = 14.dp.toPx() * reveal
            scaleX = reveal
            scaleY = reveal
            alpha = reveal
        }) {
            if (refreshing) FeedSpinner(26.dp)
            else PullSpokes(reveal)
        }
    }
}

@Composable
internal fun PullSpokes(reveal: Float? = null, size: Dp = 26.dp) {
    val tick = if (reveal == null) rememberInfiniteTransition(label = "spinner").animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "step"
    ) else null
    val tint = LocalGlassColors.current.secondaryContent
    Canvas(Modifier.size(size)) {
        val radius = this.size.minDimension / 2
        repeat(8) { index ->
            rotate(index * 45f) {
                drawLine(
                    color = tint,
                    start = center - Offset(0f, radius * 0.52f),
                    end = center - Offset(0f, radius * 0.88f),
                    strokeWidth = radius * 0.20f,
                    cap = StrokeCap.Round,
                    alpha = if (reveal != null) (reveal * 8 - index).coerceIn(0f, 1f)
                        else 1f - ((tick!!.value.toInt() - index + 8) % 8) * 0.1f
                )
            }
        }
    }
}
