package com.huanchengfly.tieba.post.ui.page.main.explore

import androidx.compose.foundation.layout.PaddingValues
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.ui.glass.GlassButton
import com.huanchengfly.tieba.post.ui.glass.GlassSurface
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.glass.supportsGlasmio
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.states.ThreeDotsLoading
import com.kyant.shapes.Capsule
import io.github.neoruaa.glasmio.scaffold.GlasmioProgressIndicator
import io.github.neoruaa.glasmio.scaffold.GlasmioPullToRefreshBox

internal val LocalFeedHeader = staticCompositionLocalOf<NestedScrollConnection?> { null }

@OptIn(ExperimentalMaterialApi::class)
@Composable
internal fun FeedRefreshBox(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    // Expand the title on unconsumed downward scroll before the refresh control sees it.
    val header = LocalFeedHeader.current
    val listModifier = if (header != null) Modifier.fillMaxSize().nestedScroll(header) else Modifier.fillMaxSize()
    if (supportsGlasmio) {
        GlasmioPullToRefreshBox(
            isRefreshing = refreshing,
            indicatorPadding = PaddingValues(top = LocalFloatingHeaderInset.current),
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(listModifier, content = content)
        }
    } else {
        val state = rememberPullRefreshState(refreshing, onRefresh)
        Box(Modifier.fillMaxSize().pullRefresh(state)) {
            Box(listModifier, content = content)
            PullRefreshLogoIndicator(
                refreshing = refreshing,
                state = state,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = LocalFloatingHeaderInset.current),
                backgroundColor = LocalGlassColors.current.elevatedBackground,
                contentColor = LocalGlassColors.current.content,
            )
        }
    }
}

@Composable
internal fun FeedSpinner(size: Dp = 36.dp) {
    val tint = LocalGlassColors.current.secondaryContent
    if (supportsGlasmio) GlasmioProgressIndicator(color = tint, size = size)
    else ThreeDotsLoading(color = tint, dotSize = size / 4)
}

@Composable
internal fun FeedLoadMore(loading: Boolean, end: Boolean, willLoad: Boolean) {
    GlassSurface(shape = Capsule()) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (loading) FeedSpinner(18.dp)
            val label = when {
                loading -> R.string.text_loading
                end -> R.string.no_more
                willLoad -> R.string.release_to_load
                else -> R.string.pull_to_load
            }
            Text(stringResource(label), style = IosTypography.subheadline, color = LocalGlassColors.current.content)
        }
    }
}

@Composable
internal fun FeedEmpty(error: Throwable? = null, onRetry: () -> Unit) {
    val colors = LocalGlassColors.current
    Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SfIcon("bubble.left.and.bubble.right", null, size = 40.dp, tint = colors.tertiaryContent)
        Text(
            error?.getErrorMessage() ?: stringResource(R.string.tip_empty),
            style = IosTypography.body,
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
        )
        GlassButton(onClick = onRetry) {
            Text(stringResource(if (error == null) R.string.btn_refresh else R.string.button_retry))
        }
    }
}
