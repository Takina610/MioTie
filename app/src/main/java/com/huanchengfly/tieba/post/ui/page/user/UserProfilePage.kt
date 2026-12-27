package com.huanchengfly.tieba.post.ui.page.user

import com.huanchengfly.tieba.post.ui.glass.SharedToolbarButton
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.absoluteValue
import com.huanchengfly.tieba.post.ui.glass.IosPinnedPage
import com.huanchengfly.tieba.post.ui.glass.IosToastHost
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.glass.GlassButton
import com.huanchengfly.tieba.post.ui.glass.GlassEmphasis
import com.huanchengfly.tieba.post.ui.glass.IosGroupedList
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.ToolbarMenu
import com.huanchengfly.tieba.post.ui.glass.ToolbarMenuItem
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.FollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.ForumFilterBar
import com.huanchengfly.tieba.post.ui.page.forum.ForumHeaderScroll
import com.huanchengfly.tieba.post.ui.page.settings.IosGlassPageScaffold
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfileActivity
import com.huanchengfly.tieba.post.ui.page.user.likeforum.UserLikeForumPage
import com.huanchengfly.tieba.post.ui.page.user.post.UserPostPage
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalIosFeed
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@ExperimentalMaterialApi
@Destination
@Composable
fun UserProfilePage(
    uid: Long,
    navigator: DestinationsNavigator,
    viewModel: UserProfileViewModel = pageViewModel(),
) {
    val account = LocalAccount.current

    val isSelf = remember(account, uid) {
        account?.uid == uid.toString()
    }

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(UserProfileUiIntent.Refresh(uid))
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::isRefreshing,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::error,
        initial = null
    )
    val user by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::user,
        initial = null
    )
    val disableButton by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::disableButton,
        initial = false
    )

    val isError by remember {
        derivedStateOf { error != null }
    }
    val isEmpty by remember {
        derivedStateOf { user == null }
    }
    val permissionSettingDialogDialogState = rememberDialogState()
    var dialogPermissionList by remember {
        mutableStateOf(PermissionListBean())
    }
    viewModel.onEvent<UserProfileUiEvent.ShowPermissionSettingDialog> {
        dialogPermissionList = it.permList
        permissionSettingDialogDialogState.show()
    }
    PermissionSettingDialogM2(
        dialogState = permissionSettingDialogDialogState,
        initialPermissionList = dialogPermissionList,
        onConfirm = { updatedBean ->
            viewModel.send(UserProfileUiIntent.SetUserBlack(uid, account!!.tbs, updatedBean))
        }
    )

    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = isEmpty,
            isError = isError,
            isLoading = isRefreshing,
            onReload = { viewModel.send(UserProfileUiIntent.Refresh(uid)) },
            errorScreen = { ErrorScreen(error = error.getOrNull()) }
        ) {
            user?.let {
                UserProfileContent(
                    user = it,
                    showActionBtn = account != null,
                    disableButton = disableButton,
                    isSelf = isSelf,
                    onBack = { navigator.navigateUp() },
                    onFollow = {
                        viewModel.send(
                            UserProfileUiIntent.Follow(
                                it.get { portrait },
                                account!!.tbs,
                            )
                        )
                    },
                    onUnfollow = {
                        viewModel.send(
                            UserProfileUiIntent.Unfollow(
                                it.get { portrait },
                                account!!.tbs,
                            )
                        )
                    },
                    onSetUserBlack = { viewModel.send(UserProfileUiIntent.GetUserBlackInfo(uid)) },
                )
            }
        }
    }
}

@ExperimentalMaterialApi
@Preview(showBackground = true)
@Composable
fun PreviewPermissionDialog() {
    val permissionSettingDialogDialogState = rememberDialogState()
    permissionSettingDialogDialogState.show()
    TiebaLiteTheme {
        PermissionSettingDialogM2(
            dialogState = permissionSettingDialogDialogState,
            initialPermissionList = PermissionListBean(1, 1, 1),
            onDismissRequest = {},
            onConfirm = {}
        )
    }
}

