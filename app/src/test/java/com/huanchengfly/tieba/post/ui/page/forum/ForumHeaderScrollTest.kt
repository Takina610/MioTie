package com.huanchengfly.tieba.post.ui.page.forum

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ForumHeaderScrollTest {
    private val header = ForumHeaderScroll()
    private val input = NestedScrollSource.UserInput

    @Test
    fun horizontalSwipeKeepsHeaderAndPassesThroughToPager() {
        header.visibleHeight(200)
        header.onPreScroll(Offset(0f, -50f), input)
        assertEquals(Offset.Zero, header.onPreScroll(Offset(300f, 0f), input))
        assertEquals(Offset.Zero, header.onPostScroll(Offset.Zero, Offset(-300f, 0f), input))
        assertEquals(150, header.visibleHeight(200))
    }

    @Test
    fun headerOnlyConsumesItsOwnHeightAndLeavesTheRestForRefresh() {
        header.visibleHeight(200)
        assertEquals(-200f, header.onPreScroll(Offset(0f, -300f), input).y, 0.001f)
        assertTrue(header.collapsed)
        assertEquals(Offset.Zero, header.onPreScroll(Offset(0f, 150f), input))
        assertEquals(200f, header.onPostScroll(Offset.Zero, Offset(0f, 300f), input).y, 0.001f)
        assertEquals(200, header.visibleHeight(200))
    }
}
