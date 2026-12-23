package dev.atlassoftware.libs.cipoflow.compose.renderer.components

/**
 * Final column widths (dp) for a table.
 *
 * Each column gets at least its minimum width. When the columns are narrower than the
 * [available] space, the extra space is shared proportionally to the minimum widths, so the
 * table fills the screen; otherwise the minimums are kept (and the table scrolls horizontally).
 */
internal fun computeColumnWidths(minWidths: List<Int>, available: Float): List<Float> {
    val total = minWidths.sum()
    if (total <= 0 || available <= total) return minWidths.map { it.toFloat() }
    val scale = available / total
    return minWidths.map { it * scale }
}
