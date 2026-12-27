package com.huanchengfly.tieba.post.ui.page.forum

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

// One collapse position for the forum. Each category keeps its own LazyListState.
internal class ForumHeaderScroll(initialFraction: Float = 0f) : NestedScrollConnection {
    private var fraction by mutableFloatStateOf(initialFraction)
    private var height = 0
    val offsetPx get() = height * fraction
    val progress get() = fraction
    val collapsed get() = fraction >= 1f

    fun expand() {
        fraction = 0f
    }

    fun visibleHeight(measured: Int): Int {
        height = measured
        return (height * (1f - fraction)).roundToInt()
    }

    private fun move(delta: Float): Offset {
        if (height == 0 || delta == 0f) return Offset.Zero
        val before = fraction
        fraction = (before - delta / height).coerceIn(0f, 1f)
        return Offset(0f, (before - fraction) * height)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource) =
        move(available.y.coerceAtMost(0f))

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) =
        move(available.y.coerceAtLeast(0f))

    companion object {
        val saver = Saver<ForumHeaderScroll, Float>(
            save = { it.fraction },
            restore = { ForumHeaderScroll(it) },
        )
    }
}

internal fun Modifier.collapsibleForumHeader(scroll: ForumHeaderScroll): Modifier =
    clipToBounds().layout { measurable, constraints ->
        val content = measurable.measure(constraints)
        val visible = scroll.visibleHeight(content.height)
        layout(content.width, visible) {
            content.placeRelative(0, visible - content.height)
        }
    }
