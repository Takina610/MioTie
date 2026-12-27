package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Text
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.glass.IosGroupedList
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.EmoticonText
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun NotificationsListPage(
    type: NotificationsType,
    lazyListState: LazyListState,
    viewModel: NotificationsListViewModel = when (type) {
        NotificationsType.ReplyMe -> pageViewModel<NotificationsListUiIntent, ReplyMeListViewModel>()
        NotificationsType.AtMe -> pageViewModel<NotificationsListUiIntent, AtMeListViewModel>()
    },
    filters: @Composable () -> Unit,
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(NotificationsListUiIntent.Refresh)
        viewModel.initialized = true
    }
    val colors = LocalGlassColors.current
    val navigator = LocalNavigator.current
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::hasMore,
        initial = true
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::data,
        initial = persistentListOf()
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::currentPage,
        initial = 1
    )
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = { viewModel.send(NotificationsListUiIntent.Refresh) }
    )
    Box(
        modifier = Modifier.pullRefresh(pullRefreshState)
    ) {
        LoadMoreLayout(
            isLoading = isLoadingMore,
            onLoadMore = { viewModel.send(NotificationsListUiIntent.LoadMore(currentPage + 1)) },
            loadEnd = !hasMore,
            lazyListState = lazyListState,
            // 真悬浮底栏胶囊浮于内容之上,加载提示胶囊需停在呼吸位上(经典贴底模式为 0)
            indicatorBottomInset = LocalMainBottomInsets.current,
        ) {
            MyLazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = LocalFloatingHeaderInset.current + 6.dp,
                    bottom = 12.dp + LocalMainBottomInsets.current
                ),
                state = lazyListState,
            ) {
                item(key = "notification-filters") { filters() }
                items(
                    items = data,
                    key = { "${it.info.postId}_${it.info.replyer?.id}_${it.info.time}" },
                ) { (info, blocked) ->
                    BlockableContent(
                        blocked = blocked,
                        blockedTip = {
                            IosGroupedList(Modifier.padding(vertical = 5.dp)) {
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    BlockTip { Text(stringResource(R.string.tip_blocked_message)) }
                                }
                            }
                        },
                    ) {
                        fun openMessage(fromQuote: Boolean) {
                            val threadId = info.threadId?.toLongOrNull() ?: return
                            val postId = info.postId?.toLongOrNull() ?: return
                            if (info.isFloor == "1") {
                                // Only the quote link targets quotePid. Resolve the parent from the reply otherwise.
                                navigator.navigate(
                                    SubPostsPageDestination(
                                        threadId = threadId,
                                        postId = if (fromQuote) info.quotePid?.toLongOrNull() ?: 0L else 0L,
                                        subPostId = postId,
                                        loadFromSubPost = true,
                                    )
                                )
                            } else {
                                navigator.navigate(ThreadPageDestination(threadId = threadId, postId = postId))
                            }
                        }
                        IosGroupedList(Modifier.padding(vertical = 5.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .debounceClickable(onClick = { openMessage(fromQuote = false) })
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (info.replyer != null) {
                                    UserHeader(
                                        avatar = {
                                            Avatar(
                                                data = StringUtil.getAvatarUrl(info.replyer.portrait),
                                                size = Sizes.Small,
                                                contentDescription = null
                                            )
                                        },
                                        name = {
                                            Text(
                                                text = info.replyer.nameShow ?: info.replyer.name.orEmpty(),
                                                style = IosTypography.headline,
                                                color = colors.content,
                                            )
                                        },
                                        onClick = {
                                            navigator.navigate(UserProfilePageDestination(info.replyer.id!!.toLong()))
                                        },
                                        desc = {
                                            Text(
                                                text = DateTimeUtils.getRelativeTimeString(
                                                    LocalContext.current,
                                                    info.time!!
                                                ),
                                                style = IosTypography.caption,
                                                color = colors.secondaryContent,
                                            )
                                        },
                                    ) {}
                                }
                                EmoticonText(
                                    text = info.content.orEmpty(),
                                    color = colors.content,
                                    fontSize = IosTypography.body.fontSize,
                                )
                                val quoteText = if (type == NotificationsType.ReplyMe) {
                                    if ("1" == info.isFloor) {
                                        info.quoteContent
                                    } else {
                                        stringResource(
                                            id = R.string.text_message_list_item_reply_my_thread,
                                            info.title ?: ""
                                        )
                                    }
                                } else {
                                    info.title
                                }
                                if (!quoteText.isNullOrBlank()) {
                                    EmoticonText(
                                        text = quoteText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .debounceClickable(onClick = { openMessage(fromQuote = true) })
                                            .background(
                                                colors.groupedBackground,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        color = colors.secondaryContent,
                                        fontSize = IosTypography.subheadline.fontSize,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        PullRefreshLogoIndicator(
            refreshing = isRefreshing,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = LocalFloatingHeaderInset.current),
            backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
            contentColor = ExtendedTheme.colors.onPrimary,
        )
    }
}