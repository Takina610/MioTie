package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.glass.*
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.appPreferences
import com.kyant.shapes.Capsule

@Composable
internal fun ThreadToolbar(
    forum: ImmutableHolder<SimpleForum>?,
    onBack: () -> Unit,
    onForumClick: () -> Unit,
    actions: List<ToolbarMenuItem>,
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(62.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val back = stringResource(R.string.button_back)
        SharedToolbarButton("back", back, onBack, group = "navigation") {
            SfIcon(SfSymbol.ChevronBack, back, mirrored = true)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (forum != null && forum.get { name }.isNotBlank()) {
                Row(
                    Modifier.debounceClickable(onClick = onForumClick).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(data = forum.get { avatar }, contentDescription = null, modifier = Modifier.size(28.dp))
                    Text(
                        stringResource(R.string.title_forum, forum.get { name }),
                        style = IosTypography.headline,
                        color = LocalGlassColors.current.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        ToolbarMenu("thread-more", actions)
    }
}

internal class ThreadDockScroll(private val threshold: Float, private val keepExpanded: Boolean) : NestedScrollConnection {
    var compact by mutableStateOf(false)
        private set
    private var distance = 0f
    private var dragging = false

    fun expand() {
        compact = false
        distance = 0f
        dragging = false
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (keepExpanded) return Offset.Zero
        if (source == NestedScrollSource.UserInput) dragging = true
        if (!dragging) return Offset.Zero
        distance = (distance + if (compact) consumed.y else -consumed.y).coerceAtLeast(0f)
        if (distance >= threshold || (compact && available.y > 0f)) {
            compact = !compact
            distance = 0f
            dragging = false
        }
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        dragging = false
        distance = 0f
        return Velocity.Zero
    }
}

@Composable
internal fun rememberThreadDockScroll(): ThreadDockScroll {
    val keepExpanded by rememberPreferenceAsState(
        key = booleanPreferencesKey("keepBottomBarExpanded"),
        defaultValue = LocalContext.current.appPreferences.keepBottomBarExpanded,
    )
    val threshold = with(LocalDensity.current) { 64.dp.toPx() }
    return remember(threshold, keepExpanded) { ThreadDockScroll(threshold, keepExpanded) }
}

@Composable
internal fun ThreadDock(
    compact: Boolean,
    canReply: Boolean,
    canCollect: Boolean,
    agreed: Boolean,
    agreeNum: Long,
    replyNum: Int,
    collectNum: Int,
    collected: Boolean,
    onReply: () -> Unit,
    onAgree: () -> Unit,
    onCollect: () -> Unit,
    onComments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalGlassColors.current
    val progress by animateFloatAsState(
        if (compact) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 400f), label = "threadDock",
    )
    val height = 44.dp - 6.dp * progress
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp).height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            if (canReply) {
                val label = stringResource(R.string.tip_reply_thread)
                GlassSurface(
                    shape = Capsule(),
                    modifier = Modifier.width(maxWidth - (maxWidth - height) * progress).height(height),
                    onClick = onReply,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp - 6.dp * progress),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SfIcon("square.and.pencil", label, size = 20.dp - 2.dp * progress, tint = colors.content)
                        if (progress < 0.8f) {
                            Text(
                                label, style = IosTypography.subheadline, color = colors.secondaryContent,
                                maxLines = 1, softWrap = false,
                                modifier = Modifier.padding(start = 8.dp).graphicsLayer {
                                    alpha = (1f - progress * 2f).coerceAtLeast(0f)
                                },
                            )
                        }
                    }
                }
            }
        }
        GlassSurface(shape = Capsule(), modifier = Modifier.height(height)) {
            val width = 42.dp - 7.dp * progress
            val iconSize = 18.dp - progress.dp
            Row(Modifier.padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                DockAction(
                    if (agreed) "heart.fill" else "heart", stringResource(R.string.title_agree),
                    agreeNum, compact, width, iconSize, onAgree, agreed,
                )
                DockAction(
                    "bubble.left", stringResource(R.string.desc_comment),
                    replyNum.toLong(), compact, width, iconSize, onComments,
                )
                if (canCollect) {
                    DockAction(
                        if (collected) "star.fill" else "star",
                        stringResource(if (collected) R.string.title_collect_on else R.string.title_meme_collect),
                        collectNum.toLong(), compact, width, iconSize, onCollect, collected,
                    )
                }
            }
        }
    }
}

@Composable
private fun DockAction(
    symbol: String,
    label: String,
    count: Long,
    compact: Boolean,
    width: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    active: Boolean? = null,
) {
    val colors = LocalGlassColors.current
    val tint = if (active == true) colors.accent else colors.content
    Column(
        Modifier.width(width).fillMaxHeight()
            .semantics { if (active != null) selected = active }
            .debounceClickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        SfIcon(symbol, label, size = iconSize, tint = tint)
        if (!compact) {
            Text(
                count.coerceAtLeast(0L).getShortNumString(), color = tint,
                style = IosTypography.caption, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1,
            )
        }
    }
}
