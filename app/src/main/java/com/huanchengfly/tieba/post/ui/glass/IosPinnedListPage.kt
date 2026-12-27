package com.huanchengfly.tieba.post.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.runtimeShaderEffect
import com.kyant.backdrop.isRuntimeShaderSupported

private val HorizontalProgressiveBlurShader = progressiveBlurPassShader(isVertical = false)
private val VerticalProgressiveBlurShader = progressiveBlurPassShader(
    isVertical = true,
    appliesTint = true,
)

/**
 * AndroidX progressive blur uses two separable Gaussian passes and evaluates the blur radius at
 * every pixel. This local copy keeps the behavior available until the API reaches our Compose BOM.
 *
 * Source: https://android.googlesource.com/platform/frameworks/support/+/7e1430f6c57df22b6ceeaa66ff4e18b53a67edd9
 */
private fun progressiveBlurPassShader(
    isVertical: Boolean,
    appliesTint: Boolean = false,
): String {
    val pairedOffset =
        if (isVertical) "vec2(0.0, i + weightH / weight)"
        else "vec2(i + weightH / weight, 0.0)"
    val oddOffset = if (isVertical) "vec2(0.0, r)" else "vec2(r, 0.0)"
    val boundsCheck =
        if (isVertical) {
            "return step(bounds.y, sampleCoord.y) * (1.0 - step(bounds.w, sampleCoord.y));"
        } else {
            "return step(bounds.x, sampleCoord.x) * (1.0 - step(bounds.z, sampleCoord.x));"
        }
    val tintUniforms = if (appliesTint) {
        """
        layout(color) uniform half4 tint;
        uniform float tintIntensity;
        """.trimIndent()
    } else {
        ""
    }
    val output = if (appliesTint) {
        """
            half4 blurred = half4(blur(coord, blurRadius * intensity));
            float tintMask = smoothstep(crop.w, crop.w * 0.42, coord.y);
            return mix(blurred, tint, tintIntensity * tintMask);
        """.trimIndent()
    } else {
        "return half4(blur(coord, blurRadius * intensity));"
    }

    return """
        uniform shader content;
        uniform float blurRadius;
        uniform float4 crop;
        uniform float unbounded;
        uniform float startIntensity;
        uniform float endIntensity;
        uniform float2 startPoint;
        uniform float2 endPoint;
        $tintUniforms
        const float maxRadius = 150.0;

        float inBoundsOnMovedAxis(vec2 sampleCoord, float4 bounds) {
            $boundsCheck
        }

        vec4 blur(vec2 coord, float radius) {
            float r = floor(radius);
            if (r < 1.0) { return content.eval(coord); }

            float sigma = max(radius / 2.0, 1.0);
            float weightSum = 1.0;
            vec4 result = content.eval(coord);
            float inverseSigmaSquared = 1.0 / (sigma * sigma);
            float weightRatio = exp(-0.5 * inverseSigmaSquared);
            float weightRatioStep = exp(-inverseSigmaSquared);
            float currentWeight = 1.0;

            for (float i = 1.0; i < maxRadius; i += 2.0) {
                if (i >= r) { break; }

                currentWeight *= weightRatio;
                weightRatio *= weightRatioStep;
                float weightL = currentWeight;
                currentWeight *= weightRatio;
                weightRatio *= weightRatioStep;
                float weightH = currentWeight;
                float weight = weightL + weightH;
                vec2 offset = $pairedOffset;

                vec2 newCoord1 = coord - offset;
                float mask1 = inBoundsOnMovedAxis(newCoord1, crop);
                weightSum += weight * max(mask1, unbounded);
                if (mask1 > 0.0) {
                    result += weight * content.eval(newCoord1);
                }

                vec2 newCoord2 = coord + offset;
                float mask2 = inBoundsOnMovedAxis(newCoord2, crop);
                weightSum += weight * max(mask2, unbounded);
                if (mask2 > 0.0) {
                    result += weight * content.eval(newCoord2);
                }
            }

            float oddMask = mod(r, 2.0) * (1.0 - step(maxRadius, r));
            float oddWeight = currentWeight * weightRatio * oddMask;
            vec2 tailOffset = $oddOffset;

            vec2 oddCoord1 = coord - tailOffset;
            float oddBounds1 = inBoundsOnMovedAxis(oddCoord1, crop);
            weightSum += oddWeight * max(oddBounds1, unbounded);
            if (oddBounds1 > 0.0) {
                result += oddWeight * content.eval(oddCoord1);
            }

            vec2 oddCoord2 = coord + tailOffset;
            float oddBounds2 = inBoundsOnMovedAxis(oddCoord2, crop);
            weightSum += oddWeight * max(oddBounds2, unbounded);
            if (oddBounds2 > 0.0) {
                result += oddWeight * content.eval(oddCoord2);
            }

            return result / weightSum;
        }

        half4 main(float2 coord) {
            float2 pa = coord - startPoint;
            float2 ba = endPoint - startPoint;
            float fraction = clamp(dot(pa, ba) / max(dot(ba, ba), 0.0001), 0.0, 1.0);
            float intensity = mix(startIntensity, endIntensity, fraction);
            $output
        }
    """.trimIndent()
}

