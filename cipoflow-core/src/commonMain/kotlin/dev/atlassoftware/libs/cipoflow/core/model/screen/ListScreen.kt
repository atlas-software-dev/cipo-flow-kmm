package dev.atlassoftware.libs.cipoflow.core.model.screen

/**
 * A screen that loads items page by page from the host app and shows them as a list.
 *
 * Pages come from `CipoFlowDelegate.loadPage(id, page, pageSize)`. The library handles the
 * loading, empty and error states, infinite scrolling and pull-to-refresh.
 *
 * @property errorMessage shown when a page fails to load, with a retry button.
 */
data class ListScreen(
    override val id: String,
    override val title: String,
    val layout: ListLayout = ListLayout.Cards,
    val pageSize: Int = 20,
    val emptyMessage: String = "No items",
    val errorMessage: String = "Could not load the items",
    val retryText: String = "Try again",
) : Screen

/** How the items of a [ListScreen] are displayed. */
sealed interface ListLayout {
    /** One card per item: image, title, subtitle, description and trailing text. */
    data object Cards : ListLayout

    /**
     * One row per item, with a fixed header. Each row shows the item's `cells`, in column order.
     * When the columns don't fit the screen, the table scrolls horizontally.
     */
    data class Table(val columns: List<TableColumn>) : ListLayout {
        init {
            require(columns.isNotEmpty()) { "A table needs at least one column" }
        }
    }
}

/**
 * A column of a [ListLayout.Table].
 *
 * @property width minimum width in dp. Extra screen space is shared among the columns
 * proportionally to their widths.
 */
data class TableColumn(
    val title: String,
    val width: Int = 120,
    val alignment: CellAlignment = CellAlignment.Start,
) {
    init {
        require(width > 0) { "Column width must be positive, was $width" }
    }
}

/** Horizontal alignment of a table column (header and cells). */
enum class CellAlignment { Start, Center, End }
