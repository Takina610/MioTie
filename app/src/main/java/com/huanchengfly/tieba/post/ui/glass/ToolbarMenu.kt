package com.huanchengfly.tieba.post.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import io.github.neoruaa.glasmio.glass.rememberGlasmioMenuAnchorState
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem

internal class ToolbarMenuItem(
    val title: String,
    val symbol: String,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
internal fun ToolbarMenu(key: String, items: List<ToolbarMenuItem>) {
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.btn_more)
    if (!supportsGlasmio) {
        Box {
            IconButton(onClick = { expanded = true }) { Icon(Icons.Rounded.MoreHoriz, label) }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                items.forEach { item ->
                    DropdownMenuItem(onClick = { expanded = false; item.onClick() }) { Text(item.title) }
                }
            }
        }
        return
    }
    val anchor = rememberGlasmioMenuAnchorState()
    SharedToolbarButton(key, label, onClick = { expanded = true }, menuAnchor = anchor) {
        SfIcon("ellipsis", null)
    }
    GlasmioMenu(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        itemCount = items.size,
        menuAnchorState = anchor,
        externalAnchorBounds = anchor.liveBounds,
        anchor = {},
    ) { backdrop, close ->
        items.forEach { item ->
            GlasmioMenuItem(
                title = item.title,
                systemName = item.symbol,
                destructive = item.destructive,
                backdrop = backdrop,
                onClick = { close(); item.onClick() },
            )
        }
    }
}
