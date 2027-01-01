package com.huanchengfly.tieba.post.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeBackTest {
    @Test fun onlyHorizontalRightDragStartsBack() {
        assertEquals(SwipeIntent.Wait, swipeIntent(7f, 5f, 10f, false))
        assertEquals(SwipeIntent.Back, swipeIntent(18f, -5f, 10f, false))
        assertEquals(SwipeIntent.Ignore, swipeIntent(-18f, 5f, 10f, false))
        assertEquals(SwipeIntent.Ignore, swipeIntent(17f, 10f, 10f, false))
        assertEquals(SwipeIntent.Ignore, swipeIntent(13f, 12f, 10f, false))
        assertEquals(SwipeIntent.Ignore, swipeIntent(3f, -16f, 10f, false))
        assertEquals(SwipeIntent.Ignore, swipeIntent(26f, 1f, 10f, true))
    }

    @Test fun releaseUsesDistanceAndDirection() {
        assertFalse(shouldFinishBack(100f, 1080, 0f, 3f))
        assertTrue(shouldFinishBack(155f, 1080, 0f, 3f))
        assertTrue(shouldFinishBack(45f, 1080, 1400f, 3f))
        assertFalse(shouldFinishBack(22f, 1080, 1600f, 3f))
        assertFalse(shouldFinishBack(340f, 1080, -1400f, 3f))
        assertTrue(shouldFinishBack(170f, 2200, 0f, 3f))
    }
}
