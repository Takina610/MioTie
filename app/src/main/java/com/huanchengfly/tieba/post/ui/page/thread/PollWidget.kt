package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.api.models.protos.PollInfo
import com.huanchengfly.tieba.post.ui.glass.*
import com.huanchengfly.tieba.post.ui.page.main.explore.FeedSpinner
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// The submit response contains only a status. Reflect the accepted vote until the next refresh.
internal fun PollInfo.withVote(ids: String): PollInfo {
    if (is_polled == 1) return this
    val chosen = ids.split(',').mapNotNull { it.toIntOrNull() }.toSet()
    return copy(
        is_polled = 1, polled_value = ids,
        total_num = total_num + 1, total_poll = total_poll + chosen.size,
        options = options.map { if (it.id in chosen) it.copy(num = it.num + 1) else it }
    )
}

internal fun pollFraction(count: Long, total: Long): Float =
    if (total <= 0L) 0f else (count.toFloat() / total).coerceIn(0f, 1f)

@Composable
internal fun PollWidget(
    pollInfo: PollInfo,
    submitting: Boolean,
    onPollSubmit: (Set<Int>) -> Unit,
) {
    val colors = LocalGlassColors.current
    val multi = pollInfo.is_multi == 1
    val voted = pollInfo.is_polled == 1
    val loggedIn = LocalAccount.current != null
    val deadline = pollInfo.end_time * 1000L
    val expired by produceState(deadline > 0 && deadline <= System.currentTimeMillis(), deadline) {
        value = deadline > 0 && deadline <= System.currentTimeMillis()
        if (deadline > 0 && !value) {
            delay((deadline - System.currentTimeMillis()).coerceAtLeast(0L))
            value = true
        }
    }
    val closed = expired || pollInfo.status != 0
    val showResults = voted || closed || !loggedIn
    var selected by remember(pollInfo) { mutableStateOf(emptySet<Int>()) }
    val submitted = remember(pollInfo.polled_value) {
        pollInfo.polled_value.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .background(colors.elevatedBackground, RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SfIcon("chart.bar.fill", null, tint = colors.accent, size = 20.dp)
            Text(pollInfo.title.ifBlank { "投票" }, Modifier.weight(1f),
                color = colors.content, style = IosTypography.headline)
            Text(if (multi) "多选" else "单选",
                Modifier.background(colors.accent.copy(alpha = 0.12f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                color = colors.accent, style = IosTypography.caption)
        }
        if (pollInfo.tips.isNotBlank()) {
            Text(pollInfo.tips, color = colors.secondaryContent, style = IosTypography.subheadline)
        }
        pollInfo.options.forEach { option ->
            key(option.id) {
                val checked = option.id in (if (voted) submitted else selected)
                val ratio = pollFraction(option.num, pollInfo.total_poll)
                val progress by animateFloatAsState(if (showResults) ratio else 0f, tween(350), label = "votes")
                val ink = if (checked) colors.accent else colors.content
                val action = when {
                    showResults -> Modifier
                    multi -> Modifier.toggleable(checked, enabled = !submitting, role = Role.Checkbox) {
                        selected = if (it) selected + option.id else selected - option.id
                    }
                    else -> Modifier.selectable(checked, enabled = !submitting, role = Role.RadioButton) {
                        selected = setOf(option.id)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 46.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (checked) colors.accent.copy(0.11f) else colors.content.copy(0.055f))
                        .drawBehind {
                            if (progress > 0f) drawRect(
                                colors.accent.copy(if (checked) 0.24f else 0.13f),
                                size = size.copy(width = size.width * progress)
                            )
                        }.then(action).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (!showResults || checked) {
                        SfIcon(if (checked) "checkmark.circle.fill" else "circle", null,
                            tint = if (checked) colors.accent else colors.tertiaryContent, size = 20.dp)
                    }
                    Text(option.text, Modifier.weight(1f), color = ink, style = IosTypography.body)
                    if (showResults) {
                        Text("${option.num} 票", color = colors.secondaryContent, style = IosTypography.caption)
                        Text("${(ratio * 100).roundToInt()}%", color = ink,
                            fontWeight = FontWeight.SemiBold, style = IosTypography.subheadline)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${pollInfo.total_num} 人参与", Modifier.weight(1f),
                style = IosTypography.subheadline, color = colors.secondaryContent)
            if (showResults) {
                Text(when {
                    closed -> "投票已截止"
                    voted -> "已参与投票"
                    else -> "登录后可投票"
                }, color = if (voted && !closed) colors.accent else colors.secondaryContent,
                    style = IosTypography.subheadline)
            } else {
                GlassButton(
                    enabled = selected.isNotEmpty() && !submitting,
                    emphasis = GlassEmphasis.Prominent, height = 36.dp,
                    onClick = { if (deadline <= 0 || System.currentTimeMillis() < deadline) onPollSubmit(selected) }
                ) {
                    if (submitting) FeedSpinner(18.dp)
                    else Text(
                        "投票",
                        style = IosTypography.subheadline,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            selected.isEmpty() -> colors.secondaryContent
                            colors.accent.luminance() > 0.18f -> Color.Black
                            else -> Color.White
                        }
                    )
                }
            }
        }
    }
}
