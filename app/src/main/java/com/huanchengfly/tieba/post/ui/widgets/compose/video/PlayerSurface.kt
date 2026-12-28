package com.huanchengfly.tieba.post.ui.widgets.compose.video

import android.view.LayoutInflater
import com.huanchengfly.tieba.post.R
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.PlayerView

@Composable
fun PlayerSurface(
    modifier: Modifier = Modifier,
    onDetach: (PlayerView) -> Unit,
    onPlayerViewAvailable: (PlayerView) -> Unit = {}
) {
    AndroidView(
        factory = { context ->
            // A separate SurfaceView layer cannot follow the feed's recorded glass layers.
            LayoutInflater.from(context).inflate(R.layout.inline_video_player, null) as PlayerView
        },
        modifier = modifier,
        onRelease = onDetach,
        update = onPlayerViewAvailable,
    )
}
