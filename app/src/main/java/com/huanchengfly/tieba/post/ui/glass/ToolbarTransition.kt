package com.huanchengfly.tieba.post.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.currentBackStackEntryAsState
import com.huanchengfly.tieba.post.LocalNavController
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.GlasmioMenuAnchorState
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderAction
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderGroup
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderMotion
import io.github.neoruaa.glasmio.scaffold.GlasmioHeaderSpec
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationFrame
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationOperation
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationPhase
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationScaffold
import kotlinx.coroutines.flow.first

private class ToolbarRegistry : GlasmioHeaderMotion {
    override val frame = mutableStateOf(GlasmioNavigationFrame(0, Unit, Unit))
    val buttons = mutableStateListOf<Button>()

    class Button(val owner: NavBackStackEntry, val group: String, action: GlasmioHeaderAction) {
        var action by mutableStateOf(action)
    }

    fun header(owner: Any): GlasmioHeaderSpec {
        val groups = buttons.filter { it.owner === owner }.groupBy { it.group }
        fun group(key: String) = groups[key]?.let { items ->
            GlasmioHeaderGroup(key, items.map { it.action }.distinctBy { it.key })
        }
        return GlasmioHeaderSpec(
            title = "",
            leading = listOfNotNull(group("navigation")),
            trailing = listOfNotNull(group("sign"), group("actions")),
        )
    }
}

internal val LocalToolbarVisible = compositionLocalOf { true }
private val LocalToolbarRegistry = staticCompositionLocalOf<ToolbarRegistry?> { null }

// A destination owns the callbacks and local layout space. Glasmio owns the actual
// controls, including gesture handling, shared glass surfaces and per-icon motion.
@Composable
internal fun SharedToolbarButton(
    key: String,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    material: Boolean = false,
    group: String = "actions",
    onLongClick: (() -> Unit)? = null,
    merged: Boolean = false,
    menuAnchor: GlasmioMenuAnchorState? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val registry = LocalToolbarRegistry.current
    val owner = LocalViewModelStoreOwner.current as? NavBackStackEntry
    if (registry == null || owner == null) {
        if (material) IconButton(onClick = onClick, enabled = enabled) { Box(content = content) }
        else if (merged) ToolbarActionButton(onClick, content)
        else GlassIconButton(onClick = onClick, enabled = enabled, content = content)
        return
    }
    val click by rememberUpdatedState(onClick)
    val icon by rememberUpdatedState(content)
    if (LocalToolbarVisible.current) {
        val hold by rememberUpdatedState(onLongClick)
        val action = remember(key, label, enabled, onLongClick != null, menuAnchor) {
            GlasmioHeaderAction(
                key, key, label, { click() }, enabled = enabled, menuAnchor = menuAnchor,
                onLongClick = if (onLongClick == null) null else ({ hold?.invoke() }),
            ) { Box(contentAlignment = Alignment.Center, content = icon) }
        }
        val button = remember(owner, group, key) { ToolbarRegistry.Button(owner, group, action) }
        SideEffect { button.action = action }
        DisposableEffect(registry, button) {
            registry.buttons.add(button)
            onDispose { registry.buttons.remove(button) }
        }
    }
    Spacer(Modifier.size(if (material) 48.dp else LocalGlassDimensions.current.iconButtonSize))
}

@Composable
internal fun ToolbarTransitionHost(content: @Composable () -> Unit) {
    val nav = LocalNavController.current
    val entry by nav.currentBackStackEntryAsState()
    if (!supportsGlasmio) {
        ProfileToolbarTransition(entry?.destination?.route, content)
        return
    }
    val registry = remember { ToolbarRegistry() }
    LaunchedEffect(entry) {
        val to = entry ?: return@LaunchedEffect
        if (to.destination.navigatorName != "composable") return@LaunchedEffect
        val old = registry.frame.value
        val from = old.toEntryKey
        val id = old.transitionId + 1
        val operation = if (from === nav.previousBackStackEntry) GlasmioNavigationOperation.Push
            else GlasmioNavigationOperation.Pop
        // Wait for the incoming toolbar to register before changing the shared owner.
        withFrameNanos { }
        registry.frame.value = GlasmioNavigationFrame(
            id, from, to, operation, GlasmioNavigationPhase.Settling,
        )
        to.lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
        registry.frame.value = GlasmioNavigationFrame(id, to, to, operation)
    }
    val colors = defaultGlassColors(ExtendedTheme.colors.isNightMode, MaterialTheme.colors.secondary)
    val backdrop = rememberCanvasBackdrop { drawRect(colors.groupedBackground) }
    CompositionLocalProvider(
        LocalGlassColors provides colors,
        LocalGlassContentColor provides colors.content,
        LocalGlassBackdrop provides backdrop,
        LocalToolbarRegistry provides registry,
    ) {
        MioGlassHost {
            GlasmioNavigationScaffold(registry, header = { registry.header(it) }) {
                content()
            }
        }
    }
}
