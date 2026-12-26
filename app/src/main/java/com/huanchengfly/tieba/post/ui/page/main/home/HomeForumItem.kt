package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.glass.IosMenuItem
import com.huanchengfly.tieba.post.ui.glass.IosPopMenuButton
import com.huanchengfly.tieba.post.ui.glass.IosTypography
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule

@Composable
internal fun IosSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
) {
    val colors = LocalGlassColors.current
    Row(
        modifier = modifier.padding(start = 2.dp, top = 20.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = text,
            style = IosTypography.title2,
            color = colors.content,
            maxLines = 1,
        )
        if (count != null) {
            Text(text = count.toString(), style = IosTypography.body, color = colors.secondaryContent)
        }
    }
}

/**
 * 贴吧等级配色：1-3 绿牌、4-9 蓝牌、10-15 黄牌、16 以上红牌。
 * 与贴吧客户端一致，等级一眼可辨。
 */
internal fun tiebaLevelColor(level: Int): Color = when {
    level <= 3 -> Color(0xFF57C22D)
    level <= 9 -> Color(0xFF2F8FFF)
    level <= 15 -> Color(0xFFF2A31B)
    else -> Color(0xFFF0493E)
}

/**
 * 等级胶囊：底色取等级配色的淡化版，文字用同一色，深浅主题下都保持可读。
 * 已签到的勾选不放进胶囊，避免与等级数字挤在一起。
 */
@Composable
private fun LevelPill(
    levelId: String,
    modifier: Modifier = Modifier,
) {
    val level = levelId.toIntOrNull() ?: 0
    val color = tiebaLevelColor(level)
    Box(
        modifier = modifier
            .clip(Capsule())
            .background(color.copy(alpha = 0.18f))
            .heightIn(min = 16.dp)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Lv.$levelId",
            style = IosTypography.caption.copy(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
            ),
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun ForumLabel(item: HomeUiState.Forum, compact: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalGlassColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.forumName,
                style = IosTypography.headline,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (item.isSign) {
                Spacer(Modifier.width(5.dp))
                SfIcon(
                    systemName = "checkmark.circle.fill",
                    contentDescription = stringResource(R.string.tip_signed),
                    size = 15.dp,
                    tint = colors.accent,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
        ) {
            val heat = item.hotNum.getShortNumString()
            val heatLabel = stringResource(R.string.hot_num, heat)
            if (compact) {
                SfIcon(
                    systemName = "flame.fill",
                    contentDescription = heatLabel,
                    size = 11.dp,
                    tint = colors.secondaryContent,
                )
            }
            Text(
                text = if (compact) heat else heatLabel,
                style = IosTypography.caption,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            LevelPill(levelId = item.levelId)
        }
    }
}

@Composable
internal fun ForumItem(
    item: HomeUiState.Forum,
    listSingle: Boolean,
    first: Boolean,
    last: Boolean,
    isTopForum: Boolean,
    onClick: (HomeUiState.Forum) -> Unit,
    onUnfollow: (HomeUiState.Forum) -> Unit,
    onAddTopForum: (HomeUiState.Forum) -> Unit,
    onDeleteTopForum: (HomeUiState.Forum) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalGlassColors.current
    val top = if (first) 22.dp else 0.dp
    val bottom = if (last) 22.dp else 0.dp
    IosPopMenuButton(
        itemCount = 3,
        keepAnchorVisible = true,
        modifier = Modifier.padding(bottom = if (listSingle) 0.dp else 10.dp),
        anchor = { openMenu ->
            val action = Modifier.combinedClickable(
                onClick = { onClick(item) },
                onLongClick = openMenu,
            )
            val shape = if (listSingle) {
                RoundedCornerShape(top, top, bottom, bottom)
            } else {
                ContinuousRoundedRectangle(18.dp)
            }
            Column(
                Modifier.fillMaxWidth()
                    .clip(shape)
                    .background(colors.elevatedBackground)
                    .then(action)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(
                        horizontal = if (listSingle) 14.dp else 10.dp,
                        vertical = 10.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (listSingle) 12.dp else 8.dp),
                ) {
                    Avatar(item.avatar, 48.dp, null, shape = ContinuousRoundedRectangle(12.dp))
                    ForumLabel(item, compact = !listSingle, modifier = Modifier.weight(1f))
                    if (listSingle) {
                        SfIcon(
                            systemName = "chevron.forward",
                            contentDescription = null,
                            size = 14.dp,
                            tint = colors.tertiaryContent,
                            weight = FontWeight.SemiBold,
                        )
                    }
                }
                if (listSingle && !last) {
                    HorizontalDivider(Modifier.padding(start = 74.dp), Dp.Hairline, colors.separator)
                }
            }
        },
    ) { close ->
        IosMenuItem(
            title = stringResource(if (isTopForum) R.string.menu_top_del else R.string.menu_top),
            systemName = if (isTopForum) "arrow.down.circle.fill" else "arrow.up.circle.fill",
            onClick = {
                close()
                if (isTopForum) onDeleteTopForum(item) else onAddTopForum(item)
            },
        )
        IosMenuItem(
            title = stringResource(R.string.title_copy_forum_name),
            systemName = "square.on.square",
            onClick = {
                close()
                TiebaUtil.copyText(context, item.forumName)
            },
        )
        IosMenuItem(
            title = stringResource(R.string.button_unfollow),
            systemName = "minus.circle.fill",
            onClick = {
                close()
                onUnfollow(item)
            },
        )
    }
}