@ExperimentalMaterialApi
@Composable
fun PermissionSettingDialogM2(
    dialogState: DialogState,
    initialPermissionList: PermissionListBean,
    onDismissRequest: (() -> Unit)? = null,
    onConfirm: (PermissionListBean) -> Unit
) {
    var currentBean by remember(initialPermissionList) {
        mutableStateOf(initialPermissionList.copy())
    }
    ConfirmDialog(
        onConfirm = { onConfirm(currentBean) },
        dialogState = dialogState,
        onDismiss = onDismissRequest,
        title = {
            Text(
                stringResource(id = R.string.title_ban_interaction)
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. 禁止关注
            val followChecked = currentBean.follow == 1
            SettingRow(
                icon = Icons.Outlined.Block,
                title = stringResource(id = R.string.text_ban_interaction_follow),
                onClick = {
                    val next = !followChecked
                    currentBean = currentBean.copy(follow = if (next) 1 else 0)
                },
                trailing = {
                    Switch(
                        checked = followChecked,
                        onCheckedChange = { isChecked ->
                            currentBean = currentBean.copy(follow = if (isChecked) 1 else 0)
                        }
                    )
                }
            )

            // 2. 禁止互动
            val interactChecked = currentBean.interact == 1
            SettingRow(
                icon = Icons.Outlined.Block,
                title = stringResource(id = R.string.text_ban_interaction_interact),
                summary = stringResource(id = R.string.tip_ban_interaction_interact),
                onClick = {
                    val next = !interactChecked
                    currentBean = currentBean.copy(interact = if (next) 1 else 0)
                },
                trailing = {
                    Switch(
                        checked = interactChecked,
                        onCheckedChange = { isChecked ->
                            currentBean = currentBean.copy(interact = if (isChecked) 1 else 0)
                        }
                    )
                }
            )

            // 3. 禁止私信
            val chatChecked = currentBean.chat == 1
            SettingRow(
                icon = Icons.Outlined.Block,
                title = stringResource(id = R.string.text_ban_interaction_chat),
                onClick = {
                    val next = !chatChecked
                    currentBean = currentBean.copy(chat = if (next) 1 else 0)
                },
                trailing = {
                    Switch(
                        checked = chatChecked,
                        onCheckedChange = { isChecked ->
                            currentBean = currentBean.copy(chat = if (isChecked) 1 else 0)
                        }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfileContent(
    user: ImmutableHolder<User>,
    showActionBtn: Boolean,
    disableButton: Boolean,
    isSelf: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSetUserBlack: () -> Unit,
) {
    val context = LocalContext.current
    val expanded = LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Expanded
    val header = rememberSaveable(user.get { id }, expanded, saver = ForumHeaderScroll.saver) { ForumHeaderScroll() }
    val scope = rememberCoroutineScope()
    val pages = remember(isSelf) {
        listOfNotNull(
            UserProfilePageData(
                id = "threads",
                title = {
                    stringResource(
                        id = R.string.title_profile_threads_tab,
                        it.get { thread_num }.getShortNumString()
                    )
                },
                content = { user, expanded ->
                    UserPostPage(
                        uid = user.get { id },
                        isThread = true,
                        fluid = expanded,
                        enablePullRefresh = expanded,
                    )
                }
            ),
            UserProfilePageData(
                id = "posts",
                title = {
                    stringResource(
                        id = R.string.title_profile_posts_tab,
                        it.get { post_num }.getShortNumString()
                    )
                },
                content = { user, expanded ->
                    UserPostPage(
                        uid = user.get { id },
                        isThread = false,
                        fluid = expanded,
                        enablePullRefresh = expanded,
                    )
                }
            ).takeIf { isSelf },
            UserProfilePageData(
                id = "concern_forums",
                title = {
                    stringResource(
                        id = R.string.title_profile_concern_forums_tab,
                        it.get { my_like_num }.toString()
                    )
                },
                content = { user, expanded ->
                    UserLikeForumPage(
                        uid = user.get { id },
                        fluid = expanded,
                        enablePullRefresh = expanded,
                    )
                }
            ),
        ).toImmutableList()
    }
    val pagerState = rememberPagerState { pages.size }

    val detailScroll = rememberScrollState()
    val blurDistance = with(LocalDensity.current) { 56.dp.toPx() }
    val nicknameTarget by remember(header, expanded) {
        derivedStateOf { !expanded && header.progress >= 0.5f }
    }
    val titleTransition = animateFloatAsState(
        targetValue = if (nicknameTarget) 1f else 0f,
        animationSpec = tween(200),
        label = "profile title",
    )
    val showNickname by remember(titleTransition) { derivedStateOf { titleTransition.value >= 0.5f } }
    IosGlassPageScaffold(Modifier) { background, snackbar ->
        IosPinnedPage(
            title = if (showNickname) user.get { nameShow }.ifBlank { user.get { name } }
                else stringResource(R.string.title_user_profile),
            bottomPadding = 0.dp,
            backgroundColor = background,
            onNavigateBack = onBack,
            separateActions = true,
            topBarBlurProgress = {
                maxOf(header.offsetPx, if (expanded) detailScroll.value.toFloat() else 0f) / blurDistance
            },
            collapseProgress = {
                (titleTransition.value * 2f - 1f).absoluteValue
            },
            actions = {
                UserProfileActions(user, isSelf, onSetUserBlack, showActionBtn, !disableButton) {
                    when {
                        isSelf -> context.goToActivity<EditProfileActivity>()
                        user.get { has_concerned } == 0 -> onFollow()
                        else -> onUnfollow()
                    }
                }
            },
        ) { padding ->
            val inset = padding.calculateTopPadding() - 10.dp
            val profileId = user.get { tieba_uid.ifBlank { id.toString() } }
            val detail: @Composable (Modifier) -> Unit = { modifier ->
                UserProfileDetail(user, profileId, modifier, onCopyIdClick = {
                    TiebaUtil.copyText(context, profileId)
                })
            }
            val feed: @Composable ColumnScope.() -> Unit = {
                Column(
                    Modifier.fillMaxWidth()
                        .profileHeader(header, inset)
                        .scrollable(rememberScrollableState { 0f }, Orientation.Vertical)
                        .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                ) {
                    if (!expanded) {
                        detail(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
                    }
                    ForumFilterBar(
                        labels = pages.map { it.title(user) },
                        selected = pagerState.currentPage,
                        onSelected = { scope.launch { pagerState.animateScrollToPage(it) } },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                CompositionLocalProvider(LocalIosFeed provides true) {
                    LazyLoadHorizontalPager(
                        state = pagerState,
                        key = { pages[it].id },
                        modifier = Modifier.weight(1f).underProfileHeader(header, inset),
                    ) { pages[it].content(user, expanded) }
                }
            }
            CompositionLocalProvider(LocalFloatingHeaderInset provides inset) {
                if (expanded) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                        detail(Modifier.weight(1f).verticalScroll(detailScroll).padding(top = inset + 8.dp, bottom = 8.dp))
                        Column(Modifier.weight(2f).nestedScroll(header), content = feed)
                    }
                } else {
                    var refreshing by remember { mutableStateOf(false) }
                    LaunchedEffect(refreshing) {
                        if (refreshing) {
                            delay(1000)
                            refreshing = false
                        }
                    }
                    PullToRefreshLayout(
                        refreshing = refreshing,
                        onRefresh = {
                            scope.emitGlobalEvent(GlobalEvent.Refresh(key = "user_profile"))
                            refreshing = true
                        },
                    ) {
                        Column(Modifier.fillMaxSize().nestedScroll(header)) {
                            feed()
                        }
                    }
                }
            }
        }
        IosToastHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

// The first row of every tab reserves the toolbar inset. Let the scrolling viewport
// extend behind that inset without moving the rows when switching tabs.
private fun Modifier.underProfileHeader(header: ForumHeaderScroll, inset: Dp) =
    // Clip the pager's hit area as well as its pixels while the tabs are visible.
    graphicsLayer { clip = !header.collapsed }.layout { measurable, constraints ->
        val extra = inset.roundToPx()
        val page = measurable.measure(constraints.copy(
            minHeight = constraints.minHeight + extra,
            maxHeight = constraints.maxHeight + extra,
        ))
        layout(page.width, page.height - extra) { page.placeRelative(0, -extra) }
    }

private fun Modifier.profileHeader(header: ForumHeaderScroll, inset: Dp) =
    clipToBounds().layout { measurable, constraints ->
        val top = inset.roundToPx()
        val card = measurable.measure(constraints)
        val visible = header.visibleHeight(card.height)
        layout(card.width, (visible + top).coerceAtMost(constraints.maxHeight)) {
            if (visible > 0) {
                card.placeRelativeWithLayer(0, top + visible - card.height) {
                    alpha = (visible.toFloat() / top.coerceAtLeast(1)).coerceAtMost(1f)
                }
            }
        }
    }

@Immutable
private data class UserProfilePageData(
    val id: String,
    val title: @Composable (ImmutableHolder<User>) -> String,
    val content: @Composable (ImmutableHolder<User>, Boolean) -> Unit,
)

@Composable
private fun UserProfileActions(
    user: ImmutableHolder<User>,
    isSelf: Boolean,
    onSetUserBlack: () -> Unit,
    showAction: Boolean,
    enabled: Boolean,
    onAction: () -> Unit,
) {
    val context = LocalContext.current
    val loggedIn = LocalAccount.current != null
    fun addToList(category: Int) {
        BlockManager.addBlockAsync(
            Block(
                category = category,
                type = Block.TYPE_USER,
                username = user.get { name }.ifEmpty { user.get { nameShow } },
                uid = user.get { id }.toString(),
            )
        ) { if (it) context.toastShort(R.string.toast_add_success) }
    }
    if (showAction && isSelf) {
        val label = stringResource(R.string.menu_edit_info)
        SharedToolbarButton("edit-profile", label, onAction, enabled = enabled) {
            SfIcon("square.and.pencil", label, size = 20.dp, tint = LocalGlassColors.current.content)
        }
    } else if (showAction) {
        val following = user.get { has_concerned } != 0
        GlassButton(
            onClick = onAction, enabled = enabled, height = 38.dp,
            emphasis = if (following) GlassEmphasis.Regular else GlassEmphasis.Prominent,
        ) {
            Text(
                stringResource(if (following) R.string.button_unfollow else R.string.button_follow),
                style = IosTypography.subheadline, fontWeight = FontWeight.SemiBold,
                color = if (following) LocalGlassColors.current.content else Color.White,
            )
        }
    }
    if (!isSelf) {
        ToolbarMenu("user-menu", buildList {
            add(ToolbarMenuItem(stringResource(R.string.menu_add_user_to_black_list), "nosign") {
                addToList(Block.CATEGORY_BLACK_LIST)
            })
            add(ToolbarMenuItem(stringResource(R.string.menu_add_user_to_white_list), "checkmark.circle") {
                addToList(Block.CATEGORY_WHITE_LIST)
            })
            if (loggedIn) add(ToolbarMenuItem(stringResource(R.string.ban_interact),
                "hand.raised", onClick = onSetUserBlack))
        })
    }
}

@Composable
private fun UserProfileDetail(
    user: ImmutableHolder<User>,
    profileId: String,
    modifier: Modifier,
    onCopyIdClick: () -> Unit,
) {
    val navigator = LocalNavigator.current
    val colors = LocalGlassColors.current
    IosGroupedList(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(104.dp).clip(CircleShape)) {
                val imageUri = StringUtil.getBigAvatarUrl(user.get { portrait })
                NetworkImage(
                    imageUri = imageUri,
                    contentDescription = stringResource(id = R.string.user_portrait),
                    modifier = Modifier
                        .fillMaxSize()
                        .focusable(),
                    //构造PhotoViewData复用NetworkImage，实现头像查看和下载
                    photoViewData = PhotoViewData(
                        picItems = listOf(
                            PicItem(
                                picId = "0",
                                picIndex = 0,
                                url = imageUri,
                                originUrl = imageUri,
                                showOriginBtn = false,
                                originSize = 960
                            )
                        ),
                        index = 0,
                    ),
                    enablePreview = true
                )
            }
            Text(
                StringUtil.getUsernameAnnotatedString(
                    LocalContext.current, user.get { name }, user.get { nameShow }, colors.secondaryContent
                ),
                style = IosTypography.title2, color = colors.content,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val badge = user.getNullableImmutable { bazhu_grade }?.get { desc }?.takeIf { it.isNotBlank() }
                ?: user.getNullableImmutable { new_god_data }?.takeIf { it.get { status } != 0 }?.let {
                    stringResource(R.string.text_god_verify, it.get { field_name })
                }
            if (badge != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Verified, null, Modifier.size(16.dp), tint = colors.accent)
                    Text(badge, style = IosTypography.caption, color = colors.accent)
                }
            }
            Text(
                user.get { intro }.ifBlank { stringResource(R.string.tip_no_intro) },
                style = IosTypography.subheadline, color = colors.secondaryContent,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.clip(CircleShape).clickable(onClick = onCopyIdClick).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(stringResource(R.string.text_profile_user_id, profileId),
                    style = IosTypography.caption, color = colors.secondaryContent)
                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(13.dp), tint = colors.secondaryContent)
            }
            val sex = when (user.get { sex }) {
                1 -> stringResource(R.string.profile_sex_male)
                2 -> stringResource(R.string.profile_sex_female)
                else -> null
            }
            val ip = user.get { ip_address }.takeIf { it.isNotBlank() }?.let {
                stringResource(R.string.text_profile_ip_location, it)
            }
            Text(
                listOfNotNull(sex, ip, stringResource(R.string.text_profile_tb_age, user.get { tb_age }))
                    .joinToString("  ·  "),
                style = IosTypography.caption, color = colors.secondaryContent, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                ProfileMetric(user.get { concern_num }.getShortNumString(), R.string.text_stat_follow,
                    Modifier.weight(1f).clickable {
                        navigator.navigate(FollowListPageDestination(user.get { id }))
                    })
                ProfileMetric(user.get { fans_num }.getShortNumString(), R.string.text_stat_fans, Modifier.weight(1f))
                ProfileMetric(user.get { total_agree_num }.getShortNumString(), R.string.text_stat_agrees, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProfileMetric(value: String, label: Int, modifier: Modifier) {
    val colors = LocalGlassColors.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = IosTypography.headline, color = colors.content)
        Text(stringResource(label), style = IosTypography.caption, color = colors.secondaryContent)
    }
}
