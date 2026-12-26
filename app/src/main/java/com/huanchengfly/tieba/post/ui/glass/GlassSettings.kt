package com.huanchengfly.tieba.post.ui.glass

import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import com.huanchengfly.tieba.post.rememberPreferenceAsMutableState
import io.github.neoruaa.glasmio.core.DefaultGlassDiffusion
import io.github.neoruaa.glasmio.core.normalizeGlassDiffusion
import io.github.neoruaa.glasmio.core.supportsLiquidGlassShaders
import io.github.neoruaa.glasmio.glass.render.configureGlassDynamicRange

@Stable
internal class GlassSettings(
    liquid: MutableState<Boolean>,
    hdr: MutableState<Boolean>,
    reduce: MutableState<Boolean>,
    diffusion: MutableState<Float>,
) {
    var liquidEnabled by liquid
    var hdrEnabled by hdr
    var reduceTransparency by reduce
    var diffusion by diffusion

    val supported = supportsLiquidGlassShaders()
    val appearance: GlassAppearance
        get() = GlassAppearance(
            liquidGlassEnabled = supported && liquidEnabled,
            reduceTransparency = !supported || reduceTransparency,
            glassDiffusion = normalizeGlassDiffusion(diffusion),
        )
}

internal val LocalGlassSettings = staticCompositionLocalOf<GlassSettings> {
    error("Glass settings require ProvideGlassSettings")
}

@Composable
internal fun ProvideGlassSettings(window: Window, content: @Composable () -> Unit) {
    val liquid = rememberPreferenceAsMutableState(booleanPreferencesKey("liquidGlassEnabled"), true)
    val reduce = rememberPreferenceAsMutableState(booleanPreferencesKey("reduceTransparency"), false)
    val hdr = rememberPreferenceAsMutableState(booleanPreferencesKey("glassHdrEffects"), false)
    val diffusion = rememberPreferenceAsMutableState(floatPreferencesKey("glassDiffusion"), DefaultGlassDiffusion)
    val settings = remember(liquid, hdr, reduce, diffusion) { GlassSettings(liquid, hdr, reduce, diffusion) }
    val appearance = settings.appearance
    val outputHdr = appearance.usesRefraction && settings.hdrEnabled
    LaunchedEffect(window, outputHdr) {
        if (settings.supported) configureGlassDynamicRange(window, hdrEnabled = outputHdr)
    }
    CompositionLocalProvider(
        LocalGlassSettings provides settings,
        LocalGlassAppearance provides appearance,
        content = content,
    )
}
