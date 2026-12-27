package com.huanchengfly.tieba.post.ui.page.main.explore.personalized

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.personalized.DislikeReason
import com.huanchengfly.tieba.post.api.models.protos.personalized.ThreadPersonalized
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.ui.glass.IosMenuItem
import com.huanchengfly.tieba.post.ui.glass.IosPopMenuButton
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.SfIcon
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Composable
fun Dislike(
    personalized: ImmutableHolder<ThreadPersonalized>,
    onDislike: (clickTime: Long, reasons: ImmutableList<ImmutableHolder<DislikeReason>>) -> Unit,
) {
    val reasons = remember(personalized) { personalized.getImmutableList { dislikeResource } }
    val colors = LocalGlassColors.current
    IosPopMenuButton(
        itemCount = reasons.size + 1,
        anchor = { open ->
            Box(
                Modifier.size(36.dp).clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = open,
                ),
                contentAlignment = Alignment.Center,
            ) {
                SfIcon("ellipsis", stringResource(R.string.btn_more), size = 19.dp, tint = colors.secondaryContent)
            }
        },
    ) { close ->
        val clickTime = remember(personalized) { System.currentTimeMillis() }
        IosMenuItem(
            title = stringResource(R.string.button_submit_dislike),
            systemName = "minus.circle.fill",
            onClick = {
                close()
                onDislike(clickTime, persistentListOf())
            },
        )
        reasons.forEach { reason ->
            IosMenuItem(
                title = reason.get { dislikeReason },
                onClick = {
                    close()
                    onDislike(clickTime, persistentListOf(reason))
                },
            )
        }
    }
}
