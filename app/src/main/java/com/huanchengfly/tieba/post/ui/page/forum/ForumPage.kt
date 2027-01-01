package com.huanchengfly.tieba.post.ui.page.forum

import com.huanchengfly.tieba.post.ui.page.main.explore.LocalFeedHeader
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Text
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.frsPage.ForumInfo
import com.huanchengfly.tieba.post.arch.GlobalEvent
import androidx.compose.ui.draw.drawWithContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.getInt
import com.huanchengfly.tieba.post.models.ForumHistoryExtra
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.glass.SharedToolbarButton
import com.huanchengfly.tieba.post.ui.glass.GlassIconButton
import com.huanchengfly.tieba.post.ui.glass.IosMenuItem
import com.huanchengfly.tieba.post.ui.glass.IosPopMenuButton
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ReplyPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListPage
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListPage
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiEvent
import com.huanchengfly.tieba.post.ui.page.settings.IosGlassPageScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalIosFeed
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.FeedSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.skeleton
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.requestPinShortcut
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json


private val LoadDistance = 70.dp

fun getSortType(
    context: Context,
    forumName: String,
): Int {
    val defaultSortType = context.appPreferences.defaultSortType?.toIntOrNull() ?: 0
    return context.dataStore.getInt("${forumName}_sort_type", defaultSortType)
}

suspend fun setSortType(
    context: Context,
    forumName: String,
    sortType: Int,
) {
    context.dataStore.edit {
        it[intPreferencesKey("${forumName}_sort_type")] = sortType
    }
}

