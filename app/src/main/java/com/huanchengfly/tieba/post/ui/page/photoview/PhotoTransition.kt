package com.huanchengfly.tieba.post.ui.page.photoview

import com.huanchengfly.tieba.post.MainActivityV2
import com.huanchengfly.tieba.post.findActivity
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.findRootCoordinates
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.unit.toSize
import com.huanchengfly.tieba.post.models.PhotoViewData
import java.lang.ref.WeakReference
import java.util.UUID

// Keep the loaded thumbnail in the source composition. Never parcel a bitmap or retain its Activity.
internal class PhotoOrigin(
    val bounds: Rect,
    val visibleBounds: Rect,
    val scale: ContentScale,
    val painter: WeakReference<Painter>,
    val windowSize: Size,
    val token: String = UUID.randomUUID().toString(),
)

private const val ORIGIN = "photo_transition_origin"
private var lastOrigin: PhotoOrigin? = null

internal fun Context.openPhoto(
    data: PhotoViewData,
    coordinates: LayoutCoordinates?,
    painter: Painter?,
    scale: ContentScale,
) {
    val intent = Intent(this, PhotoViewActivity::class.java)
        .putExtra(PhotoViewActivity.EXTRA_PHOTO_VIEW_DATA, data)
    (findActivity() as? MainActivityV2)?.preservePhotoInsets()
    val bounds = coordinates?.takeIf { it.isAttached }?.boundsInWindow()
    if (bounds == null || bounds.isEmpty || painter == null || !painter.intrinsicSize.isValidPhotoSize()) {
        startActivity(intent)
        return
    }
    val origin = PhotoOrigin(
        bounds = Rect(coordinates.positionInWindow(), coordinates.size.toSize()),
        visibleBounds = bounds,
        scale = scale,
        painter = WeakReference(painter),
        windowSize = coordinates.findRootCoordinates().size.toSize(),
    )
    lastOrigin = origin
    intent.putExtra(ORIGIN, origin.token)
    startActivity(intent, ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle())
}

private fun Size.isValidPhotoSize() = this != Size.Unspecified && width > 0 && height > 0

// Scale in the full image slot, then clip separately for partially scrolled thumbnails.
internal fun Rect.photoBounds(image: Size, scale: ContentScale): Rect {
    val factor = scale.computeScaleFactor(image, size)
    val width = image.width * factor.scaleX
    val height = image.height * factor.scaleY
    return Rect(
        center.x - width / 2, center.y - height / 2,
        center.x + width / 2, center.y + height / 2,
    )
}

@Composable
internal fun PhotoViewActivity.PhotoTransition(
    loaded: Boolean,
    content: @Composable (PhotoOrigin?, () -> Unit, (Boolean) -> Unit) -> Unit,
) {
    val origin = remember { lastOrigin?.takeIf { it.token == intent.getStringExtra(ORIGIN) } }
    val progress = remember { Animatable(if (origin == null) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    var originalPage by remember { mutableStateOf(true) }
    val close = { closing = true }
    BackHandler(onBack = close)
    LaunchedEffect(closing) {
        if (origin != null) progress.animateTo(if (closing) 0f else 1f, tween(260))
        if (closing) {
            finish()
            @Suppress("DEPRECATION")
            if (origin != null) overridePendingTransition(0, 0)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val t = progress.value
            drawRect(Color.Black, alpha = t)
            if (origin == null || !originalPage || size != origin.windowSize || (loaded && t == 1f)) return@Canvas
            val painter = origin.painter.get() ?: return@Canvas
            val image = painter.intrinsicSize
            if (!image.isValidPhotoSize()) return@Canvas
            val window = Rect(0f, 0f, size.width, size.height)
            val frame = lerp(origin.visibleBounds, window, t)
            val drawn = lerp(
                origin.bounds.photoBounds(image, origin.scale),
                window.photoBounds(image, ContentScale.Fit),
                t,
            )
            clipRect(frame.left, frame.top, frame.right, frame.bottom) {
                translate(drawn.left, drawn.top) {
                    with(painter) { draw(drawn.size) }
                }
            }
        }
        Box(Modifier.fillMaxSize().graphicsLayer {
            alpha = if (originalPage && origin?.painter?.get() != null && size == origin.windowSize)
                ((progress.value - 0.7f) / 0.3f).coerceIn(0f, 1f) else progress.value
        }) {
            content(origin, close) { originalPage = it }
        }
    }
}
