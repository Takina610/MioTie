package com.huanchengfly.tieba.post.ui.page.forum

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.frsPage.ForumInfo
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.glass.FloatingHeaderLayout
import com.huanchengfly.tieba.post.ui.glass.GlassIconButton
import com.huanchengfly.tieba.post.ui.glass.IosMenuItem
import com.huanchengfly.tieba.post.ui.glass.IosPopMenuButton
import com.huanchengfly.tieba.post.ui.glass.LocalGlassBackdrop
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.MioGlassHost
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.glass.recordBackdropSource
import com.huanchengfly.tieba.post.ui.glass.rememberRecordedBackdrop
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumRuleDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumSearchPostPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.TiebaUtil
import java.text.NumberFormat

@Composable
internal fun ForumHomeLayout(
    forum: ForumInfo,
    header: ForumHomeScroll,
    listState: LazyListState,
    background: Color,
    onFollowOrSign: () -> Unit,
    onSendToDesktop: () -> Unit,
    onUnfollow: () -> Unit,
    filters: @Composable () -> Unit,
    threads: @Composable () -> Unit,
) {
    val navigator = LocalNavigator.current
    val forumId = forum.id
    val openInfo = { navigator.navigate(ForumDetailPageDestination(forumId)) }
    val context = LocalContext.current
    val account = LocalAccount.current
    val signed = forum.sign_in_info?.user_info?.takeIf { forum.is_like == 1 && it.is_sign_in == 1 }
    val colors = LocalGlassColors.current
    val dark = ExtendedTheme.colors.isNightMode
    val page = if (dark) Color.Black else background
    val name = forum.name
    val title = stringResource(R.string.title_forum, name)
    val link = "https://tieba.baidu.com/f?kw=" + Uri.encode(name)
    val search = { navigator.navigate(ForumSearchPostPageDestination(forumName = name, forumId = forumId)) }
    val share = { TiebaUtil.shareText(context, link, title) }
    val copy = { TiebaUtil.copyText(context, link) }
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val toolbar = inset + 62.dp
    val avatar = forum.avatar
    val stats = remember(forum) {
        val format = NumberFormat.getIntegerInstance()
        format.format(forum.member_num) + " " + context.getString(R.string.text_stat_follow) +
            " · " + format.format(forum.thread_num) + " " + context.getString(R.string.text_stat_threads)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(page)) {
        val width = maxWidth
        val profileHeight = toolbar + 216.dp
        val coverHeight = if (avatar.isBlank()) profileHeight else
            minOf(width * 1.2f, maxHeight * 0.64f).coerceAtLeast(profileHeight + 32.dp)
        val density = LocalDensity.current
        SideEffect {
            with(density) {
                header.updateRanges((coverHeight - profileHeight).toPx(), (profileHeight - toolbar).toPx())
            }
        }
        val cover = (1f - header.position).coerceIn(0f, 1f)
        val collapse = (header.position - 1f).coerceIn(0f, 1f)
        val compact = (collapse / 0.64f).coerceAtMost(1f)
        val actions = ((1f - collapse) / 0.36f).coerceAtMost(1f)
        val height = profileHeight + (coverHeight - profileHeight) * cover -
            (profileHeight - toolbar) * collapse
        FloatingHeaderLayout(page, listState, toolbar = {
            val buttonColor = lerp(
                if (dark) Color(0xFF222225) else colors.elevatedBackground,
                Color.Black.copy(alpha = 0.4f), cover
            )
            val ink = lerp(colors.content, Color.White, cover)
            val drag = rememberScrollableState { 0f }
            Column(Modifier.fillMaxWidth().nestedScroll(header).scrollable(drag, Orientation.Vertical)) {
                Box(Modifier.fillMaxWidth().height(height)) {
                    val hero = rememberRecordedBackdrop()
                    val backdrop = if (cover > 0f) hero else LocalGlassBackdrop.current
                    Box(Modifier.matchParentSize().then(
                        if (cover > 0f) Modifier.recordBackdropSource(hero) else Modifier
                    )) {
                        if (compact < 1f) {
                            val diameter = 100.dp * (1f - compact * (0.55f + 0.45f * compact))
                            val imageWidth = diameter + (width - diameter) * cover
                            val imageTop = (profileHeight - 260.dp) * (1f - cover) *
                                (1f - 2f * compact).coerceAtLeast(0f)
                            val imageHeight = if (compact > 0f) {
                                maxOf(diameter, height - 160.dp - imageTop)
                            } else diameter + (coverHeight - diameter) * cover
                            val sourceSize = maxOf(width, coverHeight)
                            val shape = if (compact > 0f) suctionShape(compact)
                                else RoundedCornerShape(percent = (50 * (1f - cover)).toInt())
                            Box(
                                Modifier.align(Alignment.TopCenter).offset(y = imageTop)
                                    .size(imageWidth, imageHeight).clip(shape)
                                    .then(if (compact > 0f) Modifier.suctionFade(compact) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Avatar(
                                    data = avatar,
                                    contentDescription = null,
                                    modifier = Modifier.requiredSize(sourceSize)
                                        .scale(maxOf(imageWidth, imageHeight) / sourceSize),
                                    shape = RoundedCornerShape(0.dp),
                                )
                            }
                            if (cover > 0f) {
                                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                                    listOf(Color.Black.copy(0.3f * cover), Color.Transparent, Color.Black.copy(0.52f * cover))
                                )))
                            }
                        }
                    }
                    if (actions > 0f) Row(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .requiredHeight(78.dp)
                            .graphicsLayer { translationY = 39.dp.toPx() * (1f - actions) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        ProfileAction("magnifyingglass", stringResource(R.string.title_search), buttonColor, ink, actions, onClick = search)
                        val action = when {
                            forum.is_like != 1 -> stringResource(R.string.button_follow)
                            signed != null -> stringResource(R.string.button_signed_in, signed.cont_sign_num)
                            else -> stringResource(R.string.button_sign_in)
                        }
                        ProfileAction(
                            if (forum.is_like == 1) "checkmark.circle.fill" else "plus",
                            action, buttonColor, ink, actions, enabled = signed == null
                        ) {
                            if (account == null) context.toastShort(R.string.title_not_logged_in)
                            else onFollowOrSign()
                        }
                        ProfileAction("square.and.arrow.up", stringResource(R.string.title_share), buttonColor, ink, actions, onClick = share)
                        ProfileAction("book.closed.fill", stringResource(R.string.desc_forum_rule), buttonColor, ink, actions) {
                            navigator.navigate(ForumRuleDetailPageDestination(forumId))
                        }
                    }
                    val titleTop = maxOf(inset + 8.dp, height - 148.dp)
                    Column(
                        Modifier.fillMaxWidth().offset(y = titleTop)
                            .padding(horizontal = 20.dp + 42.dp * compact),
                        horizontalAlignment = BiasAlignment.Horizontal(-cover),
                    ) {
                        Text(title, Modifier.clickable(onClick = openInfo), color = ink,
                            fontWeight = FontWeight.SemiBold, fontSize = (20 + cover * 5 - compact * 2).sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stats, color = lerp(colors.secondaryContent, Color.White.copy(0.85f), cover),
                            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
                        MioGlassHost {
                            Row(
                                Modifier.fillMaxWidth().padding(top = inset + 6.dp, start = 10.dp, end = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                GlassIconButton(onClick = { navigator.navigateUp() }, modifier = Modifier.size(46.dp)) {
                                    SfIcon("chevron.left", stringResource(R.string.button_back), mirrored = true, size = 20.dp)
                                }
                                if (actions == 0f) {
                                    GlassIconButton(onClick = search, modifier = Modifier.size(46.dp)) {
                                        SfIcon("magnifyingglass", stringResource(R.string.title_search), size = 21.dp)
                                    }
                                } else {
                                    IosPopMenuButton(itemCount = if (forum.is_like == 1) 5 else 4, anchor = { open ->
                                        GlassIconButton(onClick = open, modifier = Modifier.size(46.dp)) {
                                            SfIcon("ellipsis", stringResource(R.string.btn_more), size = 21.dp)
                                        }
                                    }) { close ->
                                        IosMenuItem(stringResource(R.string.title_forum_info), { close(); openInfo() }, systemName = "info.circle")
                                        IosMenuItem(stringResource(R.string.title_send_to_desktop), { close(); onSendToDesktop() }, systemName = "plus.circle")
                                        IosMenuItem(stringResource(R.string.title_copy_link), { close(); copy() }, systemName = "square.on.square")
                                        IosMenuItem(stringResource(R.string.title_share), { close(); share() }, systemName = "square.and.arrow.up")
                                        if (forum.is_like == 1) {
                                            IosMenuItem(stringResource(R.string.title_unfollow), { close(); onUnfollow() })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }) {
            // Use the same frame as the avatar, before the measured toolbar inset arrives.
            val insetTop = height.coerceAtMost(this@BoxWithConstraints.maxHeight)
            val filterHeight = 46.dp
            CompositionLocalProvider(LocalFloatingHeaderInset provides insetTop + filterHeight + 12.dp) {
                threads()
            }
            // One filter strip follows vertical scrolling but stays outside the horizontal pager.
            Box(Modifier.fillMaxWidth().offset {
                // firstVisibleItemIndex excludes items in the top content padding.
                // A short pinned post can enter that padding while the filters are still visible.
                val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                val hidden = -filterHeight.roundToPx()
                val top = (insetTop + 6.dp).roundToPx()
                val y = when {
                    first == null -> top
                    first.index == 0 -> (top + first.offset).coerceAtLeast(hidden)
                    else -> hidden
                }
                IntOffset(0, y)
            }.nestedScroll(header).scrollable(listState, Orientation.Vertical, reverseDirection = true)) {
                filters()
            }
        }
    }
}

// Interpolate the upper arc into a neck attached to the top edge.
// The two bottom quadrants stay circular throughout the pull.
private fun suctionShape(progress: Float) = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val r = w / 2f
    val cy = h - r
    val t = (progress * 2f).coerceAtMost(1f)
    val x = w * (0.1464f + 0.1736f * t)
    val y = cy * (0.2929f - 0.2329f * t)
    val dx = 0.0905f * w * (1f - t)
    val dy = cy * (0.181f - 0.121f * t)
    val top = w * (0.362f + 0.03f * t)
    moveTo(r, 0f)
    cubicTo(top, 0f, x + dx, y - dy, x, y)
    cubicTo(x - dx, y + dy, 0f, cy * (0.724f - 0.18f * t), 0f, cy)
    cubicTo(0f, cy + r * 0.5523f, w * 0.22385f, h, r, h)
    cubicTo(w * 0.77615f, h, w, cy + r * 0.5523f, w, cy)
    cubicTo(w, cy * (0.724f - 0.18f * t), w - x + dx, y + dy, w - x, y)
    cubicTo(w - x - dx, y - dy, w - top, 0f, r, 0f)
    close()
}

private fun Modifier.suctionFade(progress: Float) = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
    alpha = 1f - progress * progress
}.drawWithContent {
    drawContent()
    val neck = (progress * 2f).coerceAtMost(1f)
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 1f - neck), Color.Black),
            endY = (size.height * 0.45f).coerceAtLeast(1f),
        ),
        blendMode = BlendMode.DstIn,
    )
}.blur(6.dp * progress)

@Composable
private fun RowScope.ProfileAction(
    icon: String,
    label: String,
    background: Color,
    ink: Color,
    progress: Float,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val contentScale = ((progress - 0.16f) / 0.84f).coerceIn(0f, 1f)
    Box(
        Modifier.weight(1f).height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.fillMaxWidth().height(56.dp * progress)
            .clip(RoundedCornerShape(17.dp * progress))
            .background(background.copy(alpha = background.alpha * (progress * 2f).coerceAtMost(1f)))
            .clickable(enabled = enabled && contentScale > 0f, onClick = onClick))
        Column(
            Modifier.height(56.dp).graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                scaleX = contentScale
                scaleY = contentScale
                alpha = contentScale
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            SfIcon(icon, null, tint = ink, size = 21.dp)
            Text(label, fontSize = 12.sp, color = ink, maxLines = 1)
        }
    }
}