private fun BackdropEffectScope.topBarProgressiveBlur(
    maxRadius: Float,
    tint: Color,
    tintIntensity: Float,
) {
    if (maxRadius <= 0f) return
    if (!isRuntimeShaderSupported()) {
        blur(maxRadius)
        return
    }

    val resolvedRadius = maxRadius.coerceAtMost(150f)
    val gradientStartY = size.height * 0.42f

    fun applyPass(key: String, shader: String, appliesTint: Boolean = false) {
        runtimeShaderEffect(key, shader, "content") {
            setFloatUniform("blurRadius", resolvedRadius)
            setFloatUniform("crop", 0f, 0f, size.width, size.height)
            setFloatUniform("unbounded", 0f)
            setFloatUniform("startIntensity", 1f)
            setFloatUniform("endIntensity", 0f)
            setFloatUniform("startPoint", 0f, gradientStartY)
            setFloatUniform("endPoint", 0f, size.height)
            if (appliesTint) {
                setColorUniform("tint", tint)
                setFloatUniform("tintIntensity", tintIntensity)
            }
        }
    }

    applyPass("IosTopBarProgressiveBlurHorizontal", HorizontalProgressiveBlurShader)
    applyPass(
        key = "IosTopBarProgressiveBlurVerticalTint",
        shader = VerticalProgressiveBlurShader,
        appliesTint = true,
    )
}

internal val LocalFloatingHeaderInset = compositionLocalOf { 0.dp }

/** Keep the viewport full-height and reserve toolbar space only in list content padding. */
@Composable
internal fun FloatingHeaderLayout(
    background: Color,
    listState: LazyListState,
    toolbar: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val source = rememberRecordedBackdrop()
    val density = LocalDensity.current
    val initialInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 62.dp
    var inset by remember(density, initialInset) { mutableStateOf(initialInset) }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().recordBackdropSource(source).background(background)) {
            CompositionLocalProvider(LocalFloatingHeaderInset provides inset, content = content)
        }
        FloatingHeader(
            source = source,
            background = background,
            modifier = Modifier.onSizeChanged { inset = with(density) { it.height.toDp() } },
            progress = {
                if (listState.firstVisibleItemIndex > 0) 1f
                else listState.firstVisibleItemScrollOffset / with(density) { 34.dp.toPx() }
            },
            tintIntensity = 0.42f,
            content = toolbar,
        )
    }
}

