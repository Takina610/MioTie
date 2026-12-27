package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.layout.*
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.ui.glass.*
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.kyant.shapes.Capsule

internal val ThreadToolbarHeight = 62.dp

@Composable
internal fun ThreadToolbar(
    forum: ImmutableHolder<SimpleForum>?,
    onBack: () -> Unit,
    onForumClick: () -> Unit,
    actions: List<ToolbarMenuItem>,
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(ThreadToolbarHeight).padding(horizontal = 16.dp),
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
        if (actions.isNotEmpty()) ToolbarMenu("thread-more", actions)
    }
}

@Composable
internal fun ThreadDock(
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
    val height = 44.dp
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp).height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (canReply) {
                val label = stringResource(R.string.tip_reply_thread)
                GlassSurface(
                    shape = Capsule(),
                    modifier = Modifier.fillMaxWidth().height(height)
                        .debounceClickable(indication = null, role = Role.Button, onClick = onReply),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SfIcon("square.and.pencil", label, size = 20.dp, tint = colors.content)
                        Text(
                            label, style = IosTypography.subheadline, color = colors.secondaryContent,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
        GlassSurface(shape = Capsule(), modifier = Modifier.height(height)) {
            Row(Modifier.padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                DockAction(
                    if (agreed) "heart.fill" else "heart", stringResource(R.string.title_agree),
                    agreeNum, onAgree, agreed,
                )
                DockAction(
                    "bubble.left", stringResource(R.string.desc_comment),
                    replyNum.toLong(), onComments,
                )
                if (canCollect) {
                    DockAction(
                        if (collected) "star.fill" else "star",
                        stringResource(if (collected) R.string.title_collect_on else R.string.title_meme_collect),
                        collectNum.toLong(), onCollect, collected,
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
    onClick: () -> Unit,
    active: Boolean? = null,
) {
    val colors = LocalGlassColors.current
    val tint = if (active == true) colors.accent else colors.content
    Column(
        Modifier.width(42.dp).fillMaxHeight()
            .semantics { if (active != null) selected = active }
            .debounceClickable(indication = null, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        SfIcon(symbol, label, size = 18.dp, tint = tint)
        Text(
            count.coerceAtLeast(0L).getShortNumString(), color = tint,
            style = IosTypography.caption, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1,
        )
    }
}
