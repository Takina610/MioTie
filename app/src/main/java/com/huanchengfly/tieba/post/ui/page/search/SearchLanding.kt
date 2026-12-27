package com.huanchengfly.tieba.post.ui.page.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.RecommendTopicList
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.models.database.SearchHistory
import com.huanchengfly.tieba.post.ui.glass.*
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.TopicRank
import com.huanchengfly.tieba.post.ui.page.main.home.HistoryForumSection
import com.huanchengfly.tieba.post.utils.FollowedForumsCache
import com.kyant.capsule.ContinuousRoundedRectangle

@Composable
internal fun SearchLanding(
    background: Color,
    state: LazyListState,
    history: List<SearchHistory>,
    forums: List<History>,
    topics: List<RecommendTopicList>?,
    onSearch: (String) -> Unit,
    onDelete: (SearchHistory) -> Unit,
    onClear: () -> Unit,
) {
    val navigator = LocalNavigator.current
    val colors = LocalGlassColors.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val recent = remember(forums) { forums.filter { it.data.isNotBlank() }.distinctBy { it.data } }
    val avatars = remember(recent) { FollowedForumsCache.getAllFollowedForums().associate { it.forumName to it.avatar } }
    var forumsExpanded by rememberSaveable { mutableStateOf(true) }
    val ranking = remember(topics) { topics.orEmpty().wrapImmutable() }
    IosPinnedListPage(
        title = stringResource(R.string.title_search),
        bottomPadding = IosSearchContentBottomPadding,
        backgroundColor = background,
        listState = state,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (history.isNotEmpty()) {
            item("history") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.title_search_history), Modifier.weight(1f).padding(start = 4.dp),
                        style = IosTypography.headline, color = colors.content)
                    GlassButton(onClick = onClear, height = 32.dp) {
                        Text(stringResource(R.string.button_clear_all), style = IosTypography.caption, color = colors.content)
                    }
                }
                IosGroupedList(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    val shown = if (expanded) history else history.take(5)
                    shown.forEachIndexed { index, record ->
                        IosListRow(
                            title = record.content,
                            systemName = "clock",
                            showTopSeparator = index > 0,
                            onClick = { onSearch(record.content) },
                            trailing = {
                                Box(Modifier.size(40.dp).clickable { onDelete(record) }, contentAlignment = Alignment.Center) {
                                    SfIcon("xmark", stringResource(R.string.title_delete), size = 14.dp, tint = colors.secondaryContent)
                                }
                            },
                        )
                    }
                    if (history.size > 5) {
                        IosListRow(
                            stringResource(if (expanded) R.string.button_expand_less_history else R.string.button_expand_more_history),
                            systemName = if (expanded) "chevron.up" else "chevron.down",
                            showDisclosure = false, onClick = { expanded = !expanded },
                        )
                    }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item("forums") {
                HistoryForumSection(
                    forums = recent,
                    avatars = avatars,
                    expanded = forumsExpanded,
                    onToggle = { forumsExpanded = !forumsExpanded },
                    onForumClick = { navigator.navigate(ForumPageDestination(it.data)) },
                )
            }
        }
        item("rank") {
            if (topics == null) {
                Box(Modifier.fillMaxWidth().height(96.dp).clip(ContinuousRoundedRectangle(18.dp))
                    .background(colors.elevatedBackground))
            } else {
                TopicRank(ranking)
            }
        }
    }
}
