package com.huanchengfly.tieba.post.ui.glass

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MyPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.kyant.shapes.Capsule

internal val LocalProfileToolbarMoving = compositionLocalOf { false }

@Composable
internal fun ProfileToolbarAvatar(label: String?) {
    val portrait = LocalAccount.current?.portrait
    if (portrait.isNullOrBlank()) {
        SfIcon("person.crop.circle.fill", label, size = 23.dp, tint = LocalGlassColors.current.content)
    } else {
        Avatar(data = StringUtil.getAvatarUrl(portrait), size = 32.dp, contentDescription = label)
    }
}

private fun isProfilePair(from: String?, to: String?) =
    (from == MainPageDestination.route && to == MyPageDestination.route) ||
        (from == MyPageDestination.route && to == MainPageDestination.route)

// Only the toolbar is shared. The two destinations keep their normal navigation animations.
@Composable
internal fun ProfileToolbarTransition(route: String?, content: @Composable () -> Unit) {
    val transition = updateTransition(route, label = "ProfileToolbar")
    val progress by transition.animateFloat(
        transitionSpec = {
            // Glasmio HeaderSprings.geometry: 416 ms, bounce 0.25.
            if (isProfilePair(initialState, targetState)) {
                spring(dampingRatio = 0.75f, stiffness = 228.125f)
            } else snap()
        },
        label = "ProfileActions",
    ) { if (it == MyPageDestination.route) 1f else 0f }
    val moving = isProfilePair(transition.currentState, transition.targetState)
    val backdrop = rememberRecordedBackdrop()
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalProfileToolbarMoving provides moving) {
            Box(if (moving) Modifier.fillMaxSize().recordBackdropSource(backdrop) else Modifier.fillMaxSize()) {
                content()
            }
        }
        if (moving) {
            val colors = defaultGlassColors(ExtendedTheme.colors.isNightMode, MaterialTheme.colors.secondary)
            CompositionLocalProvider(
                LocalGlassBackdrop provides backdrop,
                LocalGlassColors provides colors,
                LocalGlassContentColor provides colors.content,
                LocalGlassSurfaceStyle provides GlassSurfaceStyle.Navigation,
            ) {
                MioGlassHost { ProfileActions(progress.coerceIn(0f, 1f)) }
            }
        }
    }
}

private fun Modifier.memberVisibility(fraction: Float) = graphicsLayer {
    alpha = fraction
    scaleX = 0.2f + 0.8f * fraction
    scaleY = scaleX
}

@Composable
private fun ProfileActions(progress: Float) {
    val home = 1f - progress
    val single = LocalContext.current.appPreferences.listSingle
    val extraWidth = 52.dp * home
    Box(Modifier.fillMaxWidth().statusBarsPadding().height(54.dp).padding(horizontal = 16.dp)) {
        GlassSurface(
            modifier = Modifier.align(Alignment.CenterStart).size(44.dp).memberVisibility(progress),
            shape = Capsule(),
        ) {
            SfIcon(SfSymbol.ChevronBack, null, mirrored = true)
        }
        GlassSurface(
            modifier = Modifier.align(Alignment.CenterEnd).offset(x = -52.dp - extraWidth)
                .size(44.dp).memberVisibility(home),
            shape = Capsule(),
        ) {
            SfIcon("checkmark.circle", null, size = 21.dp)
        }
        GlassSurface(
            modifier = Modifier.align(Alignment.CenterEnd).size(44.dp + extraWidth, 44.dp),
            shape = Capsule(),
        ) {
            Box(Modifier.align(Alignment.CenterStart).size(44.dp).memberVisibility(home), Alignment.Center) {
                SfIcon(if (single) "circle.grid.2x2.fill" else "rectangle.grid.1x2", null, size = 20.dp)
            }
            Box(Modifier.align(Alignment.CenterEnd).size(44.dp), Alignment.Center) {
                Box(Modifier.memberVisibility(home)) { ProfileToolbarAvatar(null) }
                SfIcon("arrow.clockwise", null, Modifier.memberVisibility(progress))
            }
        }
    }
}
