package com.huanchengfly.tieba.post.ui.page.main

import org.junit.Assert.assertEquals
import org.junit.Test

class MainTabSelectionTest {
    private val tabs = listOf("home", "explore", "notification", "settings")
    private val withoutExplore = tabs - "explore"

    @Test
    fun togglingExploreKeepsTheSameDestination() {
        for (id in withoutExplore) {
            for (visible in listOf(tabs, withoutExplore, tabs)) {
                assertEquals(id, visible[mainTabPosition(id, visible)])
            }
        }
    }

    @Test
    fun startupPreferenceUsesFullTabOrder() {
        tabs.forEachIndexed { index, id ->
            assertEquals(id, initialMainTab(index, hideExplore = false))
            assertEquals(if (id == "explore") "home" else id, initialMainTab(index, hideExplore = true))
        }
    }

    @Test
    fun hiddenOrMissingDestinationsFallBackToHome() {
        assertEquals(0, mainTabPosition("explore", withoutExplore))
        assertEquals(0, mainTabPosition("unknown", tabs))
        assertEquals("home", initialMainTab(-1, hideExplore = false))
    }
}
