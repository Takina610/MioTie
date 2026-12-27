package com.huanchengfly.tieba.post.ui.page.forum

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.frsPage.ForumInfo
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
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
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.glass.GlassButton
import com.huanchengfly.tieba.post.ui.glass.GlassEmphasis
import com.huanchengfly.tieba.post.ui.glass.GlassIconButton
import com.huanchengfly.tieba.post.ui.glass.IosMenuItem
import com.huanchengfly.tieba.post.ui.glass.IosPopMenuButton
import com.huanchengfly.tieba.post.ui.glass.IosSegmentedControl
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.glass.SharedToolbarButton
import com.huanchengfly.tieba.post.ui.glass.ToolbarMenu
import com.huanchengfly.tieba.post.ui.glass.ToolbarMenuItem
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumSearchPostPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ReplyPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListPage
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListPage
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiEvent
import com.huanchengfly.tieba.post.ui.page.settings.IosGlassPageScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalIosFeed
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.FeedSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.states.SkeletonSegments
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.skeleton
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.requestPinShortcut
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay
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

@Composable
private fun ForumHeaderPlaceholder(
    forumName: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarPlaceholder(size = Sizes.Large)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.title_forum, forumName),
                    style = IosTypography.title2, color = LocalGlassColors.current.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (LocalAccount.current != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100))
                        .skeleton(shape = CircleShape)
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text(text = stringResource(id = R.string.button_sign_in), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ForumHeader(
    forumInfoImmutableHolder: ImmutableHolder<ForumInfo>,
    onOpenForumInfo: () -> Unit,
    onBtnClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (forum) = forumInfoImmutableHolder
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(
                data = forum.avatar,
                size = Sizes.Large,
                contentDescription = null
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.debounceClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenForumInfo
                    )
                ) {
                    Text(
                        text = stringResource(id = R.string.title_forum, forum.name),
                        style = IosTypography.title2, color = LocalGlassColors.current.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
//                    Icon(
//                        imageVector = Icons.Rounded.KeyboardArrowRight,
//                        contentDescription = null,
//                        modifier = Modifier.size(16.dp)
//                    )
                }
                AnimatedVisibility(visible = forum.is_like == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = max(
                                0F,
                                min(
                                    1F,
                                    forum.cur_score * 1.0F / (max(1.0F, forum.levelup_score * 1.0F))
                                )
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .height(5.dp),
                            color = LocalGlassColors.current.accent,
                            backgroundColor = ExtendedTheme.colors.primary.copy(alpha = 0.25f)
                        )
                        Text(
                            text = stringResource(
                                id = R.string.tip_forum_header_liked,
                                forum.user_level.toString(),
                                forum.level_name
                            ),
                            style = IosTypography.caption,
                            color = LocalGlassColors.current.secondaryContent,
                        )
                    }
                }
            }
            val btnEnabled =
                (forum.is_like != 1) || (forum.sign_in_info?.user_info?.is_sign_in != 1)
            if (LocalAccount.current != null) {
                GlassButton(
                    onClick = onBtnClick,
                    height = 36.dp,
                    emphasis = if (btnEnabled) GlassEmphasis.Prominent else GlassEmphasis.Regular,
                    enabled = btnEnabled,
                ) {
                    val text = when {
                        forum.is_like != 1 -> stringResource(id = R.string.button_follow)
                        forum.sign_in_info?.user_info?.is_sign_in == 1 -> stringResource(
                            id = R.string.button_signed_in,
                            forum.sign_in_info.user_info.cont_sign_num
                        )

                        else -> stringResource(id = R.string.button_sign_in)
                    }
                    Text(text = text, style = IosTypography.subheadline)
                }
            }
        }
//        Row(
//            modifier = Modifier
//                .clip(RoundedCornerShape(8.dp))
//                .background(color = ExtendedTheme.colors.chip)
//                .padding(vertical = 20.dp),
//            verticalAlignment = Alignment.CenterVertically,
//        ) {
//            StatCardItem(
//                statNum = forum.member_num,
//                statText = stringResource(id = R.string.text_stat_follow)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.thread_num,
//                statText = stringResource(id = R.string.text_stat_threads)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.post_num,
//                statText = stringResource(id = R.string.title_stat_posts_num)
//            )
//        }
    }
}

