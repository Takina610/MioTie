package com.huanchengfly.tieba.post.ui.glass

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.core.content.res.ResourcesCompat
import com.huanchengfly.tieba.post.R
import com.kyant.backdrop.Backdrop
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.GlassAppearance as GlasmioAppearance
import io.github.neoruaa.glasmio.core.LocalGlasmioDisplayCutoutFixEnabled
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.render.Backdrop as GlasmioBackdrop
import io.github.neoruaa.glasmio.icons.GlasmioIconProvider

@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
internal val supportsGlasmio: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Share the existing recording, keeping the toolbar and the page it samples in separate layers. */
@RequiresApi(Build.VERSION_CODES.S)
@Composable
internal fun Backdrop.asGlasmioBackdrop(): GlasmioBackdrop = remember(this) {
    val source = this
    object : GlasmioBackdrop {
        override val isCoordinatesDependent get() = source.isCoordinatesDependent

        override fun DrawScope.drawBackdrop(
            density: Density,
            coordinates: LayoutCoordinates?,
            layerBlock: (GraphicsLayerScope.() -> Unit)?,
        ) = with(source) { drawBackdrop(density, coordinates, layerBlock) }
    }
}

/** Install the library theme only around iOS pages and floating controls. */
@Composable
internal fun MioGlassHost(
    backdrop: Backdrop = LocalGlassBackdrop.current,
    content: @Composable () -> Unit,
) {
    if (!supportsGlasmio) {
        content()
        return
    }
    val colors = LocalGlassColors.current
    val appearance = LocalGlassAppearance.current
    val context = LocalContext.current
    val typeface = remember(context) { ResourcesCompat.getFont(context, R.font.sf_pro) }
    // MioTie already handles window insets and the IME.
    CompositionLocalProvider(LocalGlasmioDisplayCutoutFixEnabled provides false) {
        GlasmioTheme(
            isDark = colors.isDark,
            colorScheme = remember(colors) { glasmioColorScheme(colors.isDark, colors.accent) },
            typography = remember { glasmioTypography(AppFontFamily) },
            appearance = GlasmioAppearance(
                liquidGlassEnabled = appearance.liquidGlassEnabled,
                reduceTransparency = appearance.reduceTransparency,
                glassDiffusion = appearance.glassDiffusion,
            ),
        ) {
            GlasmioIconProvider(symbolTypeface = typeface) {
                GlasmioBackdropProvider(backdrop.asGlasmioBackdrop(), content)
            }
        }
    }
}
