package com.huanchengfly.tieba.post.ui.page.main.explore

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.ui.glass.FloatingHeader
import com.huanchengfly.tieba.post.ui.glass.IosSegmentedControl
import com.huanchengfly.tieba.post.ui.glass.IosToastHost
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.LocalProfileToolbarMoving
import com.huanchengfly.tieba.post.ui.glass.ProfileToolbarAvatar
import com.huanchengfly.tieba.post.ui.glass.SharedToolbarButton
import com.huanchengfly.tieba.post.ui.glass.recordBackdropSource
import com.huanchengfly.tieba.post.ui.glass.rememberRecordedBackdrop
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.MyPageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomToastInset
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernPage
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.HotPage
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.PersonalizedPage
import com.huanchengfly.tieba.post.ui.page.settings.IosGlassPageScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalIosFeed
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class Feed(val id: String, val label: Int) {
    Concern("concern", R.string.title_concern),
    Recommended("personalized", R.string.title_personalized),
    Hot("hot", R.string.title_hot),
}

@Composable
fun ExplorePage() {
    val loggedIn = LocalAccount.current != null
    key(loggedIn) {
        val feeds = remember { Feed.entries.filter { loggedIn || it != Feed.Concern } }
        ExplorePager(feeds)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExplorePager(feeds: List<Feed>) {
    val navigator = LocalNavigator.current
    val pager = rememberPagerState(initialPage = feeds.indexOf(Feed.Recommended)) { feeds.size }
    val scope = rememberCoroutineScope()
    val labels = feeds.map { it to stringResource(it.label) }
    fun refresh(feed: Feed) = scope.emitGlobalEvent(GlobalEvent.Refresh(feed.id))
    onGlobalEvent<GlobalEvent.Refresh>(filter = { it.key == "explore" }) {
        refresh(feeds[pager.currentPage])
    }

    var collapse by rememberSaveable { mutableFloatStateOf(0f) }
    // Only the large title scrolls away. Pass any remaining delta to the list or pull-to-refresh.
    val header = remember {
        object : NestedScrollConnection {
            var height = 0
            private fun scroll(delta: Float): Offset {
                if (height == 0) return Offset.Zero
                val previous = collapse
                collapse = (previous - delta / height).coerceIn(0f, 1f)
                return Offset(0f, (previous - collapse) * height)
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource) =
                scroll(available.y.coerceAtMost(0f))

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) =
                scroll(available.y.coerceAtLeast(0f))
        }
    }

    IosGlassPageScaffold(Modifier.fillMaxSize()) { background, snackbar ->
        val title = stringResource(R.string.title_explore)
        val source = rememberRecordedBackdrop()
        val density = LocalDensity.current
        var inset by remember { mutableStateOf(0.dp) }
        Box(Modifier.fillMaxSize().recordBackdropSource(source).background(background)) {
            CompositionLocalProvider(LocalFloatingHeaderInset provides inset, LocalIosFeed provides true, LocalFeedHeader provides header) {
                LazyLoadHorizontalPager(
                    state = pager,
                    key = { feeds[it].id },
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Top,
                ) {
                    when (feeds[it]) {
                        Feed.Concern -> ConcernPage()
                        Feed.Recommended -> PersonalizedPage()
                        Feed.Hot -> HotPage()
                    }
                }
            }
        }
        FloatingHeader(
            source, background,
            modifier = Modifier.onSizeChanged { inset = with(density) { it.height.toDp() } },
            progress = { collapse },
        ) {
            Box(Modifier.fillMaxWidth().statusBarsPadding()) {
                Column(Modifier.fillMaxWidth().padding(top = 7.dp)) {
                    Text(
                        text = title,
                        style = IosTypography.largeTitle,
                        color = LocalGlassColors.current.content,
                        modifier = Modifier.fillMaxWidth().clipToBounds()
                            .layout { measurable, constraints ->
                                val child = measurable.measure(constraints)
                                header.height = child.height
                                val hidden = (child.height * collapse).roundToInt()
                                layout(child.width, child.height - hidden) {
                                    child.placeRelativeWithLayer(0, -hidden) { alpha = 1f - collapse }
                                }
                            }
                            .padding(start = 18.dp, top = 57.dp, bottom = 12.dp),
                    )
                    IosSegmentedControl(
                        items = labels,
                        selected = feeds[pager.currentPage],
                        onSelected = { feed ->
                            if (feeds[pager.currentPage] == feed) refresh(feed)
                            else scope.launch { pager.animateScrollToPage(feeds.indexOf(feed)) }
                        },
                        allowReselect = true,
                        height = 36.dp,
                        // As the title disappears, fit the segments beside the shared profile button.
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                            .layout { measurable, constraints ->
                                val inset = (64.dp.toPx() * (collapse * 2f).coerceAtMost(1f)).roundToInt()
                                val width = (constraints.maxWidth - inset).coerceAtLeast(0)
                                val child = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                                layout(constraints.maxWidth, child.height) { child.placeRelative(0, 0) }
                            },
                    )
                }
                if (!LocalProfileToolbarMoving.current) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 16.dp)) {
                        val label = stringResource(R.string.title_user)
                        SharedToolbarButton("profile", label, onClick = { navigator.navigate(MyPageDestination) }) {
                            ProfileToolbarAvatar(label)
                        }
                    }
                }
            }
        }
        IosToastHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter),
            bottomInset = LocalMainBottomToastInset.current,
        )
    }
}