private fun shareForum(context: Context, forumName: String) {
    TiebaUtil.shareText(
        context,
        "https://tieba.baidu.com/f?kw=$forumName",
        context.getString(R.string.title_forum, forumName)
    )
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

    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isLoading,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isError,
        initial = false
    )
    val forumInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::forum,
        initial = null
    )
    val tbs by viewModel.uiState.collectPartialAsState(prop1 = ForumUiState::tbs, initial = null)
    val navTabInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::navTabInfo,
        initial = null
    )
    val generalTabs by remember {
        derivedStateOf {
            navTabInfo?.tab?.filter { it.isGeneralTab == 1 }?.filter { it.tabType == 15 } ?: emptyList()
        }
    }

    val account = LocalAccount.current
    val pagerState = rememberPagerState(pageCount = { 2 + generalTabs.size })
    val latestListState = rememberLazyListState()
    val goodListState = rememberLazyListState()

    val currentPage by remember {
        derivedStateOf {
            pagerState.currentPage
        }
    }

    val currentListState = if (currentPage == 0) latestListState else goodListState

    val coroutineScope = rememberCoroutineScope()

    val density = LocalDensity.current

    var heightOffset by rememberSaveable { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (Sizes.Large + 16.dp * 2).toPx()
            }
        )
    }

    val isListAtTop by remember(currentListState) {
        derivedStateOf {
            currentListState.firstVisibleItemIndex == 0 && currentListState.firstVisibleItemScrollOffset == 0
        }
    }

    val isHeaderExpanded by remember {
        derivedStateOf { heightOffset == 0f }
    }

    val enablePullToRefresh by remember {
        derivedStateOf { currentPage < 2 && isListAtTop && isHeaderExpanded }
    }

    val isShowTopBarArea by remember {
        derivedStateOf {
            heightOffset.absoluteValue < headerHeight
        }
    }

    val unlikeDialogState = rememberDialogState()

    LaunchedEffect(forumInfo) {
        if (forumInfo != null && !context.appPreferences.incognitoMode) {
            val (forum) = forumInfo as ImmutableHolder<ForumInfo>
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
                    ForumUiIntent.Unlike(forumInfo!!.get { id }, forumName, tbs ?: account.tbs)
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
                    forumId = forumInfo!!.get { id },
                    forumName = forumName,
                    threadId = 0L,
                )
            )
        } else context.toastShort(R.string.toast_add_thread_failed)
    }

    ProvideNavigator(navigator = navigator) {
        IosGlassPageScaffold(Modifier.fillMaxSize()) { background, _ ->
            CompositionLocalProvider(LocalIosFeed provides true) {
                StateScreen(
                    modifier = Modifier.fillMaxSize(),
                    isEmpty = forumInfo == null,
                    isError = isError,
                    isLoading = isLoading,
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
                    MyScaffold(
                        scaffoldState = scaffoldState,
                        backgroundColor = background,
                        modifier = Modifier.fillMaxSize(),
                        topBar = {
                            Column {
                                ForumToolbar(
                                    forumName = forumName,
                                    showTitle = !isShowTopBarArea,
                                    onSendToDesktop = {
                                        if (forumInfo != null) {
                                            val (forum) = forumInfo!!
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
                                        }
                                    },
                                    onUnfollow = if (forumInfo?.get { is_like } == 1) ({ unlikeDialogState.show() }) else null,
                                    forumId = forumInfo?.get { id }
                                )
                                val containerHeight by remember {
                                    derivedStateOf {
                                        with(density) {
                                            (headerHeight + heightOffset).toDp()
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .height(containerHeight)
                                        .clipToBounds()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .wrapContentHeight(
                                                align = Alignment.Bottom,
                                                unbounded = true
                                            )
                                            .onSizeChanged {
                                                headerHeight = it.height.toFloat()
                                            }
                                    ) {
                                        forumInfo?.let { holder ->
                                            ForumHeader(
                                                forumInfoImmutableHolder = holder,
                                                onOpenForumInfo = {
                                                    navigator.navigate(
                                                        ForumDetailPageDestination(
                                                            forumId = holder.get { this.id })
                                                    )
                                                },
                                                onBtnClick = {
                                                    val (forum) = holder
                                                    when {
                                                        forum.is_like != 1 -> viewModel.send(
                                                            ForumUiIntent.Like(
                                                                forum.id,
                                                                forum.name,
                                                                tbs ?: account!!.tbs
                                                            )
                                                        )

                                                        forum.sign_in_info?.user_info?.is_sign_in != 1 -> {
                                                            viewModel.send(
                                                                ForumUiIntent.SignIn(
                                                                    forum.id,
                                                                    forum.name,
                                                                    tbs ?: account!!.tbs
                                                                )
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp)
                                            )
                                        }
                                    }
                                }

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
                                val selectedSort = tabSorts[currentPage]
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val scroll = rememberScrollState()
                                    Box(Modifier.weight(1f).then(if (labels.size > 4) Modifier.horizontalScroll(scroll) else Modifier)) {
                                        IosSegmentedControl(
                                            items = labels.mapIndexed { index, label -> index to label },
                                            selected = currentPage,
                                            onSelected = { coroutineScope.launch { pagerState.animateScrollToPage(it) } },
                                            height = 36.dp,
                                            modifier = if (labels.size > 4) Modifier.width(88.dp * labels.size) else Modifier.fillMaxWidth(),
                                        )
                                        LaunchedEffect(currentPage, labels.size) {
                                            if (labels.size > 4) scroll.animateScrollTo(with(density) { (88.dp * (currentPage - 1)).roundToPx() }.coerceAtLeast(0))
                                        }
                                    }
                                    if (sorts.isNotEmpty()) {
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
                        },
                        floatingActionButton = {
                            if (context.appPreferences.forumFabFunction != "hide" || (context.appPreferences.hideReply == true && context.appPreferences.forumFabFunction == "post")) {
                                GlassIconButton(
                                    onClick = {
                                        when (context.appPreferences.forumFabFunction) {
                                            "refresh" -> {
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
                    ) { contentPadding ->
                        var isFakeLoading by remember { mutableStateOf(false) }
                        LaunchedEffect(isFakeLoading) {
                            if (isFakeLoading) {
                                delay(1000)
                                isFakeLoading = false
                            }
                        }

                        PullToRefreshLayout(
                            refreshing = isFakeLoading,
                            enabled = enablePullToRefresh,
                            onRefresh = {
                                coroutineScope.emitGlobalEvent(
                                    ForumThreadListUiEvent.Refresh(
                                        currentPage == 1,
                                        getSortType(
                                            context,
                                            forumName
                                        )
                                    )
                                )
                                isFakeLoading = true
                            }
                        ) {
                            val headerNestedScrollConnection = remember {
                                object : NestedScrollConnection {
                                    override fun onPreScroll(
                                        available: Offset,
                                        source: NestedScrollSource,
                                    ): Offset {
                                        if (available.y < 0) {
                                            val prevHeightOffset = heightOffset
                                            heightOffset = max(heightOffset + available.y, -headerHeight)
                                            if (prevHeightOffset != heightOffset) {
                                                return Offset(0f, heightOffset - prevHeightOffset)
                                            }
                                        }

                                        return Offset.Zero
                                    }

                                    override fun onPostScroll(
                                        consumed: Offset,
                                        available: Offset,
                                        source: NestedScrollSource,
                                    ): Offset {
                                        if (available.y > 0f) {
                                            // Adjust the height offset in case the consumed delta Y is less than what was
                                            // recorded as available delta Y in the pre-scroll.
                                            val prevHeightOffset = heightOffset
                                            heightOffset = min(heightOffset + available.y, 0f)
                                            if (prevHeightOffset != heightOffset) {
                                                return Offset(0f, heightOffset - prevHeightOffset)
                                            }
                                        }

                                        return Offset.Zero
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(headerNestedScrollConnection)
                            ) {
                                CompositionLocalProvider(LocalFloatingHeaderInset provides contentPadding.calculateTopPadding()) {
                                    if (forumInfo != null) {
                                        LazyLoadHorizontalPager(
                                            state = pagerState,
                                            modifier = Modifier.fillMaxSize(),
                                            key = { it },
                                            verticalAlignment = Alignment.Top,
                                            userScrollEnabled = true,
                                        ) { pageIndex ->
                                            when (pageIndex) {
                                                0, 1 -> ForumThreadListPage(
                                                    forumId = forumInfo!!.get { id },
                                                    forumName = forumInfo!!.get { name },
                                                    isGood = pageIndex == 1,
                                                    lazyListState = if (pageIndex == 0) latestListState else goodListState
                                                )
                                                else -> {
                                                    val tabIndex = pageIndex - 2
                                                    if (tabIndex < generalTabs.size) {
                                                        GeneralTabListPage(
                                                            forumId = forumInfo!!.get { id },
                                                            forumName = forumInfo!!.get { name },
                                                            navTabInfo = generalTabs[tabIndex],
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
    }
}

@Composable
fun LoadingPlaceholder(
    forumName: String
) {
    MyScaffold(
        backgroundColor = Color.Transparent,
        modifier = Modifier
            .fillMaxSize(),
        topBar = {
            ForumToolbar(
                forumName = forumName,
                showTitle = false,
            )
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ForumHeaderPlaceholder(
                forumName = forumName,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            SkeletonSegments()
            FeedSkeleton()
        }
    }
}

@Composable
private fun ForumToolbar(
    forumName: String,
    showTitle: Boolean,
    onSendToDesktop: (() -> Unit)? = null,
    onUnfollow: (() -> Unit)? = null,
    forumId: Long? = null,
) {
    val navigator = LocalNavigator.current
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(62.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val back = stringResource(R.string.button_back)
        SharedToolbarButton("back", back, { navigator.navigateUp() }, group = "navigation") {
            SfIcon("chevron.left", back, mirrored = true)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (showTitle) Text(
                stringResource(R.string.title_forum, forumName), style = IosTypography.headline,
                color = LocalGlassColors.current.content, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        val context = LocalContext.current
        ToolbarMenu("forum-menu", buildList {
            if (forumId != null) {
                add(ToolbarMenuItem(stringResource(R.string.btn_search_in_forum), "magnifyingglass") {
                    navigator.navigate(ForumSearchPostPageDestination(forumName, forumId))
                })
            }
            add(ToolbarMenuItem(stringResource(R.string.title_share), "square.and.arrow.up") {
                shareForum(context, forumName)
            })
            if (onSendToDesktop != null) {
                add(ToolbarMenuItem(stringResource(R.string.title_send_to_desktop), "plus.app", onClick = onSendToDesktop))
            }
            if (onUnfollow != null) {
                add(ToolbarMenuItem(stringResource(R.string.title_unfollow), "person.badge.minus",
                    destructive = true, onClick = onUnfollow))
            }
        })
    }
}