/** The fade extends below the controls without increasing their layout or touch bounds. */
@Composable
internal fun FloatingHeader(
    source: Backdrop,
    background: Color,
    modifier: Modifier = Modifier,
    progress: () -> Float = { 1f },
    tintIntensity: Float = 0.78f,
    content: @Composable () -> Unit,
) {
    val blur = LocalGlassAppearance.current.usesBackdrop
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier.matchParentSize()
                .layout { measurable, constraints ->
                    val extra = if (blur && constraints.maxHeight > 0) 34.dp.roundToPx() else 0
                    val height = constraints.maxHeight + extra
                    val layer = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                    layout(layer.width, constraints.maxHeight) { layer.place(0, 0) }
                }
                .graphicsLayer { alpha = if (blur) progress().coerceIn(0f, 1f) else 1f }
                .then(
                    if (blur) Modifier.drawPlainBackdrop(
                        backdrop = source,
                        shape = { RectangleShape },
                        effects = { topBarProgressiveBlur(10.dp.toPx(), background, tintIntensity) },
                    ) else Modifier.background(background.copy(alpha = 1f))
                )
        )
        CompositionLocalProvider(LocalGlassBackdrop provides source, content = content)
    }
}

@Composable
fun rememberIosGridCollapseProgress(
    gridState: LazyGridState,
    collapseDistance: Dp = 56.dp,
): Float {
    val collapseDistancePx = with(LocalDensity.current) { collapseDistance.toPx() }
    val progress by remember(gridState, collapseDistancePx) {
        derivedStateOf {
            if (gridState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (gridState.firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
            }
        }
    }
    return progress
}

/**
 * Fixed iOS navigation bar over a progressively blurred scroll source.
 *
 * The scrolling layer exports its rendered result to a dedicated backdrop. The toolbar is kept
 * outside that layer, so the backdrop graph cannot recursively sample the toolbar itself.
 */
@Composable
fun IosPinnedListPage(
    title: String,
    bottomPadding: Dp,
    horizontalContentPadding: Dp = 16.dp,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    listState: LazyListState = rememberLazyListState(),
    showsLargeTitle: Boolean = true,
    largeTitleHorizontalPadding: Dp = 4.dp,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    onNavigateBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    backgroundColor: Color? = null,
    backgroundBrush: Brush? = null,
    content: LazyListScope.() -> Unit,
) {
    val collapseDistancePx = with(LocalDensity.current) { 56.dp.toPx() }
    val collapseProgress = remember(listState, showsLargeTitle) {
        derivedStateOf {
            if (!showsLargeTitle) {
                1f
            } else if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
            }
        }
    }
    val collapseProgressProvider = remember(collapseProgress) { { collapseProgress.value } }
    IosPinnedPage(
        title = title,
        subtitle = subtitle,
        bottomPadding = bottomPadding,
        modifier = modifier,
        onNavigateBack = onNavigateBack,
        actions = actions,
        collapseProgress = collapseProgressProvider,
        leadingTitle = showsLargeTitle,
        backgroundColor = backgroundColor,
        backgroundBrush = backgroundBrush,
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalContentPadding,
                top = contentPadding.calculateTopPadding(),
                end = horizontalContentPadding,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = verticalArrangement,
        ) {
            if (showsLargeTitle) {
                item(key = "ios-large-title:$title") {
                    IosScrollingTitle(title, collapseProgressProvider, subtitle, largeTitleHorizontalPadding)
                }
            }
            content()
        }
    }
}

