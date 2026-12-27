package com.huanchengfly.tieba.post.ui.glass

import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalDockTransition = staticCompositionLocalOf<SharedTransitionScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun DockTransitionHost(content: @Composable () -> Unit) {
    SharedTransitionLayout {
        val searchButton = remember { SearchButtonBounds() }
        CompositionLocalProvider(
            LocalDockTransition provides this,
            LocalSearchButtonBounds provides searchButton,
        ) {
            Box {
                content()
                SearchReturnLayer(searchButton)
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.sharedDock(visibility: AnimatedVisibilityScope): Modifier {
    val scope = LocalDockTransition.current ?: return this
    return with(scope) {
        this@sharedDock.sharedBounds(
            sharedContentState = rememberSharedContentState("main-thread-dock"),
            animatedVisibilityScope = visibility,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(260)),
            boundsTransform = { _, _ -> tween(360) },
        )
    }
}
