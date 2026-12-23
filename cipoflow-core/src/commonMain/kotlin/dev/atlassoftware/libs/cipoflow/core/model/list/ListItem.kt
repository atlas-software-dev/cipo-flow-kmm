package dev.atlassoftware.libs.cipoflow.core.model.list

import dev.atlassoftware.libs.cipoflow.core.model.action.Action

/**
 * One entry of a `ListScreen`. Generic on purpose: the host app maps its own data to it.
 *
 * @property id identifies the item for the app (sent in [Action.ItemClicked]).
 * @property imageUrl optional thumbnail shown at the start of the card.
 * @property trailing optional short text shown at the end (price, date, status...).
 * @property action action run on click; when null, [Action.ItemClicked] is dispatched.
 * @property cells values shown in table layout, one per column (missing cells are blank).
 *   Cards ignore them.
 */
data class ListItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val trailing: String? = null,
    val action: Action? = null,
    val cells: List<String> = emptyList(),
)

/**
 * A page returned by `CipoFlowDelegate.loadPage`.
 *
 * @property hasMore whether another page can be requested.
 */
data class ListPage(
    val items: List<ListItem>,
    val hasMore: Boolean,
)
