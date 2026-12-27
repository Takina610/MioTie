package com.huanchengfly.tieba.post.ui.page.forum

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.glass.IosSegmentedControl
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.segmentedControlBackground
import com.huanchengfly.tieba.post.ui.glass.softScrollEdges
import com.kyant.shapes.Capsule

@Composable
internal fun ForumFilterBar(
    labels: List<String>,
    selected: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    val density = LocalDensity.current
    val style = IosTypography.caption
    val measurer = rememberTextMeasurer()
    val minWidth = remember(labels, style, density, measurer) {
        val widest = labels.maxOf { measurer.measure(it, style, maxLines = 1).size.width }
        with(density) { maxOf(88.dp, widest.toDp() + 24.dp) }
    }
    BoxWithConstraints(modifier) {
        if (minWidth * labels.size + 4.dp <= maxWidth) {
            IosSegmentedControl(
                items = labels.mapIndexed { index, label -> index to label },
                selected = selected,
                onSelected = onSelected,
                height = 36.dp,
                modifier = Modifier.fillMaxWidth(),
            )
            return@BoxWithConstraints
        }

        // The track stays in the viewport. Only labels and the selection move.
        val viewport = maxWidth - 4.dp
        val tabWidth = minWidth.coerceAtMost(viewport)
        val center = with(density) {
            (tabWidth * selected - (viewport - tabWidth) / 2).roundToPx()
                .coerceIn(0, (tabWidth * labels.size - viewport).roundToPx().coerceAtLeast(0))
        }
        val scroll = rememberScrollState(initial = center)
        LaunchedEffect(center, selected) { scroll.animateScrollTo(center) }
        val indicator by animateDpAsState(tabWidth * selected, label = "forum selection")
        Box(
            Modifier.fillMaxWidth().height(36.dp)
                .clip(Capsule())
                .background(colors.segmentedControlBackground)
                .padding(2.dp)
                .clip(Capsule())
                .softScrollEdges(scroll, 14.dp)
                .nestedScroll(FilterScrollBoundary)
                .horizontalScroll(scroll)
        ) {
            Box(
                Modifier.offset { IntOffset(indicator.roundToPx(), 0) }
                    .width(tabWidth).fillMaxHeight()
                    .background(if (colors.isDark) Color(0xFF636366) else Color.White, Capsule())
            )
            Row(Modifier.selectableGroup()) {
                labels.forEachIndexed { index, label ->
                    Box(
                        Modifier.width(tabWidth).fillMaxHeight()
                            .clip(Capsule())
                            .selectable(
                                selected = index == selected,
                                role = Role.Tab,
                                onClick = { onSelected(index) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label, style = style, color = colors.content,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// Keep horizontal overscroll in the filter strip instead of swiping the post pager.
private object FilterScrollBoundary : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) =
        Offset(available.x, 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity) =
        Velocity(available.x, 0f)
}
