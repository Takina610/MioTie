package com.huanchengfly.tieba.post.ui.widgets.compose.video

import android.os.Build
import android.view.WindowManager.LayoutParams
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
internal fun FullScreenVideo(controller: DefaultVideoPlayerController) {
    Dialog(
        onDismissRequest = { if (controller.currentState { it.isFullScreen }) controller.toggleFullScreen() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        DisposableEffect(window) {
            window.setLayout(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
            onDispose { bars.show(WindowInsetsCompat.Type.systemBars()) }
        }

        val size by controller.collect { videoSize }
        // Rotate the playback layer and its touch targets together, leaving the feed in place.
        Box(Modifier.fillMaxSize().background(Color.Black).layout { measurable, constraints ->
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            val rotate = (size.first - size.second) * (w - h) < 0
            val child = measurable.measure(if (rotate) Constraints.fixed(h, w) else constraints)
            layout(w, h) {
                child.placeWithLayer((w - child.width) / 2, (h - child.height) / 2) {
                    rotationZ = if (rotate) 90f else 0f
                }
            }
        }) {
            VideoPlayer(controller, Modifier.fillMaxSize())
        }
    }
}
