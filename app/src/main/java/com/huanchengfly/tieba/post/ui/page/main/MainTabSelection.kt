package com.huanchengfly.tieba.post.ui.page.main

/** The saved startup preference uses indices from the full tab list. */
internal fun initialMainTab(defaultStart: Int, hideExplore: Boolean): String = when (defaultStart) {
    1 -> if (hideExplore) "home" else "explore"
    2 -> "notification"
    3 -> "settings"
    else -> "home"
}

internal fun mainTabPosition(selectedId: String, visibleIds: List<String>): Int =
    visibleIds.indexOf(selectedId).coerceAtLeast(0)
