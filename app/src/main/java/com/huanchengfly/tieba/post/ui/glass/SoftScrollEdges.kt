package com.huanchengfly.tieba.post.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

// Keep the first and last items sharp when the row reaches its scroll limits.
@Composable
internal fun Modifier.softScrollEdges(state: ScrollableState, width: Dp): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    if (Build.VERSION.SDK_INT >= 33) {
        val blur = remember { ScrollEdgeBlur() }
        return clipToBounds().graphicsLayer {
            clip = true
            val left = if (rtl) state.canScrollForward else state.canScrollBackward
            val right = if (rtl) state.canScrollBackward else state.canScrollForward
            renderEffect = if ((left || right) && size.width > 0f) {
                blur.effect(size, width.toPx(), left, right)
            } else null
        }
    }
    // Older devices support the alpha ramp without the variable-radius blur.
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val extent = width.toPx().coerceAtMost(size.width / 2f)
            val start = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), endX = extent)
            val end = Brush.horizontalGradient(
                listOf(Color.Black, Color.Transparent), startX = size.width - extent, endX = size.width
            )
            onDrawWithContent {
                drawContent()
                if (if (rtl) state.canScrollForward else state.canScrollBackward) {
                    drawRect(start, blendMode = BlendMode.DstIn)
                }
                if (if (rtl) state.canScrollBackward else state.canScrollForward) {
                    drawRect(end, blendMode = BlendMode.DstIn)
                }
            }
        }
}

@RequiresApi(33)
private class ScrollEdgeBlur {
    private val horizontal = RuntimeShader(EdgeShader)
    private val vertical = RuntimeShader(EdgeShader)

    fun effect(
        size: Size,
        width: Float,
        left: Boolean,
        right: Boolean,
    ): androidx.compose.ui.graphics.RenderEffect {
        val extent = width.coerceAtMost(size.width / 2f)
        fun pass(shader: RuntimeShader, x: Float, y: Float): RenderEffect {
            shader.setFloatUniform("bounds", size.width, size.height)
            shader.setFloatUniform("extent", extent)
            shader.setFloatUniform("edges", if (left) 1f else 0f, if (right) 1f else 0f)
            shader.setFloatUniform("axis", x, y)
            return RenderEffect.createRuntimeShaderEffect(shader, "content")
        }
        return RenderEffect.createChainEffect(
            pass(vertical, 0f, 1f), pass(horizontal, 1f, 0f)
        ).asComposeRenderEffect()
    }
}

// Sample adjacent pixels. Widening the spacing of a few taps duplicates thin glyphs.
// Both passes use the same horizontal falloff. Only the final pass feathers alpha.
private const val EdgeShader = """
    uniform shader content;
    uniform float2 bounds;
    uniform float extent;
    uniform float2 edges;
    uniform float2 axis;

    half4 main(float2 p) {
        if (p.y < 0.0 || p.y >= bounds.y || p.x < 0.0 || p.x >= bounds.x) return half4(0.0);
        float d = min(edges.x > 0.0 ? p.x : extent, edges.y > 0.0 ? bounds.x - p.x : extent);
        half4 center = content.eval(p);
        if (d >= extent) return center;

        float t = clamp(d / extent, 0.0, 1.0);
        float sigma = min(4.5, extent * 0.045) * (1.0 - smoothstep(0.0, 1.0, t));
        float4 sum = float4(center);
        float total = 1.0;
        if (sigma > 0.25) {
            float ratio = exp(-0.5 / (sigma * sigma));
            float stepRatio = ratio * ratio;
            float weight = 1.0;
            for (int i = 1; i <= 12; ++i) {
                weight *= ratio;
                if (weight < 0.005) break;
                ratio *= stepRatio;
                float2 offset = axis * float(i);
                sum += weight * (content.eval(p - offset) + content.eval(p + offset));
                total += 2.0 * weight;
            }
        }
        float opacity = axis.y > 0.0 ? smoothstep(0.03, 0.96, t) : 1.0;
        return half4(sum * (opacity / total));
    }
"""
