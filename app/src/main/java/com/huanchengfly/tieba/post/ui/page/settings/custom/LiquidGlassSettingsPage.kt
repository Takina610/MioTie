package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.glass.GlassSlider
import com.huanchengfly.tieba.post.ui.glass.IosGroupedList
import com.huanchengfly.tieba.post.ui.glass.LocalGlassAppearance
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.glass.LocalGlassSettings
import com.huanchengfly.tieba.post.ui.page.settings.IosSettingsScaffold
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import io.github.neoruaa.glasmio.core.DefaultGlassDiffusion
import io.github.neoruaa.glasmio.core.normalizeGlassDiffusion
import kotlin.math.abs

@Destination
@Composable
fun LiquidGlassSettingsPage(navigator: DestinationsNavigator) {
    val settings = LocalGlassSettings.current
    val appearance = LocalGlassAppearance.current
    val supported = settings.supported
    // Keep transient edits on this page. Only a completed gesture writes to DataStore.
    var draft by remember(appearance.glassDiffusion) { mutableFloatStateOf(appearance.glassDiffusion) }
    val requirement = stringResource(R.string.glass_requires_shader)
    CompositionLocalProvider(LocalGlassAppearance provides appearance.copy(glassDiffusion = draft)) {
        IosSettingsScaffold(
            title = stringResource(R.string.title_liquid_glass),
            onNavigateBack = { navigator.navigateUp() },
        ) {
            item { LiquidGlassPreview() }
            item {
                IosGroupedList(Modifier.padding(top = 10.dp)) {
                    DiffusionSlider(
                        value = draft,
                        enabled = appearance.usesRefraction,
                        onChange = { draft = it },
                        onCommit = {
                            draft = it
                            settings.diffusion = it
                        },
                    )
                }
            }
            item {
                IosGroupedList(Modifier.padding(top = 10.dp)) {
                    SwitchSettingRow(
                        systemName = "square.on.square",
                        title = stringResource(R.string.title_liquid_glass),
                        summary = if (supported) stringResource(R.string.summary_liquid_glass) else requirement,
                        checked = appearance.liquidGlassEnabled,
                        enabled = supported && !appearance.reduceTransparency,
                        onCheckedChange = { settings.liquidEnabled = it },
                    )
                    SwitchSettingRow(
                        systemName = "sun.max.fill",
                        title = stringResource(R.string.glass_hdr_effects),
                        summary = if (supported) null else requirement,
                        checked = supported && settings.hdrEnabled,
                        enabled = appearance.usesRefraction,
                        onCheckedChange = { settings.hdrEnabled = it },
                    )
                    SwitchSettingRow(
                        systemName = "circle.lefthalf.filled",
                        title = stringResource(R.string.title_reduce_transparency),
                        summary = stringResource(
                            if (supported) R.string.summary_reduce_transparency else R.string.glass_legacy_opaque
                        ),
                        checked = appearance.reduceTransparency,
                        enabled = supported,
                        onCheckedChange = { settings.reduceTransparency = it },
                    )
                }
            }
        }
    }
}

private fun snapDiffusion(value: Float): Float {
    val normalized = normalizeGlassDiffusion(value)
    return if (abs(normalized - DefaultGlassDiffusion) < 0.02f) DefaultGlassDiffusion else normalized
}

@Composable
private fun DiffusionSlider(
    value: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
) {
    val label = stringResource(R.string.glass_diffusion)
    val marker = LocalGlassColors.current.tertiaryContent
    Row(
        modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        DiffusionEndpoint(false, enabled) { onCommit(0f) }
        GlassSlider(
            value = value,
            enabled = enabled,
            onValueChange = { onChange(snapDiffusion(it)) },
            onValueChangeFinished = { onCommit(snapDiffusion(it)) },
            modifier = Modifier.weight(1f).height(52.dp)
                .semantics { contentDescription = label }
                .drawBehind {
                    val inset = 18.5.dp.toPx()
                    val y = center.y + 9.dp.toPx()
                    for (x in listOf(inset, center.x, size.width - inset)) {
                        drawCircle(marker, 1.5.dp.toPx(), Offset(x, y))
                    }
                },
        )
        DiffusionEndpoint(true, enabled) { onCommit(1f) }
    }
}

@Composable
private fun DiffusionEndpoint(filled: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val label = stringResource(if (filled) R.string.glass_tinted else R.string.glass_clear)
    Box(
        Modifier.size(44.dp).alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { GlassDiffusionIcon(filled) }
}

@Composable
internal fun GlassDiffusionIcon(filled: Boolean) {
    val tint = LocalGlassColors.current.accent
    Canvas(Modifier.size(24.dp)) {
        val stroke = Stroke(1.6.dp.toPx())
        drawRoundRect(
            tint, Offset(1.5.dp.toPx(), 3.5.dp.toPx()), Size(21.dp.toPx(), 17.dp.toPx()),
            CornerRadius(4.dp.toPx()), style = stroke,
        )
        drawRoundRect(
            tint, Offset(5.dp.toPx(), 9.dp.toPx()), Size(14.dp.toPx(), 6.dp.toPx()),
            CornerRadius(3.dp.toPx()), style = if (filled) androidx.compose.ui.graphics.drawscope.Fill else stroke,
        )
    }
}
