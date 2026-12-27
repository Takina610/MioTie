package com.huanchengfly.tieba.post.ui.page.main.notifications

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.platform.LocalDensity
import com.huanchengfly.tieba.post.ui.glass.IosScrollingTitle
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.glass.FloatingHeaderLayout
import com.huanchengfly.tieba.post.ui.glass.IosSegmentedControl
import com.huanchengfly.tieba.post.ui.glass.IosTopBarStyle
import com.huanchengfly.tieba.post.ui.glass.IosTopToolbar
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsListPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsType
import com.huanchengfly.tieba.post.ui.page.settings.IosGlassPageScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MainProfileButton
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TopAppBarContainer
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://notifications/{initialTab}")
    ]
)
@Composable
fun NotificationsPage(
    navigator: DestinationsNavigator,
    initialTab: Int = 0,
) {
    ProvideNavigator(navigator = navigator) {
        NotificationsContent(initialTab, onBack = { navigator.navigateUp() })
    }
}

@Composable
fun NotificationsPage(initialTab: Int = 0) {
    NotificationsContent(initialTab)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationsContent(initialTab: Int, onBack: (() -> Unit)? = null) {
    val tabs = listOf(
        NotificationsType.ReplyMe to stringResource(R.string.title_reply_me),
        NotificationsType.AtMe to stringResource(R.string.title_at_me),
    )
    val pager = rememberPagerState(initialPage = initialTab.coerceIn(tabs.indices)) { tabs.size }
    val lists = List(tabs.size) { rememberLazyListState() }
    val scope = rememberCoroutineScope()
    val title = stringResource(R.string.title_notifications)
    val collapseDistance = with(LocalDensity.current) { 56.dp.toPx() }
    fun collapse(index: Int): Float {
        val state = lists[index]
        return if (state.firstVisibleItemIndex > 0) 1f
        else (state.firstVisibleItemScrollOffset / collapseDistance).coerceIn(0f, 1f)
    }
    IosGlassPageScaffold(Modifier.fillMaxSize()) { background, _ ->
        MyScaffold(backgroundColor = background) {
            FloatingHeaderLayout(background, lists[pager.currentPage], toolbar = {
                TopAppBarContainer(
                    topBar = {
                        if (onBack == null) {
                            IosTopToolbar(
                                title = title,
                                style = IosTopBarStyle.TwoLineLeading,
                                collapseProgress = { collapse(pager.currentPage) },
                                actions = { MainProfileButton() },
                            )
                        } else {
                            IosTopToolbar(
                                title = title,
                                navigation = { BackNavigationIcon(onBack) },
                            )
                        }
                    },
                )
            }) {
                LazyLoadHorizontalPager(
                    state = pager,
                    key = { tabs[it].first.name },
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Top,
                ) { index ->
                    NotificationsListPage(type = tabs[index].first, lazyListState = lists[index]) {
                        Column {
                            if (onBack == null) {
                                IosScrollingTitle(title, { collapse(index) }, largeTitleHorizontalPadding = 2.dp)
                            }
                            IosSegmentedControl(
                                items = tabs,
                                selected = tabs[pager.currentPage].first,
                                onSelected = { type ->
                                    scope.launch { pager.animateScrollToPage(tabs.indexOfFirst { it.first == type }) }
                                },
                                height = 36.dp,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
