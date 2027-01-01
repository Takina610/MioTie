package com.huanchengfly.tieba.post.ui.glass

import com.huanchengfly.tieba.post.ui.excludeSwipeBack
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import io.github.neoruaa.glasmio.ui.GlasmioSearchToolbar

/** 兼容版搜索工具栏的行高。 */
internal val IosSearchToolbarHeight = 64.dp

/** 兼容版输入框和取消按钮的高度。 */
private val IosSearchControlHeight = 56.dp

/** 与主导航栏共用 20dp 水平边距。 */
internal val IosSearchHorizontalMargin = 20.dp

/** 与系统栏和软键盘的底部 inset 取最大值。 */
internal val IosSearchBottomMargin = 20.dp

/** 为搜索工具栏和列表末尾预留高度，系统栏和键盘由页面处理。 */
internal val IosSearchContentBottomPadding = (if (supportsGlasmio) 44.dp else IosSearchToolbarHeight) + 8.dp

/** Figma node 2517:14528. Floating bottom search toolbar variants share the liquid capsule. */
@Composable
fun IosBottomSearchToolbar(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    onSearch: (String) -> Unit,
    onCancel: () -> Unit,
    cancelLabel: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    style: GlassSurfaceStyle = GlassSurfaceStyle.Navigation,
    backdrop: Backdrop = LocalGlassBackdrop.current,
    focusRequester: FocusRequester = remember { FocusRequester() },
    autoFocus: Boolean = true,
) {
    if (supportsGlasmio) {
        MioGlassHost(backdrop) {
            GlasmioSearchToolbar(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = onSearch,
                onCancel = onCancel,
                cancelLabel = cancelLabel,
                placeholder = placeholder,
                modifier = modifier.excludeSwipeBack(),
                focusRequester = focusRequester,
                autoFocus = autoFocus,
            )
        }
        return
    }
    val colors = LocalGlassColors.current
    Row(
        modifier.excludeSwipeBack().height(IosSearchToolbarHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GlassSurface(
            modifier = Modifier.weight(1f).height(IosSearchControlHeight),
            backdrop = backdrop,
            shape = Capsule(),
            style = style,
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon(SfSymbol.Search, null, size = 21.dp, tint = colors.secondaryContent)
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = IosTypography.body.copy(color = colors.content),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query.text) }),
                    decorationBox = { inner ->
                        if (query.text.isEmpty()) {
                            Text(placeholder, style = IosTypography.body, color = colors.tertiaryContent)
                        }
                        inner()
                    },
                )
                if (query.text.isNotEmpty()) {
                    Box(
                        Modifier.size(32.dp).clickable { onQueryChange(TextFieldValue()) },
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon(SfSymbol.CloseCircle, null, size = 18.dp, tint = colors.secondaryContent)
                    }
                }
            }
        }
        GlassIconButton(
            onClick = onCancel,
            modifier = Modifier.size(IosSearchControlHeight),
            backdrop = backdrop,
            style = style,
        ) {
            SfIcon(SfSymbol.Close, cancelLabel, size = 20.dp, tint = colors.content)
        }
    }
    LaunchedEffect(autoFocus) {
        if (autoFocus) focusRequester.requestFocus()
    }
}
