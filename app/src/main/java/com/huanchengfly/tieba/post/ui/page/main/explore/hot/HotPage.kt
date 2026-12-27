package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import com.huanchengfly.tieba.post.ui.widgets.compose.states.FeedSkeleton
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.RecommendTopicList
import com.huanchengfly.tieba.post.api.models.protos.hasAgree
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.glass.IosSegmentedControl
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HotTopicListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedEmpty
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedRefreshBox
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedSpinner
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import com.ramcosta.composedestinations.annotation.Destination

@Destination
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun HotPage(
    viewModel: HotViewModel = pageViewModel()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(HotUiIntent.Load)
        viewModel.initialized = true
    }
    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "hot" }
    ) {
        viewModel.send(HotUiIntent.Load)
    }
    val navigator = LocalNavigator.current
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::isRefreshing,
        initial = true
    )
    val topicList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::topicList,
        initial = emptyList()
    )
    val threadList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::threadList,
        initial = emptyList()
    )
    val tabList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::tabList,
        initial = emptyList()
    )
    val currentTabCode by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::currentTabCode,
        initial = "all"
    )
    val isLoadingThreadList by viewModel.uiState.collectPartialAsState(
        prop1 = HotUiState::isLoadingThreadList,
        initial = false
    )
    val colors = LocalGlassColors.current
    FeedRefreshBox(isLoading && (threadList.isNotEmpty() || topicList.isNotEmpty()), onRefresh = { viewModel.send(HotUiIntent.Load) }) {
        if (topicList.isEmpty() && threadList.isEmpty() && tabList.isEmpty()) {
            Box(Modifier.align(Alignment.Center)) {
                if (isLoading) FeedSkeleton() else FeedEmpty { viewModel.send(HotUiIntent.Load) }
            }
            return@FeedRefreshBox
        }
        MyLazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = LocalFloatingHeaderInset.current + 10.dp, bottom = LocalMainBottomInsets.current + 16.dp),
            modifier = Modifier
                .fillMaxWidth(),
        ) {
            if (topicList.isNotEmpty()) {
                item(key = "Topics") {
                    Container(Modifier.padding(horizontal = 16.dp)) {
                        TopicRank(topicList)
                    }
                }
            }
            if (tabList.isNotEmpty()) {
                item(key = "ThreadTabs") {
                    Container(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
                        val categories = listOf("all" to stringResource(R.string.tab_all_hot_thread)) +
                            tabList.map { it.get { tabCode } to it.get { tabName } }
                        IosSegmentedControl(
                            items = categories,
                            selected = currentTabCode,
                            onSelected = { viewModel.send(HotUiIntent.RefreshThreadList(it)) },
                            modifier = Modifier.fillMaxWidth(),
                            height = 34.dp,
                        )
                    }
                }
            }
            if (threadList.isNotEmpty() || isLoadingThreadList || isLoading) {
                item(key = "ThreadListTip") {
                    Container(Modifier.padding(horizontal = 18.dp)) {
                        Text(
                            text = stringResource(R.string.hot_thread_rank_rule),
                            color = colors.secondaryContent,
                            style = IosTypography.caption,
                        )
                    }
                }
                if (isLoadingThreadList || threadList.isEmpty()) {
                    item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { FeedSpinner() } }
                } else {
                    itemsIndexed(
                        items = threadList,
                        key = { _, item -> "Thread_${item.get { threadId }}" }
                    ) { index, item ->
                        Container {
                            FeedCard(
                                item = item,
                                onClick = {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            threadId = it.id,
                                            threadInfo = it
                                        )
                                    )
                                },
                                onClickReply = {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            threadId = it.id,
                                            threadInfo = it,
                                            scrollToReply = true
                                        )
                                    )
                                },
                                onAgree = {
                                    viewModel.send(
                                        HotUiIntent.Agree(
                                            threadId = it.threadId,
                                            postId = it.firstPostId,
                                            hasAgree = it.hasAgree
                                        )
                                    )
                                },
                                onClickForum = { navigator.navigate(ForumPageDestination(it.name)) },
                                onClickUser = { navigator.navigate(UserProfilePageDestination(it.id)) },
                            ) {
                                val color = rankColor(index)
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "#${index + 1}",
                                        color = color,
                                        style = IosTypography.headline,
                                    )
                                    Text(
                                        text = stringResource(R.string.hot_num, item.get { hotNum }.getShortNumString()),
                                        style = IosTypography.caption,
                                        color = colors.secondaryContent,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        FeedEmpty { viewModel.send(HotUiIntent.Load) }
                    }
                }
            }
        }
    }
}

@Composable
private fun rankColor(index: Int): Color = when (index) {
    0 -> Color(0xFFFF453A)
    1 -> Color(0xFFFF9500)
    2 -> if (LocalGlassColors.current.isDark) Color(0xFFFFD60A) else Color(0xFFB87900)
    else -> LocalGlassColors.current.secondaryContent
}

@Composable
internal fun TopicRank(topics: List<ImmutableHolder<RecommendTopicList>>) {
    val navigator = LocalNavigator.current
    val colors = LocalGlassColors.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.hot_topic_rank),
                style = IosTypography.title2,
                color = colors.content,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier.heightIn(min = 44.dp)
                    .debounceClickable(onClick = { navigator.navigate(HotTopicListPageDestination) }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.tip_more_topic), style = IosTypography.subheadline, color = colors.accent)
                SfIcon("chevron.forward", null, size = 13.dp, tint = colors.accent)
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(ContinuousRoundedRectangle(22.dp))
                .background(colors.elevatedBackground)
        ) {
            topics.forEachIndexed { index, topic ->
                if (index != 0) HorizontalDivider(Modifier.padding(start = 46.dp), Dp.Hairline, colors.separator)
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .debounceClickable(onClick = {
                            navigator.navigate(
                                TopicDetailPageDestination(topic.get { topicId }, topic.get { topicName })
                            )
                        })
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = (index + 1).toString(),
                        style = IosTypography.headline,
                        color = rankColor(index),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(24.dp),
                    )
                    Text(
                        text = topic.get { topicName },
                        style = IosTypography.body,
                        color = colors.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val tag = topic.get { tag }
                    if (tag == 1 || tag == 2) {
                        val tint = if (tag == 2) colors.destructive else colors.accent
                        Text(
                            text = stringResource(if (tag == 2) R.string.topic_tag_hot else R.string.topic_tag_new),
                            color = tint,
                            style = IosTypography.caption,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(Capsule()).background(tint.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