private suspend fun sendToDesktop(
    context: Context,
    forum: ForumInfo,
    onSuccess: () -> Unit = {},
    onFailure: (String) -> Unit = {}
) {
    requestPinShortcut(
        context,
        "forum_${forum.id}",
        forum.avatar,
        context.getString(R.string.title_forum, forum.name),
        Intent(Intent.ACTION_VIEW).setData(Uri.parse("tblite://forum/${forum.name}")),
        onSuccess = onSuccess,
        onFailure = onFailure
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://forum/{forumName}")
    ]
)
@Composable
fun ForumPage(
    forumName: String,
    viewModel: ForumViewModel = pageViewModel(),
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ForumUiIntent.Load(forumName, getSortType(context, forumName)))
        viewModel.initialized = true
    }

    val scaffoldState = rememberScaffoldState()
    val snackbarHostState = scaffoldState.snackbarHostState
    viewModel.onEvent<ForumUiEvent.SignIn.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_sign_success,
                "${it.signBonusPoint}",
                "${it.userSignRank}"
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.SignIn.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_sign_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_like_success,
                it.memberSum,
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_like_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_success
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_failed,
                it.errorMsg
            )
        )
    }

    val state by viewModel.uiState.collectAsState()
    val forumInfo = state.forum
    val tbs = state.tbs
    val generalTabs = remember(state.navTabInfo) {
        state.navTabInfo?.tab?.filter { it.isGeneralTab == 1 && it.tabType == 15 }.orEmpty()
    }

    val account = LocalAccount.current
    val pagerState = rememberPagerState(pageCount = { 2 + generalTabs.size })
    val lists = List(2 + generalTabs.size) { rememberLazyListState() }
    val currentPage = pagerState.currentPage.coerceIn(lists.indices)
    val currentListState = lists[currentPage]
    val coroutineScope = rememberCoroutineScope()
    val header = rememberSaveable(forumName, saver = ForumHomeScroll.saver) { ForumHomeScroll() }

    val unlikeDialogState = rememberDialogState()

    LaunchedEffect(forumInfo) {
        if (forumInfo != null && !context.appPreferences.incognitoMode) {
            val (forum) = forumInfo
            HistoryUtil.saveHistory(
                History(
                    title = context.getString(R.string.title_forum, forum.name),
                    timestamp = System.currentTimeMillis(),
                    avatar = forum.avatar,
                    type = HistoryUtil.TYPE_FORUM,
                    data = forum.name,
                    extras = Json.encodeToString(ForumHistoryExtra(forum.id))
                )
            )
        }
    }

    if (account != null && forumInfo != null) {
        ConfirmDialog(
            dialogState = unlikeDialogState,
            onConfirm = {
                viewModel.send(
                    ForumUiIntent.Unlike(forumInfo.get { id }, forumName, tbs ?: account.tbs)
                )
            },
            title = {
                Text(
                    text = stringResource(
                        id = R.string.title_dialog_unfollow_forum,
                        forumName
                    )
                )
            }
        )
    }

    onGlobalEvent<GlobalEvent.AddThreadSuccess>() {
        header.expand()
        coroutineScope.launch {
            if (currentPage >= 2) {
                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                emitGlobalEvent(GeneralTabListUiEvent.Refresh())
            } else {
                emitGlobalEventSuspend(
                    ForumThreadListUiEvent.BackToTop(
                        currentPage == 1
                    )
                )
                emitGlobalEventSuspend(
                    ForumThreadListUiEvent.Refresh(
                        currentPage == 1,
                        getSortType(
                            context,
                            forumName
                        )
                    )
                )
            }
        }
    }

    onGlobalEvent<ForumThreadListUiEvent.AddThread>(
        filter = { it.forumName == forumName },
    ) {
        if (account == null) {
            context.toastShort(R.string.title_not_logged_in)
        } else if (forumInfo != null) {
            navigator.navigate(
                ReplyPageDestination(
                    forumId = forumInfo.get { id },
                    forumName = forumName,
                    threadId = 0L,
                )
            )
        } else context.toastShort(R.string.toast_add_thread_failed)
    }

    // The outgoing navigation toolbar is drawn above the destination until RESUMED.
    // Keep measuring and loading underneath it, but only reveal this page once.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var entered by rememberSaveable(forumName) {
        mutableStateOf(lifecycle.currentState == Lifecycle.State.RESUMED)
    }
    LaunchedEffect(lifecycle) {
        lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        entered = true
    }
    ProvideNavigator(navigator = navigator) {
        IosGlassPageScaffold(Modifier.fillMaxSize()) { background, _ ->
            CompositionLocalProvider(LocalIosFeed provides true) {
                StateScreen(
                    modifier = Modifier.fillMaxSize().background(
                        if (ExtendedTheme.colors.isNightMode) Color.Black else background.copy(alpha = 1f)
                    ).drawWithContent { if (entered) drawContent() },
                    isEmpty = forumInfo == null,
                    isError = state.isError,
                    isLoading = state.isLoading,
                    onReload = {
                        viewModel.send(
                            ForumUiIntent.Load(
                                forumName,
                                getSortType(context, forumName)
                            )
                        )
                    },
                    loadingScreen = {
                        LoadingPlaceholder(forumName)
                    }
                ) {
                    val labels = listOf(
                        stringResource(R.string.tab_forum_latest),
                        stringResource(R.string.tab_forum_good),
                    ) + generalTabs.map { it.tabName }
                    val tab = generalTabs.getOrNull(currentPage - 2)
                    val sorts = if (currentPage == 0) listOf(
                        stringResource(R.string.title_sort_by_reply),
                        stringResource(R.string.title_sort_by_send),
                    ) else tab?.sort_menu?.map { it.text }.orEmpty()
                    var tabSorts by rememberSaveable(forumName, labels.size) {
                        mutableStateOf(IntArray(labels.size).apply { this[0] = getSortType(context, forumName) })
                    }
                    val filters: @Composable () -> Unit = {
                        val selectedSort = tabSorts[currentPage]
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ForumFilterBar(
                                labels = labels,
                                selected = currentPage,
                                onSelected = { index ->
                                    coroutineScope.launch {
                                        lists[index].requestScrollToItem(0)
                                        pagerState.animateScrollToPage(index)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            if (sorts.isEmpty()) {
                                GlassIconButton(onClick = {}, modifier = Modifier.size(36.dp), enabled = false) {
                                    SfIcon("arrow.up.arrow.down", stringResource(R.string.btn_more), size = 17.dp)
                                }
                            } else {
                                IosPopMenuButton(itemCount = sorts.size, anchor = { open ->
                                    GlassIconButton(onClick = open, modifier = Modifier.size(36.dp)) {
                                        SfIcon("arrow.up.arrow.down", stringResource(R.string.btn_more), size = 17.dp)
                                    }
                                }) { close ->
                                    sorts.forEachIndexed { index, label ->
                                        IosMenuItem(
                                            title = label,
                                            systemName = if (selectedSort == index) "checkmark" else null,
                                            onClick = {
                                                close()
                                                if (selectedSort != index) {
                                                    tabSorts = tabSorts.copyOf().apply { this[currentPage] = index }
                                                    coroutineScope.launch {
                                                        if (tab == null) {
                                                            setSortType(context, forumName, index)
                                                            emitGlobalEvent(ForumThreadListUiEvent.Refresh(false, index))
                                                        } else {
                                                            emitGlobalEvent(GeneralTabListUiEvent.Refresh(tab.sort_menu[index].source_id))
                                                        }
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    MyScaffold(
                        scaffoldState = scaffoldState,
                        backgroundColor = background,
                        modifier = Modifier.fillMaxSize(),
                        floatingActionButton = {
                            if (context.appPreferences.forumFabFunction != "hide" || (context.appPreferences.hideReply == true && context.appPreferences.forumFabFunction == "post")) {
                                GlassIconButton(
                                    onClick = {
                                        when (context.appPreferences.forumFabFunction) {
                                            "refresh" -> {
                                                header.expand()
                                                coroutineScope.launch {
                                                    if (currentPage >= 2) {
                                                        emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                                        emitGlobalEvent(GeneralTabListUiEvent.Refresh())
                                                    } else {
                                                        emitGlobalEventSuspend(
                                                            ForumThreadListUiEvent.BackToTop(
                                                                currentPage == 1
                                                            )
                                                        )
                                                        emitGlobalEventSuspend(
                                                            ForumThreadListUiEvent.Refresh(
                                                                currentPage == 1,
                                                                getSortType(
                                                                    context,
                                                                    forumName
                                                                )
                                                            )
                                                        )
                                                    }
                                                }
                                            }

                                            "back_to_top" -> {
                                                header.expand()
                                                coroutineScope.launch {
                                                    if (currentPage >= 2) {
                                                        emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                                    } else {
                                                        emitGlobalEvent(
                                                            ForumThreadListUiEvent.BackToTop(
                                                                currentPage == 1
                                                            )
                                                        )
                                                    }
                                                }
                                            }

                                            else -> {
                                                coroutineScope.launch {
                                                    emitGlobalEvent(
                                                        ForumThreadListUiEvent.AddThread(forumName)
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.navigationBarsPadding().size(50.dp)
                                ) {
                                    SfIcon(
                                        when (context.appPreferences.forumFabFunction) {
                                            "refresh" -> "arrow.clockwise"
                                            "back_to_top" -> "chevron.up"
                                            else -> "square.and.pencil"
                                        },
                                        stringResource(when (context.appPreferences.forumFabFunction) {
                                            "refresh" -> R.string.btn_refresh
                                            "back_to_top" -> R.string.btn_back_to_top
                                            else -> R.string.title_thread
                                        }),
                                        tint = LocalGlassColors.current.accent,
                                    )
                                }
                            }
                        }
                    ) {
                        val (forum) = forumInfo!!
                        ForumHomeLayout(
                            forum = forum,
                            header = header,
                            listState = currentListState,
                            filters = filters,
                            background = background,
                            onFollowOrSign = {
                                val token = tbs ?: account?.tbs
                                if (token != null) {
                                    viewModel.send(
                                        if (forum.is_like != 1) ForumUiIntent.Like(forum.id, forum.name, token)
                                        else ForumUiIntent.SignIn(forum.id, forum.name, token)
                                    )
                                }
                            },
                            onSendToDesktop = {
                                coroutineScope.launch {
                                    sendToDesktop(
                                        context,
                                        forum,
                                        onSuccess = {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = context.getString(
                                                        R.string.toast_send_to_desktop_success
                                                    )
                                                )
                                            }
                                        },
                                        onFailure = {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    message = context.getString(
                                                        R.string.toast_send_to_desktop_failed,
                                                        it
                                                    )
                                                )
                                            }
                                        }
                                    )
                                }
                            },
                            onUnfollow = { unlikeDialogState.show() },
                        ) {
                            CompositionLocalProvider(LocalFeedHeader provides header) {
                                LazyLoadHorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize(),
                                    key = { it },
                                    verticalAlignment = Alignment.Top,
                                    userScrollEnabled = true,
                                ) { pageIndex ->
                                    when (pageIndex) {
                                        0, 1 -> ForumThreadListPage(

                                            forumId = forumInfo.get { id },
                                            forumName = forumInfo.get { name },
                                            isGood = pageIndex == 1,
                                            lazyListState = lists[pageIndex],
                                        )
                                        else -> {
                                            val tabIndex = pageIndex - 2
                                            if (tabIndex < generalTabs.size) {
                                                GeneralTabListPage(

                                                    forumId = forumInfo.get { id },
                                                    forumName = forumInfo.get { name },
                                                    navTabInfo = generalTabs[tabIndex],
                                                    lazyListState = lists[pageIndex],
                                                    viewModel = pageViewModel(key = "general_tab_$tabIndex"),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingPlaceholder(forumName: String) {
    val navigator = LocalNavigator.current
    val colors = LocalGlassColors.current
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 18.dp).size(100.dp).skeleton(shape = CircleShape))
            Text(stringResource(R.string.title_forum, forumName),
                Modifier.padding(top = 12.dp, start = 20.dp, end = 20.dp),
                fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.content, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Box(Modifier.padding(top = 6.dp).width(166.dp).height(13.dp).skeleton(shape = CircleShape))
        }
        val back = stringResource(R.string.button_back)
        Row(Modifier.fillMaxWidth().padding(10.dp, 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            SharedToolbarButton("back", back, { navigator.navigateUp() }, group = "navigation") {
                SfIcon("chevron.left", back, mirrored = true, size = 20.dp)
            }
            SharedToolbarButton("forum-menu", stringResource(R.string.btn_more), {}, enabled = false) {
                SfIcon("ellipsis", null)
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 211.dp)) {
            Row(Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(4) {
                    Box(Modifier.weight(1f).height(56.dp).skeleton(shape = RoundedCornerShape(17.dp)))
                }
            }
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 17.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).height(36.dp).skeleton(shape = CircleShape))
                Box(Modifier.size(36.dp).skeleton(shape = CircleShape))
            }
            FeedSkeleton()
        }
    }
}
