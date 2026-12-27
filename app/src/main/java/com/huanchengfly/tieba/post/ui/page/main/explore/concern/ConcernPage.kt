package com.huanchengfly.tieba.post.ui.page.main.explore.concern

import com.huanchengfly.tieba.post.ui.widgets.compose.states.FeedSkeleton
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.api.models.protos.hasAgree
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedEmpty
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedLoadMore
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedRefreshBox
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedSpinner
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ConcernPage(
    viewModel: ConcernViewModel = pageViewModel()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ConcernUiIntent.Refresh)
        viewModel.initialized = true
    }
    val navigator = LocalNavigator.current
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::isLoadingMore,
        initial = false
    )
    val nextPageTag by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::nextPageTag,
        initial = ""
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::data,
        initial = persistentListOf()
    )

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "concern" }
    ) {
        viewModel.send(ConcernUiIntent.Refresh)
    }

    val lazyListState = rememberLazyListState()
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState)

    FeedRefreshBox(isRefreshing && data.isNotEmpty(), onRefresh = { viewModel.send(ConcernUiIntent.Refresh) }) {
        if (data.isEmpty()) {
            Box(Modifier.align(Alignment.Center)) {
                if (isRefreshing) FeedSkeleton() else FeedEmpty { viewModel.send(ConcernUiIntent.Refresh) }
            }
            return@FeedRefreshBox
        }
        LoadMoreLayout(
            indicator = { loading, end, ready -> FeedLoadMore(loading, end, ready) },
            isLoading = isLoadingMore,
            onLoadMore = { viewModel.send(ConcernUiIntent.LoadMore(nextPageTag)) },
            lazyListState = lazyListState,
            // 真悬浮底栏胶囊浮于内容之上,加载提示胶囊需停在呼吸位上(经典贴底模式为 0)
            indicatorBottomInset = LocalMainBottomInsets.current,
        ) {
            MyLazyColumn(
                state = lazyListState,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = LocalFloatingHeaderInset.current + 10.dp, bottom = LocalMainBottomInsets.current + 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(
                    items = data,
                    key = { _, item -> "${item.recommendType}_${item.threadList?.id}" },
                    contentType = { _, item -> item.recommendType }
                ) { index, item ->
                    Container {
                        if (item.recommendType == 1) {
                            Column {
                                FeedCard(
                                    item = wrapImmutable(item.threadList!!),
                                    onClick = {
                                        navigator.navigate(
                                            ThreadPageDestination(
                                                it.threadId,
                                                it.forumId,
                                                threadInfo = it
                                            )
                                        )
                                    },
                                    onClickReply = {
                                        navigator.navigate(
                                            ThreadPageDestination(
                                                it.threadId,
                                                it.forumId,
                                                threadInfo = it,
                                                scrollToReply = true
                                            )
                                        )
                                    },
                                    onAgree = {
                                        viewModel.send(
                                            ConcernUiIntent.Agree(
                                                it.threadId,
                                                it.firstPostId,
                                                it.hasAgree
                                            )
                                        )
                                    },
                                    onClickForum = { navigator.navigate(ForumPageDestination(it.name)) },
                                    onClickUser = { navigator.navigate(UserProfilePageDestination(it.id)) },
                                )
                            }
                        } else {
                            Box {}
                        }
                    }
                }
            }
        }

    }
}