@Composable
internal fun IosScrollingTitle(
    title: String,
    collapseProgress: () -> Float,
    subtitle: String? = null,
    largeTitleHorizontalPadding: Dp = 4.dp,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val progress = collapseProgress()
                alpha = 1f - progress
                val scale = 1f - 0.04f * progress
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .blurBy { 6.dp * collapseProgress() }
            .offset(y = (-10).dp)
            .padding(horizontal = largeTitleHorizontalPadding, vertical = 6.dp),
    ) {
        Text(
            text = title,
            style = IosTypography.largeTitle,
            fontWeight = FontWeight.Bold,
            color = LocalGlassColors.current.content,
        )
        subtitle?.let {
            Text(
                text = it,
                style = IosTypography.subheadline,
                color = LocalGlassColors.current.secondaryContent,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

/**
 * Fixed iOS navigation bar for pages whose body is not a single [LazyColumn].
 *
 * [content] is the only exported sample layer. All glass controls inside it continue to read
 * [LocalGlassBackdrop], while the toolbar reads this dedicated page layer, preventing feedback.
 */
@Composable
fun IosPinnedPage(
    title: String,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    separateActions: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    collapseProgress: () -> Float = { 1f },
    leadingTitle: Boolean = false,
    backgroundColor: Color? = null,
    topBarBlurProgress: () -> Float = collapseProgress,
    backgroundBrush: Brush? = null,
    /**
     * 内容是否需要被玻璃顶栏采样。
     *
     * 静态内容（列表、表单）需要真正的模糊效果；而自绘/自刷新类内容（WebView）
     * 会持续产生新帧，被逐帧录制后再采样会形成「采样→重绘→再采样」的反馈环，
     * 画面会剧烈闪烁。这类页面应传 false：顶栏退化为纯色底，内容不再进入录制层。
     */
    sampleContentBackdrop: Boolean = true,
    content: @Composable BoxScope.(PaddingValues) -> Unit,
) {
    val pageBackdrop = rememberRecordedBackdrop()
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val pageBackground = backgroundColor ?: colors.groupedBackground
    // 只有需要采样内容时才记录图层
    val usesBackdrop = appearance.usesBackdrop && sampleContentBackdrop
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val toolbarHeight = statusBarHeight + 62.dp
    val contentPadding = PaddingValues(
        start = 16.dp,
        top = toolbarHeight + 10.dp,
        end = 16.dp,
        bottom = bottomPadding + 24.dp,
    )

    CompositionLocalProvider(LocalContentColor provides colors.content) {
        Box(modifier.fillMaxSize()) {
            // Keep the background inside the recorded draw chain so transparent content regions
            // sample the real page surface instead of an empty backdrop.
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (usesBackdrop) Modifier.recordBackdropSource(pageBackdrop) else Modifier)
                    .then(
                        if (backgroundBrush != null) Modifier.background(backgroundBrush)
                        else Modifier.background(pageBackground),
                    ),
            ) {
                content(contentPadding)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(toolbarHeight + if (usesBackdrop) 34.dp else 0.dp)
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        alpha = if (usesBackdrop) topBarBlurProgress().coerceIn(0f, 1f) else 1f
                    }
                    .then(
                        if (usesBackdrop) {
                            Modifier.drawPlainBackdrop(
                                backdrop = pageBackdrop,
                                shape = { RectangleShape },
                                effects = {
                                    topBarProgressiveBlur(
                                        maxRadius = 10.dp.toPx(),
                                        tint = pageBackground,
                                        tintIntensity = 0.78f,
                                    )
                                },
                            )
                        } else {
                            Modifier.background(pageBackground.copy(alpha = 1f))
                        },
                    ),
            )
            CompositionLocalProvider(LocalGlassBackdrop provides pageBackdrop) {
                IosTopToolbar(
                    title = title,
                    subtitle = subtitle,
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().align(Alignment.TopCenter),
                    collapseProgress = collapseProgress,
                    style = if (leadingTitle && onNavigateBack == null) {
                        IosTopBarStyle.TwoLineLeading
                    } else {
                        IosTopBarStyle.Default
                    },
                    navigation = onNavigateBack?.let { navigateBack ->
                        {
                            SharedToolbarButton("back", stringResource(R.string.button_back), navigateBack, group = "navigation") {
                                SfIcon(
                                    SfSymbol.ChevronBack,
                                    stringResource(id = R.string.button_back),
                                    mirrored = true,
                                )
                            }
                        }
                    },
                    separateActions = separateActions,
                    actions = actions,
                )
            }
        }
    }
}
