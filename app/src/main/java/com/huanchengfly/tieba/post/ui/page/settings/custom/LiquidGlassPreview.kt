package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.glass.supportsGlasmio
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Apple Park preview photos from MeiloX 2.0.2, app/src/main/res/drawable-nodpi/glass_preview_*.jpg.
private val scenes = listOf(
    R.drawable.glass_preview_apple_park to R.string.glass_preview_title,
    R.drawable.glass_preview_architecture to R.string.glass_preview_architecture,
    R.drawable.glass_preview_pond to R.string.glass_preview_pond,
    R.drawable.glass_preview_rainbow to R.string.glass_preview_rainbow,
)

@Composable
internal fun LiquidGlassPreview() {
    val colors = LocalGlassColors.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val modifier = Modifier.fillMaxWidth().height(360.dp)
        .clip(ContinuousRoundedRectangle(32.dp))
        .background(if (colors.isDark) Color(0xFF211F1C) else Color(0xFFE8E4DE))
    val photos: @Composable () -> Unit = {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            scenes.forEachIndexed { index, (photo, title) ->
                Image(
                    painter = painterResource(photo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterEnd,
                    modifier = Modifier.fillMaxWidth().height(if (index == 0) 316.dp else 228.dp),
                )
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(title), color = colors.content, style = IosTypography.title2)
                    if (index == 0) {
                        Text(
                            stringResource(R.string.glass_preview_location),
                            color = colors.secondaryContent,
                            style = IosTypography.subheadline,
                        )
                    }
                }
            }
            Spacer(Modifier.height(72.dp))
        }
    }
    val overlay: @Composable BoxScope.() -> Unit = {
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PreviewSurface(Modifier.size(44.dp), onClick = {
                scope.launch {
                    val next = if (scroll.canScrollForward) scroll.value + scroll.viewportSize else 0
                    scroll.animateScrollTo(next.coerceAtMost(scroll.maxValue))
                }
            }) {
                SfIcon("line.3.horizontal", stringResource(R.string.glass_preview_next), size = 20.dp)
            }
            PreviewSurface(Modifier.weight(1f).height(44.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SfIcon("magnifyingglass", null, size = 19.dp)
                    Text(stringResource(R.string.title_search), style = IosTypography.body, color = colors.content)
                }
            }
        }
    }
    if (supportsGlasmio) {
        GlasmioBackdropHost(modifier, sampledContent = { photos() }, overlayContent = { overlay() })
    } else {
        Box(modifier) {
            photos()
            overlay()
        }
    }
    LaunchedEffect(scroll) {
        delay(1380)
        if (scroll.value != 0 || scroll.isScrollInProgress) return@LaunchedEffect
        val peek = (scroll.viewportSize * 112 / 360).coerceAtMost(scroll.maxValue)
        scroll.animateScrollTo(peek, tween(720))
        delay(850)
        if (scroll.value == peek && !scroll.isScrollInProgress) scroll.animateScrollTo(0, tween(720))
    }
}

@Composable
private fun PreviewSurface(
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    if (supportsGlasmio) {
        GlassSurface(
            modifier = modifier,
            shape = Capsule(),
            material = NavigationGlassMaterial.RegularMedium,
            onClick = onClick,
            content = content,
        )
    } else {
        com.huanchengfly.tieba.post.ui.glass.GlassSurface(
            modifier = modifier,
            shape = Capsule(),
            onClick = onClick,
            content = content,
        )
    }
}
