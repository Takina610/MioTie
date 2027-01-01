package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.glass.IosMenuItem
import com.huanchengfly.tieba.post.ui.glass.IosPopMenuButton
import com.huanchengfly.tieba.post.ui.glass.ToolbarMenuItem

private class ReplyPress {
    var position = Offset.Zero
    var moved = false
    var lastTap = 0L
}

@Composable
internal fun ReplyContextMenu(
    onClick: (() -> Unit)?,
    onCopy: (() -> Unit)?,
    onReply: (() -> Unit)?,
    onReport: (() -> Unit)?,
    onFavorite: (() -> Unit)? = null,
    collected: Boolean = false,
    onDelete: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val press = remember { ReplyPress() }
    val expanded = remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf<Offset?>(null) }
    val hasMenu = onCopy != null || onReply != null || onReport != null || onFavorite != null || onDelete != null
    Box(
        Modifier.pointerInput(press) {
            awaitEachGesture {
                val down = awaitFirstDown(false, PointerEventPass.Initial)
                press.position = down.position
                press.moved = false
                // A cancelled drag can end inside the same row. Never treat it as a reply tap.
                val limit = viewConfiguration.touchSlop * 0.75f
                do {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull()
                    if (change == null || change.id != down.id || change.isConsumed ||
                        (change.position - down.position).getDistance() > limit
                    ) {
                        press.moved = true
                        break
                    }
                } while (change.pressed)
            }
        }.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            enabled = hasMenu || onClick != null,
            onLongClick = if (!hasMenu) null else ({
                if (!press.moved) {
                    anchor = press.position
                    expanded.value = true
                }
            }),
            onClick = {
                val now = android.os.SystemClock.uptimeMillis()
                if (!press.moved && !expanded.value && now - press.lastTap >= 500L) {
                    press.lastTap = now
                    onClick?.invoke()
                }
            },
        )
    ) {
        content()
        anchor?.let { position ->
            val items = buildList {
                if (onCopy != null) add(ToolbarMenuItem(stringResource(R.string.menu_copy), "doc.on.doc", onClick = onCopy))
                if (onReply != null) add(ToolbarMenuItem(stringResource(R.string.btn_reply), "arrowshape.turn.up.left", onClick = onReply))
                if (onFavorite != null) add(ToolbarMenuItem(
                    stringResource(if (collected) R.string.title_collect_on else R.string.title_collect_floor),
                    if (collected) "bookmark.fill" else "bookmark", onClick = onFavorite
                ))
                if (onReport != null) add(ToolbarMenuItem(stringResource(R.string.title_report), "flag", onClick = onReport))
                if (onDelete != null) add(ToolbarMenuItem(stringResource(R.string.title_delete), "trash", true, onDelete))
            }
            Box(Modifier.offset { position.round() }) {
                IosPopMenuButton(
                    itemCount = items.size,
                    expandedState = expanded,
                    keepAnchorVisible = true,
                    anchor = { Spacer(Modifier.size(2.dp)) },
                ) { close ->
                    items.forEach { item ->
                        IosMenuItem(item.title, {
                            close()
                            item.onClick()
                        }, systemName = item.symbol, destructive = item.destructive)
                    }
                }
            }
        }
    }
}
