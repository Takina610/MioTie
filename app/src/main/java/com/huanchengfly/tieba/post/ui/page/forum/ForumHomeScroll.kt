package com.huanchengfly.tieba.post.ui.page.forum

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt

// Each interval spans one gesture stage, regardless of screen size:
// full cover (0), round avatar (1), pinned navigation (2).
internal class ForumHomeScroll(initial: Float = 1f) : NestedScrollConnection {
    var position by mutableFloatStateOf(initial)
        private set
    private var cover = 0f
    private var profile = 0f
    private var revision = 0

    fun updateRanges(coverPx: Float, profilePx: Float) {
        cover = coverPx
        profile = profilePx
        if (cover == 0f && position < 1f) expand()
    }

    fun expand() {
        revision++
        position = 1f
    }

    private fun move(delta: Float): Offset {
        if (profile <= 0f || delta == 0f) return Offset.Zero
        val before = if (position < 1f) position * cover else cover + (position - 1f) * profile
        val after = (before - delta).coerceIn(0f, cover + profile)
        if (after == before) return Offset.Zero
        revision++
        position = when {
            after >= cover + profile -> 2f
            after < cover -> after / cover
            else -> 1f + (after - cover) / profile
        }
        return Offset(0f, before - after)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource) =
        move(available.y.coerceAtMost(0f))

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource) =
        move(available.y.coerceAtLeast(0f))

    private suspend fun settle(): Boolean {
        val target = position.roundToInt().toFloat()
        if (position == target) return false
        val gesture = ++revision
        animate(position, target, animationSpec = spring(dampingRatio = 0.9f, stiffness = 460f)) { value, _ ->
            if (revision == gesture) position = value.coerceIn(0f, 2f)
        }
        return true
    }

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (settle()) Velocity(0f, available.y) else Velocity.Zero

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        if (settle()) Velocity(0f, available.y) else Velocity.Zero

    companion object {
        val saver = Saver<ForumHomeScroll, Int>(
            save = { it.position.roundToInt() },
            restore = { ForumHomeScroll(it.toFloat()) },
        )
    }
}
