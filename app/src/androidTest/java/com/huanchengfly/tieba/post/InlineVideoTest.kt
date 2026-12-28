package com.huanchengfly.tieba.post

import android.graphics.Color
import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.core.view.allViews
import androidx.lifecycle.Lifecycle
import androidx.test.platform.app.InstrumentationRegistry
import com.huanchengfly.tieba.post.ui.glass.recordBackdropSource
import com.huanchengfly.tieba.post.ui.glass.rememberRecordedBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.VideoPlayer
import org.junit.Rule
import org.junit.Test
import java.io.File

class InlineVideoTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rendersBeforeAndAfterBackgrounding() {
        val activity = compose.activity
        val clip = File(activity.cacheDir, "inline-test-red.mp4")
        InstrumentationRegistry.getInstrumentation().context.assets.open("red-frame.mp4").use { input ->
            clip.outputStream().use { input.copyTo(it) }
        }
        try {
            compose.setContent {
                Box(Modifier.fillMaxSize().recordBackdropSource(rememberRecordedBackdrop())) {
                    VideoPlayer(clip.toURI().toString(), "")
                }
            }
            compose.onNodeWithContentDescription(activity.getString(R.string.btn_play)).performClick()
            fun awaitRedFrame() {
                compose.waitUntil(10000) {
                    compose.runOnUiThread {
                        val texture = activity.window.decorView.allViews.filterIsInstance<TextureView>().firstOrNull()
                        val frame = texture?.getBitmap(1, 1) ?: return@runOnUiThread false
                        val pixel = frame.getPixel(0, 0)
                        frame.recycle()
                        Color.red(pixel) > 200 && Color.green(pixel) < 50
                    }
                }
            }
            awaitRedFrame()
            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            awaitRedFrame()
        } finally {
            clip.delete()
        }
    }
}
