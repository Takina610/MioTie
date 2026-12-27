package com.huanchengfly.tieba.post.ui.widgets.compose.states

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.material.placeholder
import com.eygraber.compose.placeholder.material.shimmer
import com.huanchengfly.tieba.post.ui.glass.LocalFloatingHeaderInset
import com.huanchengfly.tieba.post.ui.glass.LocalGlassColors
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalIosFeed
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.kyant.capsule.ContinuousRoundedRectangle

@Composable
internal fun Modifier.skeleton(
    visible: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.ui.graphics.RectangleShape,
) = this.then(
    Modifier.placeholder(
        visible = visible,
        shape = shape,
        color = LocalGlassColors.current.content.copy(alpha = 0.09f),
        highlight = PlaceholderHighlight.shimmer(),
    )
)

@Composable
private fun PlaceholderLine(
    widthFraction: Float,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .skeleton()
    )
}

/**
 * 通用楼层骨架卡:头像 + 名字 + 若干正文行 + 可选图片块。
 * 逐块模拟真实楼层内容,供详情页首屏/回复区分阶段骨架使用。
 */
@Composable
fun PostSkeletonCard(
    textLines: Int = 2,
    withImage: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val lineWeights = listOf(0.95f, 1f, 0.88f, 0.6f)
    Card(
        modifier = modifier,
        header = { SkeletonAuthor() },
        content = {
            repeat(textLines) { i ->
                PlaceholderLine(
                    widthFraction = lineWeights[i % lineWeights.size],
                    height = 14.dp
                )
            }
            if (withImage) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(ContinuousRoundedRectangle(16.dp))
                        .skeleton()
                )
            }
        }
    )
}

/** 帖子详情页加载骨架:主贴卡(标题/正文/图片)+ 楼层卡,逐块模拟真实内容 */
@Composable
fun ThreadPageSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            header = { SkeletonAuthor() },
            content = {
                PlaceholderLine(widthFraction = 0.55f, height = 16.dp)
                PlaceholderLine(widthFraction = 1f, height = 14.dp)
                PlaceholderLine(widthFraction = 0.92f, height = 14.dp)
                PlaceholderLine(widthFraction = 0.68f, height = 14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(ContinuousRoundedRectangle(16.dp))
                        .skeleton()
                )
            }
        )
        SkeletonSegments()
        repeat(2) {
            PostSkeletonCard()
        }
    }
}

/** 楼中楼(更多回复)加载骨架:主贴摘要卡 + 扁平回复行,与目标布局一致 */
@Composable
fun SubPostsSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Card(
            header = { SkeletonAuthor() },
            content = {
                PlaceholderLine(widthFraction = 1f, height = 14.dp)
                PlaceholderLine(widthFraction = 0.72f, height = 14.dp)
            }
        )
        PlaceholderLine(0.32f, 16.dp, Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
        repeat(5) { index ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp).padding(bottom = 10.dp)
                    .background(LocalGlassColors.current.elevatedBackground, ContinuousRoundedRectangle(22.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(Sizes.Small).skeleton(shape = CircleShape))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlaceholderLine(0.42f, 13.dp)
                    PlaceholderLine(0.25f, 10.dp)
                    PlaceholderLine(if (index % 2 == 0) 0.95f else 0.62f, 14.dp)
                }
            }
        }
    }
}


@Composable
internal fun SkeletonAuthor() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(Sizes.Small).clip(CircleShape).skeleton())
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PlaceholderLine(0.38f, 13.dp)
            PlaceholderLine(0.24f, 10.dp)
        }
    }
}

@Composable
internal fun SkeletonSegments() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PlaceholderLine(1f, 32.dp, Modifier.weight(1.75f))
        PlaceholderLine(1f, 32.dp, Modifier.weight(1f))
    }
}

@Composable
internal fun FeedSkeleton() {
    CompositionLocalProvider(LocalIosFeed provides true) {
        Column(
            Modifier.fillMaxSize().padding(top = LocalFloatingHeaderInset.current + 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PostSkeletonCard(textLines = 3, withImage = true)
            PostSkeletonCard()
            PostSkeletonCard(textLines = 3)
        }
    }
}
