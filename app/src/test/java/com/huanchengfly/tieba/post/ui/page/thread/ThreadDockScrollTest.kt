package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadDockScrollTest {
    @Test
    fun collapsesAfterThresholdAndExpandsWhenReturningToTop() {
        val dock = ThreadDockScroll(64f, false)
        dock.onPostScroll(Offset(0f, -45f), Offset.Zero, NestedScrollSource.UserInput)
        assertFalse(dock.compact)
        dock.onPostScroll(Offset(0f, -20f), Offset.Zero, NestedScrollSource.UserInput)
        assertTrue(dock.compact)
        dock.onPostScroll(Offset.Zero, Offset(0f, 5f), NestedScrollSource.UserInput)
        assertFalse(dock.compact)
    }

    @Test
    fun ignoresProgrammaticScrollingAndRespectsAlwaysExpanded() {
        val dock = ThreadDockScroll(64f, false)
        dock.onPostScroll(Offset(0f, -100f), Offset.Zero, NestedScrollSource.SideEffect)
        assertFalse(dock.compact)
        val fixed = ThreadDockScroll(64f, true)
        fixed.onPostScroll(Offset(0f, -100f), Offset.Zero, NestedScrollSource.UserInput)
        assertFalse(fixed.compact)
    }
}
