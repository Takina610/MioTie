package com.huanchengfly.tieba.post.ui.page.photoview

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.layout.ContentScale
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoTransitionTest {
    @Test
    fun expandsCroppedThumbnailWithoutStretching() {
        val image = Size(200f, 100f)
        val start = Rect(50f, 60f, 150f, 160f).photoBounds(image, ContentScale.Crop)
        val end = Rect(0f, 0f, 400f, 800f).photoBounds(image, ContentScale.Fit)
        assertEquals(Rect(0f, 60f, 200f, 160f), start)
        assertEquals(Rect(0f, 300f, 400f, 500f), end)
        val middle = lerp(start, end, 0.5f)
        assertEquals(2f, middle.width / middle.height, 0.001f)
    }

    @Test
    fun preservesScrolledPortraitPosition() {
        val slot = Rect(0f, -500f, 300f, 400f)
        val image = Size(100f, 300f)
        assertEquals(slot, slot.photoBounds(image, ContentScale.Crop))
        val screen = Rect(0f, 0f, 400f, 600f)
        assertEquals(Rect(100f, 0f, 300f, 600f), screen.photoBounds(image, ContentScale.Fit))
    }
}
