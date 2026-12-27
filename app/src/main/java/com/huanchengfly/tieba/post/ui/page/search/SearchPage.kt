package com.huanchengfly.tieba.post.ui.page.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.glass.GlassIconButton
import com.huanchengfly.tieba.post.ui.glass.IosBottomSearchToolbar
import com.huanchengfly.tieba.post.ui.glass.IosGroupedList
import com.huanchengfly.tieba.post.ui.glass.IosListRow
import com.huanchengfly.tieba.post.ui.glass.IosMenuItem
import com.huanchengfly.tieba.post.ui.glass.IosPopMenuButton
import com.huanchengfly.tieba.post.ui.glass.IosSearchBottomMargin
import com.huanchengfly.tieba.post.ui.glass.IosSearchContentBottomPadding
import com.huanchengfly.tieba.post.ui.glass.IosSearchHorizontalMargin
import com.huanchengfly.tieba.post.ui.glass.IosSegmentedControl
import com.huanchengfly.tieba.post.ui.glass.IosToastHost
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.LocalSearchButtonBounds
import com.huanchengfly.tieba.post.ui.glass.SearchOutline
import com.huanchengfly.tieba.post.ui.glass.SearchReturn
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.glass.animateSearchWidth
import com.huanchengfly.tieba.post.ui.glass.recordBackdropSource
import com.huanchengfly.tieba.post.ui.glass.rememberRecordedBackdrop
import com.huanchengfly.tieba.post.ui.glass.searchBottomInsets
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.search.forum.SearchForumPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadPage
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadSortType
import com.huanchengfly.tieba.post.ui.page.search.thread.SearchThreadUiEvent
import com.huanchengfly.tieba.post.ui.page.search.user.SearchUserPage
import com.huanchengfly.tieba.post.ui.page.settings.IosGlassPageScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalIosFeed
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.kyant.backdrop.Backdrop
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, FlowPreview::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://search")
    ]
)
@Composable
fun SearchPage(
    navigator: DestinationsNavigator,
    viewModel: SearchViewModel = pageViewModel<SearchUiIntent, SearchViewModel>(
        listOf(SearchUiIntent.Init)
    ),
    autoFocus: Boolean = false,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val searchHistories by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::searchHistories,
        initial = persistentListOf()
    )
    val keyword by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::keyword,
        initial = ""
    )

    val isKeywordEmpty by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::isKeywordEmpty,
        initial = true
    )
    val suggestions by viewModel.uiState.collectPartialAsState(
        prop1 = SearchUiState::suggestions,
        initial = persistentListOf()
    )

    val showSuggestions by remember {
        derivedStateOf { suggestions.isNotEmpty() }
    }

    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    // 只在从底栏搜索钮进入时聚焦；从首页搜索框/探索/消息等入口进入保持不聚焦（对齐 MeiloX）
    var autoFocusPending by rememberSaveable { mutableStateOf(autoFocus) }
    val capsule = remember { mutableFloatStateOf(if (autoFocusPending) 0f else 1f) }
    var closing by remember { mutableStateOf(false) }
    val origin = LocalSearchButtonBounds.current
    LaunchedEffect(closing) {
        if (autoFocusPending && !closing) {
            capsule.animateSearchWidth(1f, 250)
            autoFocusPending = false
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { query.text }
            .debounce(500)
            .collect {
                viewModel.send(SearchUiIntent.KeywordInputChanged(it))
            }
    }

    val initialSortType = remember { SearchThreadSortType.SORT_TYPE_NEWEST }
    var searchThreadSortType by rememberSaveable { mutableIntStateOf(initialSortType) }
    LaunchedEffect(searchThreadSortType) {
        emitGlobalEvent(SearchThreadUiEvent.SwitchSortType(searchThreadSortType))
    }
    viewModel.onEvent<SearchUiEvent.KeywordChanged> {
        if (query.text != it.keyword) {
            query = TextFieldValue(it.keyword, TextRange(it.keyword.length))
        }
        if (it.keyword.isNotBlank()) emitGlobalEventSuspend(it)
    }

    val submitKeyword: (String) -> Unit = { rawKeyword ->
        val newKeyword = rawKeyword.trim()
        if (newKeyword.isNotEmpty()) {
            query = TextFieldValue(newKeyword, TextRange(newKeyword.length))
            focusManager.clearFocus()
            keyboardController?.hide()
            viewModel.send(SearchUiIntent.SubmitKeyword(newKeyword))
        }
    }
    // 清除按钮只清空输入并回到落地态，不额外抢焦点（对齐 MeiloX 搜索工具栏）
    val onQueryChange: (TextFieldValue) -> Unit = { value ->
        query = value
        if (value.text.isEmpty() && !isKeywordEmpty) {
            viewModel.send(SearchUiIntent.SubmitKeyword(""))
        }
    }
    val pagerState = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val searchBackdrop = rememberRecordedBackdrop()
    val bottomInsets = searchBottomInsets()
    val forums by viewModel.recentForums.collectAsState(initial = emptyList())
    val topics by viewModel.topics.collectAsState()
    val landingState = rememberLazyListState()

    IosGlassPageScaffold(Modifier) { background, snackbar ->
        val colors = LocalGlassColors.current
        val cancelSearch: () -> Unit = {
            if (!closing) {
                focusManager.clearFocus()
                keyboardController?.hide()
                closing = true
                if (autoFocus) origin.returning = SearchReturn(origin.rect, colors, capsule.floatValue)
                if (!navigator.navigateUp()) {
                    origin.returning = null
                    closing = false
                }
            }
        }
        MyBackHandler(enabled = true, currentScreen = SearchPageDestination) {
            if (!isKeywordEmpty) {
                focusManager.clearFocus()
                viewModel.send(SearchUiIntent.SubmitKeyword(""))
            } else {
                cancelSearch()
            }
        }

        ProvideNavigator(navigator) {
            Box(
                Modifier.fillMaxSize().recordBackdropSource(searchBackdrop).background(background)
                    .windowInsetsPadding(bottomInsets)
                    .drawWithCache {
                        val start = (size.height - 92.dp.toPx()).coerceAtLeast(0f)
                        val fade = Brush.verticalGradient(
                            listOf(background.copy(alpha = 0f), background.copy(alpha = 0.82f), background),
                            startY = start, endY = size.height.coerceAtLeast(1f),
                        )
                        onDrawWithContent {
                            drawContent()
                            drawRect(fade)
                        }
                    }
            ) {
                when {
                    !isKeywordEmpty -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        SearchFilters(pagerState.currentPage, searchThreadSortType,
                            onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
                            onSort = { searchThreadSortType = it })
                        CompositionLocalProvider(LocalIosFeed provides true) {
                            LazyLoadHorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) {
                                when (it) {
                                    0 -> SearchForumPage(keyword = keyword)
                                    1 -> SearchThreadPage(keyword = keyword, initialSortType = searchThreadSortType)
                                    else -> SearchUserPage(keyword = keyword)
                                }
                            }
                        }
                    }
                    showSuggestions && query.text.isNotBlank() -> {
                        LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = IosSearchContentBottomPadding + 16.dp)) {
                            item {
                                IosGroupedList {
                                    suggestions.forEachIndexed { index, suggestion ->
                                        IosListRow(suggestion, systemName = "magnifyingglass",
                                            showTopSeparator = index > 0, onClick = { submitKeyword(suggestion) })
                                    }
                                }
                            }
                        }
                    }
                    else -> SearchLanding(
                        background, landingState, searchHistories, forums, topics, submitKeyword,
                        onDelete = { viewModel.send(SearchUiIntent.DeleteSearchHistory(it.id)) },
                        onClear = { viewModel.send(SearchUiIntent.ClearSearchHistory) },
                    )
                }
            }
        }
        SearchCapsule(
            query, onQueryChange, submitKeyword, cancelSearch, focusRequester,
            { capsule.floatValue }, origin.rect, searchBackdrop, Modifier.align(Alignment.BottomCenter)
                .graphicsLayer { alpha = if (closing && autoFocus) 0f else 1f }
                .fillMaxWidth().windowInsetsPadding(bottomInsets).padding(horizontal = IosSearchHorizontalMargin),
        )
        IosToastHost(snackbar, Modifier.align(Alignment.BottomCenter), IosSearchContentBottomPadding + IosSearchBottomMargin)
    }
}

