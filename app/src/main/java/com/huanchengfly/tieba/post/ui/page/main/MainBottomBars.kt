package com.huanchengfly.tieba.post.ui.page.main

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.glass.CompactBottomControlIconSize
import com.huanchengfly.tieba.post.ui.glass.GlassBottomBar
import com.huanchengfly.tieba.post.ui.glass.GlassIconButton
import com.huanchengfly.tieba.post.ui.glass.GlassSurfaceStyle
import com.huanchengfly.tieba.post.ui.glass.GlassTabItem
import com.huanchengfly.tieba.post.ui.glass.LocalGlassBackdrop
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.MioGlassHost
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.glass.SfSymbol
import com.huanchengfly.tieba.post.ui.glass.defaultGlassColors
import com.huanchengfly.tieba.post.ui.glass.supportsGlasmio
import com.kyant.backdrop.Backdrop
import io.github.neoruaa.glasmio.icons.SfSymbol as TabSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationBarWithTrailingItem
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.ui.GlasmioBarButtonItemBadge
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import io.github.neoruaa.glasmio.ui.NavigationBarSurfaceHeight
import kotlinx.collections.immutable.ImmutableList

/** Glasmio 导航栏高 58dp，旧版控件使用 64dp。 */
private val DockNavBarHeight = if (supportsGlasmio) NavigationBarSurfaceHeight else 64.dp

/** 下沉态圆钮直径（对齐 MeiloX MiniPlayerHeight = 44dp）。 */
private val DockCompactHeight = 44.dp

/** 导航胶囊与搜索按钮的间距。 */
private val MainBottomBarGap = 8.dp
private const val SearchTabKey = -1

/** 与系统导航栏的底部 inset 取较大值。 */
internal val MainBottomBarMargin = 20.dp

/** 悬浮底栏水平外边距。 */
private val MainBottomBarHorizontalMargin = 20.dp

private val SearchHostSize = DockNavBarHeight
private val CompactSearchSize = if (supportsGlasmio) DockCompactHeight else 48.dp

/** 列表和提示胶囊需避让的底栏高度，系统导航栏由 MainPage 另行处理。 */
val MainBottomOverlayHeight = DockNavBarHeight + MainBottomBarMargin

/** 收起后的圆钮在原高度内垂直居中。 */
val MainBottomCompactOverlayHeight =
    MainBottomOverlayHeight - (DockNavBarHeight - CompactSearchSize) / 2f

@Composable
fun MainBottomBars(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    onExpand: () -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    backdrop: Backdrop,
    onSearchClick: () -> Unit,
    compact: Boolean,
    mergeSearch: Boolean,
    scrollHint: State<Float>,
    themeColors: ExtendedColors = ExtendedTheme.colors,
) {
    val animation = animateFloatAsState(
        targetValue = if (compact) 1f else 0f,
        animationSpec = if (compact) spring(dampingRatio = 0.8f, stiffness = 438.65f) else tween(180),
        label = "MainBottomBarsCompact",
    )
    // Glasmio treats every nonzero progress as an expand target. On a tap,
    // enable the tabs immediately and animate only the presentation layer.
    val tapped = remember { mutableStateOf(false) }
    LaunchedEffect(compact) { if (compact) tapped.value = false }
    val expandTabs = {
        tapped.value = true
        onExpand()
    }
    val compactProgress = remember(animation) {
        derivedStateOf { if (tapped.value) 0f else animation.value.coerceIn(0f, 1f) }
    }
    val accentColor = MaterialTheme.colors.secondary
    val glassColors = remember(themeColors.isNightMode, accentColor) {
        defaultGlassColors(isDark = themeColors.isNightMode, accent = accentColor)
    }
    val tabLabels = ArrayList<String>(navigationItems.size)
    var tabIndex = 0
    while (tabIndex < navigationItems.size) {
        tabLabels += navigationItems[tabIndex].title(tabIndex == currentPosition)
        tabIndex++
    }
    CompositionLocalProvider(
        LocalGlassColors provides glassColors,
        LocalGlassBackdrop provides backdrop,
    ) {
        MioGlassHost {
            val barModifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                        .union(WindowInsets(bottom = MainBottomBarMargin))
                )
                .padding(horizontal = MainBottomBarHorizontalMargin)
                .graphicsLayer {
                    val remaining = if (tapped.value) animation.value.coerceIn(0f, 1f) else 0f
                    scaleX = 1f - 0.06f * remaining
                    scaleY = 1f - 0.08f * remaining
                }
            if (supportsGlasmio) {
                // MeiloX uses one contact surface for both the tab bar and the search lens.
                val searchLabel = stringResource(R.string.button_search)
                val hint = animateFloatAsState(
                    targetValue = scrollHint.value,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = if (scrollHint.value > 0f) 3947.84f else 438.65f,
                    ),
                    label = "NavigationScrollHint",
                )
                GlasmioNavigationBarWithTrailingItem(
                    items = rememberGlasmioTabs(navigationItems, tabLabels),
                    trailingItem = remember(searchLabel) {
                        GlasmioTabItem(SearchTabKey, searchLabel, TabSymbol.Search)
                    },
                    detachTrailingItem = !mergeSearch,
                    selectedKey = currentPosition,
                    onSelected = { key ->
                        if (key == SearchTabKey) onSearchClick() else {
                            onChangePosition(key)
                            navigationItems[key].onClick?.invoke()
                        }
                    },
                    onReselect = { key ->
                        if (key == SearchTabKey) onSearchClick() else {
                            onReselected(key)
                            navigationItems[key].onClick?.invoke()
                        }
                    },
                    onExpand = expandTabs,
                    compactProgress = compactProgress,
                    modifier = barModifier.glasmioNavigationScrollHint(hint),
                )
                return@MioGlassHost
            }
            Row(
                modifier = barModifier.height(DockNavBarHeight),
                horizontalArrangement = Arrangement.spacedBy(MainBottomBarGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBottomBar(
                    items = rememberTabItems(navigationItems, currentPosition, tabLabels),
                    selectedKey = currentPosition,
                    onSelected = onChangePosition,
                    onExpand = expandTabs,
                    compactProgress = compactProgress,
                    compactSize = DockCompactHeight,
                    backdrop = backdrop,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                Box(
                    modifier = Modifier.size(SearchHostSize),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    GlassSearchButton(
                        backdrop = backdrop,
                        compactProgress = compactProgress,
                        onClick = onSearchClick,
                    )
                }
            }
        }
    }
}

