package com.huanchengfly.tieba.post.ui.page.forum

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ForumHomeScrollTest {
    private val header = ForumHomeScroll().apply { updateRanges(120f, 200f) }
    private val input = NestedScrollSource.UserInput
    private val clock = object : MonotonicFrameClock {
        private var time = 0L
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            time += 16_000_000
            return onFrame(time)
        }
    }

    private fun drag(y: Float) = if (y < 0f) {
        header.onPreScroll(Offset(0f, y), input).y
    } else {
        header.onPostScroll(Offset.Zero, Offset(0f, y), input).y
    }

    @Test
    fun releasesSnapToTheNearestStageInBothDirections() = runBlocking(clock) {
        assertEquals(1f, header.position, 0f)
        for ((delta, expected) in listOf(
            50f to 1f, 70f to 0f, -85f to 1f, -90f to 1f, -120f to 2f, 115f to 1f
        )) {
            drag(delta)
            header.onPreFling(Velocity.Zero)
            assertEquals(expected, header.position, 0.001f)
        }
    }

    @Test
    fun passesExcessScrollToPostsAndRefresh() {
        assertEquals(-200f, drag(-400f), 0.001f)
        assertEquals(320f, drag(500f), 0.001f)
        header.expand()
        assertEquals(1f, header.position, 0f)
        header.updateRanges(0f, 200f)
        assertEquals(0f, drag(100f), 0f)
        assertEquals(1f, header.position, 0f)
    }
}
