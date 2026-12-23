package dev.atlassoftware.libs.cipoflow.compose

import dev.atlassoftware.libs.cipoflow.compose.renderer.components.computeColumnWidths
import kotlin.test.Test
import kotlin.test.assertEquals

class TableLayoutTest {

    @Test
    fun narrowColumnsStretchProportionallyToFillTheScreen() {
        assertEquals(listOf(100f, 300f), computeColumnWidths(listOf(50, 150), available = 400f))
    }

    @Test
    fun columnsExactlyFittingKeepTheirWidths() {
        assertEquals(listOf(100f, 200f), computeColumnWidths(listOf(100, 200), available = 300f))
    }

    @Test
    fun wideColumnsKeepMinimumWidths() {
        // 560dp of columns on a 360dp screen: the table scrolls horizontally
        assertEquals(listOf(90f, 140f, 110f, 110f, 110f), computeColumnWidths(listOf(90, 140, 110, 110, 110), available = 360f))
    }

    @Test
    fun emptyColumnsProduceNoWidths() {
        assertEquals(emptyList(), computeColumnWidths(emptyList(), available = 360f))
    }
}