@Composable
private fun SearchCapsule(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    submitKeyword: (String) -> Unit,
    cancelSearch: () -> Unit,
    focusRequester: FocusRequester,
    widthProgress: () -> Float,
    source: Rect?,
    searchBackdrop: Backdrop,
    modifier: Modifier,
) {
    val colors = LocalGlassColors.current
    val reveal = { ((widthProgress() - 0.82f) / 0.18f).coerceIn(0f, 1f) }
    Box(modifier) {
        SearchOutline(widthProgress, source, colors, Modifier.matchParentSize())
        IosBottomSearchToolbar(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = submitKeyword,
            onCancel = cancelSearch,
            cancelLabel = stringResource(R.string.button_cancel),
            placeholder = stringResource(R.string.title_search),
            modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = reveal() },
            backdrop = searchBackdrop,
            focusRequester = focusRequester,
            autoFocus = false,
        )
    }
}

@Composable
private fun SearchFilters(selected: Int, sort: Int, onSelect: (Int) -> Unit, onSort: (Int) -> Unit) {
    val labels = listOf(R.string.title_search_forum, R.string.title_search_thread, R.string.title_search_user)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IosSegmentedControl(
            items = labels.mapIndexed { index, label -> index to stringResource(label) },
            selected = selected, onSelected = onSelect, height = 38.dp, modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(
            visible = selected == 1,
            enter = expandHorizontally(tween(240), expandFrom = Alignment.End, clip = false) +
                fadeIn(tween(180)) + scaleIn(tween(240), initialScale = 0f, transformOrigin = TransformOrigin(1f, 0.5f)),
            exit = shrinkHorizontally(tween(210), shrinkTowards = Alignment.End, clip = false) +
                fadeOut(tween(150)) + scaleOut(tween(210), targetScale = 0f, transformOrigin = TransformOrigin(1f, 0.5f)),
        ) {
            val options = listOf(
                SearchThreadSortType.SORT_TYPE_NEWEST to R.string.title_search_order_new,
                SearchThreadSortType.SORT_TYPE_OLDEST to R.string.title_search_order_old,
                SearchThreadSortType.SORT_TYPE_RELATIVE to R.string.title_search_order_relevant,
            )
            IosPopMenuButton(itemCount = options.size, modifier = Modifier.padding(start = 10.dp), anchor = { open ->
                GlassIconButton(onClick = open) {
                    SfIcon("arrow.up.arrow.down", stringResource(options.first { it.first == sort }.second), size = 18.dp)
                }
            }) { close ->
                options.forEach { (value, label) ->
                    IosMenuItem(stringResource(label), systemName = if (value == sort) "checkmark" else null,
                        onClick = { onSort(value); close() })
                }
            }
        }
    }
}
