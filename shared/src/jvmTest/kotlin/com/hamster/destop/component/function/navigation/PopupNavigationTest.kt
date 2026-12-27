package com.hamster.destop.component.function.navigation

import androidx.compose.ui.input.key.Key
import kotlin.test.*

class PopupNavigationTest {
    @Test
    fun arrowMovementReusesPositionAndRevalidatesTheKey() {
        val highlight = PopupHighlight()
        var lookups = 0
        val rows = List(10_000) { it }
        fun navigation(items: List<Int>, disabled: Int? = null) =
            PopupNavigation(items, { lookups++; it }, { it != disabled }, highlight)

        val initial = navigation(rows)
        initial.highlightAt(8999)
        lookups = 0
        initial.move(Key.DirectionDown)
        assertEquals(9000, navigation(rows).index)
        assertTrue(lookups <= 3)

        val reordered = listOf(1, 9000, 3)
        assertEquals(1, navigation(reordered).index)
        assertNull(navigation(reordered, disabled = 9000).current)
        assertNull(navigation(listOf(1, 2, 3)).current)
        assertEquals(9000, navigation(reordered).current)
    }
}