/** 搜索按钮与导航栏共享收起进度。 */
@Composable
private fun GlassSearchButton(
    backdrop: Backdrop,
    compactProgress: State<Float>,
    onClick: () -> Unit,
) {
    // 尺寸与图标缩放都放在 layout/draw 阶段读取进度，避免弹簧期间每帧重组。
    val sizeModifier = remember(compactProgress) {
        Modifier.layout { measurable, _ ->
            val progress = compactProgress.value.coerceIn(0f, 1f)
            val size = lerp(SearchHostSize, CompactSearchSize, progress).roundToPx()
            val placeable = measurable.measure(Constraints.fixed(size, size))
            layout(size, size) { placeable.placeRelative(0, 0) }
        }
    }
    val iconScaleModifier = remember(compactProgress) {
        Modifier.graphicsLayer {
            val progress = compactProgress.value.coerceIn(0f, 1f)
            val scale = 1f + (CompactBottomControlIconSize.value / 26f - 1f) * progress
            scaleX = scale
            scaleY = scale
        }
    }
    GlassIconButton(
        onClick = onClick,
        backdrop = backdrop,
        style = GlassSurfaceStyle.Navigation,
        modifier = sizeModifier,
        morphProgress = compactProgress,
        morphCaptureWidth = SearchHostSize,
    ) {
        SfIcon(
            symbol = SfSymbol.Search,
            contentDescription = stringResource(id = R.string.button_search),
            tint = LocalGlassColors.current.content,
            size = 26.dp,
            weight = FontWeight.SemiBold,
            modifier = iconScaleModifier,
        )
    }
}

@Composable
private fun rememberGlasmioTabs(
    items: ImmutableList<NavigationItem>,
    labels: List<String>,
): List<GlasmioTabItem<Int>> = remember(items, labels) {
    items.mapIndexed { index, item ->
        GlasmioTabItem(
            key = index,
            label = labels[index],
            symbol = when (item.id) {
                "home" -> TabSymbol.House
                "explore" -> TabSymbol.Safari
                "notification" -> TabSymbol.RadioWaves
                "settings" -> TabSymbol.Gearshape
                else -> TabSymbol.Ellipsis
            },
            badge = when {
                !item.badge -> null
                item.badgeText.isNullOrBlank() -> GlasmioBarButtonItemBadge.indicatorBadge()
                else -> GlasmioBarButtonItemBadge.badgeWithString(item.badgeText)
            },
        )
    }
}

@Composable
private fun rememberTabItems(
    items: ImmutableList<NavigationItem>,
    currentPosition: Int,
    labels: List<String>,
): List<GlassTabItem<Int>> = remember(items, currentPosition, labels) {
    items.mapIndexed { index, item ->
        GlassTabItem(
            key = index,
            label = labels[index],
            icon = { active, tint, size -> MioTieTabIcon(item, active, tint, size) },
            contentDescription = labels[index],
            badgeText = if (item.badge) item.badgeText ?: "" else null,
        )
    }
}

/** 还原 MioTie 原有的 AnimatedImageVector tab 图标。 */
@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun MioTieTabIcon(
    item: NavigationItem,
    active: Boolean,
    tint: Color,
    size: Dp,
) {
    Icon(
        painter = rememberAnimatedVectorPainter(
            animatedImageVector = item.icon(),
            atEnd = active,
        ),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(size),
    )
}
