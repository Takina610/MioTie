package com.huanchengfly.tieba.post.ui.glass

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioPickerComponent
import io.github.neoruaa.glasmio.ui.GlasmioPickerView
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import kotlin.math.abs

private val IosWheelItemHeight = 36.dp
private val IosWheelHeight = 180.dp
private val IosWheelColumnWidth = 72.dp

/** 时、分双滚轮共用选择条，点击完成后才写入设置。 */
@Composable
fun IosTimePickerSheet(
    visible: Boolean,
    title: String,
    initialTime: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val (initialHour, initialMinute) = parseTime(initialTime)
    if (supportsGlasmio) {
        var hour by remember(visible) { mutableIntStateOf(initialHour) }
        var minute by remember(visible) { mutableIntStateOf(initialMinute) }
        val hours = remember { List(24) { "%02d".format(it) } }
        val minutes = remember { List(60) { "%02d".format(it) } }
        GlasmioBottomSheet(
            onDismissRequest = onDismiss,
            visible = visible,
            title = title,
            fitContent = true,
        ) {
            TimePickerContent(title, hour, minute, confirmLabel, onConfirm, onDismiss) {
                GlasmioPickerView(
                    components = listOf(
                        GlasmioPickerComponent(hours, hour),
                        GlasmioPickerComponent(minutes, minute),
                    ),
                    onSelectedRowChange = { column, row ->
                        if (column == 0) hour = row else minute = row
                    },
                    modifier = Modifier.fillMaxWidth(),
                    rowHeight = IosWheelItemHeight,
                    visibleRowCount = 5,
                )
            }
        }
        return
    }
    if (!visible) return
    val hourState = rememberLazyListState(initialFirstVisibleItemIndex = initialHour)
    val minuteState = rememberLazyListState(initialFirstVisibleItemIndex = initialMinute)
    val colors = LocalGlassColors.current
    val density = LocalDensity.current
    val itemHeightPx = with(density) { IosWheelItemHeight.roundToPx() }
    val hour by remember(hourState, itemHeightPx) {
        derivedStateOf { hourState.currentIndex(itemHeightPx, 24) }
    }
    val minute by remember(minuteState, itemHeightPx) {
        derivedStateOf { minuteState.currentIndex(itemHeightPx, 60) }
    }

    IosBottomSheet(onDismissRequest = onDismiss) {
        TimePickerContent(title, hour, minute, confirmLabel, onConfirm, onDismiss) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(IosWheelHeight),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.62f)
                        .height(IosWheelItemHeight)
                        .background(
                            colors.segmentedControlBackground,
                            ContinuousRoundedRectangle(10.dp),
                        )
                )
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IosWheelColumn(state = hourState, count = 24, itemHeightPx = itemHeightPx)
                    Text(
                        ":",
                        style = IosTypography.headline,
                        color = colors.content,
                    )
                    IosWheelColumn(state = minuteState, count = 60, itemHeightPx = itemHeightPx)
                }
            }
        }
    }
}

@Composable
private fun TimePickerContent(
    title: String,
    hour: Int,
    minute: Int,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    wheels: @Composable () -> Unit,
) {
    val colors = LocalGlassColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(44.dp)) {
            Text(
                title,
                style = IosTypography.headline,
                color = colors.content,
                modifier = Modifier.align(Alignment.Center),
            )
            IosSheetCloseButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
        wheels()
        Spacer(Modifier.height(4.dp))
        Text(
            text = "%02d:%02d".format(hour, minute),
            style = IosTypography.subheadline,
            color = colors.secondaryContent,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(16.dp))
        GlassButton(
            onClick = {
                onConfirm("%02d:%02d".format(hour, minute))
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth(),
            emphasis = GlassEmphasis.Prominent,
            height = 50.dp,
        ) {
            Text(
                confirmLabel,
                style = IosTypography.body,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** sheet 右上角的圆形关闭按钮（照搬 Glasmio `GlasmioSheetToolbarButton`）：44dp 玻璃圆钮，带按压物理。 */
@Composable
fun IosSheetCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (supportsGlasmio) {
        GlasmioSheetToolbarButton(onClick = onClick, modifier = modifier) {
            SfIcon("xmark", null, size = 20.dp)
        }
        return
    }
    val colors = LocalGlassColors.current
    GlassSurface(
        modifier = modifier.size(LocalGlassDimensions.current.iconButtonSize),
        shape = CircleShape,
        navigationSurfaceColor = colors.elevatedBackground.copy(
            alpha = LocalGroupedListBackgroundAlpha.current.coerceIn(0f, 1f),
        ),
        navigationSurfaceAlphaMultiplier = 1f,
        sampleBackdrop = false,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        SfIcon("xmark", null, size = 24.dp, tint = colors.content)
    }
}

@Composable
private fun IosWheelColumn(
    state: LazyListState,
    count: Int,
    itemHeightPx: Int,
) {
    val colors = LocalGlassColors.current
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = state)
    val fractionalIndex by remember(state, itemHeightPx) {
        derivedStateOf {
            state.firstVisibleItemIndex +
                state.firstVisibleItemScrollOffset.toFloat() / itemHeightPx
        }
    }
    LazyColumn(
        state = state,
        flingBehavior = flingBehavior,
        modifier = Modifier
            .width(IosWheelColumnWidth)
            .height(IosWheelHeight),
        contentPadding = PaddingValues(vertical = (IosWheelHeight - IosWheelItemHeight) / 2),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(count) { index ->
            val distance = abs(index - fractionalIndex)
            val emphasis = (1f - distance.coerceAtMost(2f) / 2f).coerceIn(0f, 1f)
            Box(
                Modifier
                    .height(IosWheelItemHeight)
                    .graphicsLayer {
                        alpha = 0.32f + 0.68f * emphasis
                        scaleX = 0.92f + 0.16f * emphasis
                        scaleY = 0.92f + 0.16f * emphasis
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "%02d".format(index),
                    style = IosTypography.headline,
                    color = colors.content,
                )
            }
        }
    }
}

private fun LazyListState.currentIndex(itemHeightPx: Int, count: Int): Int {
    if (itemHeightPx <= 0) return 0
    val fractional = firstVisibleItemIndex + firstVisibleItemScrollOffset.toFloat() / itemHeightPx
    // 用截断而非 roundToInt：滚轮静止时 offset 恰为 0，roundToInt 会把 13.5 进位成 14。
    return (fractional + 0.5f).toInt().coerceIn(0, count - 1)
}

private fun parseTime(time: String): Pair<Int, Int> {
    val parts = time.split(':')
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    return hour to minute
}
