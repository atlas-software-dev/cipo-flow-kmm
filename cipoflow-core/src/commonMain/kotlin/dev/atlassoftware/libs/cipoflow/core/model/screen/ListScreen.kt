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
}
