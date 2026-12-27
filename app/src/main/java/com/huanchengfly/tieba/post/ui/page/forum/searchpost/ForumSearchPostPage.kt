package com.huanchengfly.tieba.post.ui.page.forum.searchpost

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.glass.*
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.search.SearchCapsule
import com.huanchengfly.tieba.post.ui.page.search.SearchHistoryGroup
import com.huanchengfly.tieba.post.ui.page.search.searchBottomFade
import com.huanchengfly.tieba.post.ui.page.settings.IosGlassPageScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalIosFeed
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.SearchThreadList
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class, ExperimentalFoundationApi::class)
@Destination
@Composable
fun ForumSearchPostPage(
    forumName: String,
    forumId: Long,
    navigator: DestinationsNavigator,
    viewModel: ForumSearchPostViewModel = pageViewModel<ForumSearchPostUiIntent, ForumSearchPostViewModel>(
        listOf(ForumSearchPostUiIntent.Init)
    ),
) {
    val context = LocalContext.current
    val currentKeyword by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::keyword,
        initial = ""
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::error,
        initial = null
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::data,
        initial = persistentListOf()
    )
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::isLoadingMore,
        initial = false
    )
    val currentSortType by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::sortType,
        initial = ForumSearchPostSortType.NEWEST
    )
    val currentFilterType by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::filterType,
        initial = ForumSearchPostFilterType.ALL
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::hasMore,
        initial = true
    )
    val searchHistories by viewModel.uiState.collectPartialAsState(
        prop1 = ForumSearchPostUiState::searchHistories,
        initial = persistentListOf()
    )

    val isEmpty by remember {
        derivedStateOf { data.isEmpty() }
    }
    val isError by remember {
        derivedStateOf { error != null }
    }
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    var showResults by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val lazyListState = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    val searchBackdrop = rememberRecordedBackdrop()
    val bottomInsets = searchBottomInsets()

    fun search(keyword: String, sort: Int = currentSortType, filter: Int = currentFilterType) {
        val term = keyword.trim()
        if (term.isBlank()) return
        query = TextFieldValue(term, TextRange(term.length))
        showResults = true
        focusManager.clearFocus()
        keyboard?.hide()
        viewModel.send(ForumSearchPostUiIntent.Refresh(term, forumName, forumId, sort, filter))
    }

    fun refresh() = search(currentKeyword)
    val pullRefreshState = rememberPullRefreshState(refreshing = isRefreshing, onRefresh = ::refresh)
    LaunchedEffect(currentKeyword, currentFilterType, currentSortType) {
        lazyListState.scrollToItem(0)
    }
    val sortTypeMapping = remember {
        mapOf(
            ForumSearchPostSortType.NEWEST to context.getString(R.string.title_search_post_sort_by_time),
            ForumSearchPostSortType.RELATIVE to context.getString(R.string.title_search_post_sort_by_relevant),
        )
    }
    val filterTypeMapping = remember {
        mapOf(
            ForumSearchPostFilterType.ALL to context.getString(R.string.title_search_filter_all),
            ForumSearchPostFilterType.ONLY_THREAD to context.getString(R.string.title_search_filter_only_thread),
        )
    }

    val hint = stringResource(R.string.hint_search_in_ba, forumName)
    IosGlassPageScaffold(Modifier.fillMaxSize()) { background, snackbar ->
        ProvideNavigator(navigator) {
            CompositionLocalProvider(LocalIosFeed provides true) {
                Box(Modifier.fillMaxSize().recordBackdropSource(searchBackdrop)
                    .background(background).windowInsetsPadding(bottomInsets).searchBottomFade(background)) {
                    if (showResults) {
                        Column(Modifier.fillMaxSize().statusBarsPadding()) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                IosSegmentedControl(
                                    items = filterTypeMapping.toList(),
                                    selected = currentFilterType,
                                    onSelected = { if (it != currentFilterType) search(currentKeyword, filter = it) },
                                    height = 38.dp, modifier = Modifier.weight(1f)
                                )
                                IosPopMenuButton(itemCount = sortTypeMapping.size,
                                    modifier = Modifier.padding(start = 10.dp), anchor = { open ->
                                        GlassIconButton(onClick = open) {
                                            SfIcon("arrow.up.arrow.down", sortTypeMapping[currentSortType], size = 18.dp)
                                        }
                                    }) { close ->
                                    sortTypeMapping.forEach { (value, label) ->
                                        IosMenuItem(label, systemName = if (value == currentSortType) "checkmark" else null,
                                            onClick = {
                                                close()
                                                if (value != currentSortType) search(currentKeyword, sort = value)
                                            })
                                    }
                                }
                            }
                            StateScreen(
                                modifier = Modifier.fillMaxSize(),
                                isEmpty = isEmpty,
                                isError = isError,
                                isLoading = isRefreshing,
                                onReload = ::refresh,
                                errorScreen = {
                                    error?.item?.let {
                                        ErrorScreen(error = it)
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pullRefresh(pullRefreshState)
                                ) {
                                    LoadMoreLayout(
                                        isLoading = isLoadingMore,
                                        onLoadMore = {
                                            viewModel.send(
                                                ForumSearchPostUiIntent.LoadMore(
                                                    currentKeyword,
                                                    forumName,
                                                    forumId,
                                                    currentPage,
                                                    currentSortType,
                                                    currentFilterType
                                                )
                                            )
                                        },
                                        loadEnd = !hasMore,
                                        lazyListState = lazyListState,
                                    ) {
                                        SearchThreadList(
                                            data = data,
                                            lazyListState = lazyListState,
                                            onItemClick = {
                                                if (it.postInfo != null) {
                                                    navigator.navigate(
                                                        SubPostsPageDestination(
                                                            threadId = it.tid.toLong(),
                                                            subPostId = it.cid.toLong(),
                                                            loadFromSubPost = true
                                                        )
                                                    )
                                                } else if (it.mainPost != null) {
                                                    navigator.navigate(
                                                        ThreadPageDestination(
                                                            threadId = it.tid.toLong(),
                                                            postId = it.pid.toLong(),
                                                            scrollToReply = true,
                                                        )
                                                    )
                                                } else {
                                                    navigator.navigate(
                                                        ThreadPageDestination(
                                                            threadId = it.tid.toLong()
                                                        )
                                                    )
                                                }
                                            },
                                            onItemUserClick = {
                                                if(!it.userId.isNullOrEmpty())navigator.navigate(UserProfilePageDestination(
                                                    it.userId.toLong()
                                                ))
                                            },
                                            onItemForumClick = {
                                                navigator.navigate(
                                                    ForumPageDestination(
                                                        it.forumName
                                                    )
                                                )
                                            },
                                            onQuotePostClick = {
                                                navigator.navigate(
                                                    ThreadPageDestination(
                                                        threadId = it.tid,
                                                        postId = it.pid,
                                                        scrollToReply = true
                                                    )
                                                )
                                            },
                                            onMainPostClick = {
                                                navigator.navigate(
                                                    ThreadPageDestination(
                                                        threadId = it.tid,
                                                        scrollToReply = true
                                                    )
                                                )
                                            },
                                            hideForum = true,
                                            searchKeyword = currentKeyword,
                                        )
                                    }

                                    PullRefreshLogoIndicator(
                                        refreshing = isRefreshing,
                                        state = pullRefreshState,
                                        modifier = Modifier.align(Alignment.TopCenter),
                                        backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
                                        contentColor = ExtendedTheme.colors.onPrimary,
                                    )
                                }
                            }
                        }
                    } else {
                        IosPinnedListPage(
                            title = stringResource(R.string.title_search),
                            subtitle = stringResource(R.string.title_forum, forumName),
                            bottomPadding = IosSearchContentBottomPadding,
                            backgroundColor = background,
                        ) {
                            if (searchHistories.isNotEmpty()) item("history") {
                                SearchHistoryGroup(searchHistories, { it.content }, { search(it) },
                                    onDelete = { viewModel.send(ForumSearchPostUiIntent.DeleteHistory(it.id)) },
                                    onClear = { viewModel.send(ForumSearchPostUiIntent.ClearHistory) })
                            }
                        }
                    }
                }
            }
        }
        SearchCapsule(
            query = query,
            onQueryChange = {
                query = it
                if (it.text.isEmpty()) showResults = false
            },
            submitKeyword = { search(it) },
            cancelSearch = { focusManager.clearFocus(); navigator.navigateUp() },
            focusRequester = focusRequester,
            widthProgress = { 1f },
            source = null,
            searchBackdrop = searchBackdrop,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .windowInsetsPadding(bottomInsets).padding(horizontal = IosSearchHorizontalMargin),
            placeholder = hint,
        )
        IosToastHost(snackbar, Modifier.align(Alignment.BottomCenter), IosSearchContentBottomPadding + IosSearchBottomMargin)
    }
}
