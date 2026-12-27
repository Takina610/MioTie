package com.huanchengfly.tieba.post.ui.page.main.notifications

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.glass.IosSegmentedControl
import com.huanchengfly.tieba.post.ui.glass.IosTopBarStyle
import com.huanchengfly.tieba.post.ui.glass.IosTopToolbar
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsListPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsType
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
    val scope = rememberCoroutineScope()
    MyScaffold(
        modifier = Modifier.fillMaxSize(),
        backgroundColor = Color.Transparent,
        topBar = {
            TopAppBarContainer(
                topBar = {
                    val title = stringResource(R.string.title_notifications)
                    if (onBack == null) {
                        IosTopToolbar(
                            title = title,
                            style = IosTopBarStyle.CompactLargeTitle,
                            actions = { MainProfileButton() },
                        )
                    } else {
                        IosTopToolbar(
                            title = title,
                            navigation = { BackNavigationIcon(onBack) },
                        )
                    }
                },
            ) {
                IosSegmentedControl(
                    items = tabs,
                    selected = tabs[pager.currentPage].first,
                    onSelected = { type ->
                        scope.launch { pager.animateScrollToPage(tabs.indexOfFirst { it.first == type }) }
                    },
                    height = 36.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        },
    ) { padding ->
        CompositionLocalProvider(LocalFloatingHeaderInset provides padding.calculateTopPadding()) {
            LazyLoadHorizontalPager(
                state = pager,
                key = { tabs[it].first.name },
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.Top,
            ) { index ->
                NotificationsListPage(type = tabs[index].first)
            }
        }
    }
}
