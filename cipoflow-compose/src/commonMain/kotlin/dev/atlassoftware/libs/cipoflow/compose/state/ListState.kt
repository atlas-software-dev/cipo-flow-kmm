package dev.atlassoftware.libs.cipoflow.compose.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import dev.atlassoftware.libs.cipoflow.core.model.list.ListItem
import dev.atlassoftware.libs.cipoflow.core.model.list.ListPage
import kotlin.coroutines.cancellation.CancellationException

/** Loads a zero-based page. */
internal typealias PageLoader = suspend (page: Int) -> ListPage

internal sealed interface ListLoadState {
    data object Idle : ListLoadState
    data object LoadingFirstPage : ListLoadState
    data object LoadingMore : ListLoadState
    data object Refreshing : ListLoadState

    /** @param onFirstPage true when the failed request was page 0 (initial load or refresh). */
    data class Error(val cause: String?, val onFirstPage: Boolean) : ListLoadState
}

/**
 * Paging state of a `ListScreen`. Kept at app level (not per composition), so the loaded items
 * survive navigating to another screen and back.
 *
 * All methods must be called from the same thread (the UI thread); each one ignores the call
 * when it would overlap a request in progress.
 */
@Stable
internal class ListState {
    var items by mutableStateOf<List<ListItem>>(emptyList())
        private set
    var loadState by mutableStateOf<ListLoadState>(ListLoadState.Idle)
        private set
    var hasMore by mutableStateOf(true)
        private set

    private var nextPage = 0

    val isLoading: Boolean
        get() = loadState == ListLoadState.LoadingFirstPage ||
            loadState == ListLoadState.LoadingMore ||
            loadState == ListLoadState.Refreshing

    /** Loads the first page if nothing was loaded yet (the screen was just opened). */
    suspend fun loadInitial(load: PageLoader) {
        if (nextPage != 0 || loadState != ListLoadState.Idle) return
        fetch(load, ListLoadState.LoadingFirstPage, reset = true)
    }

    /** Appends the next page (infinite scroll). Stops after an error until [retry]. */
    suspend fun loadMore(load: PageLoader) {
        if (nextPage == 0 || !hasMore || loadState != ListLoadState.Idle) return
        fetch(load, ListLoadState.LoadingMore, reset = false)
    }

    /** Reloads from the first page, replacing the items when it succeeds. */
    suspend fun refresh(load: PageLoader) {
        if (isLoading) return
        fetch(load, ListLoadState.Refreshing, reset = true)
    }

    /** Repeats the request that failed. */
    suspend fun retry(load: PageLoader) {
        val error = loadState as? ListLoadState.Error ?: return
        if (error.onFirstPage) {
            fetch(load, ListLoadState.LoadingFirstPage, reset = true)
        } else {
            fetch(load, ListLoadState.LoadingMore, reset = false)
        }
    }

    private suspend fun fetch(load: PageLoader, status: ListLoadState, reset: Boolean) {
        val page = if (reset) 0 else nextPage
        loadState = status
        try {
            val result = load(page)
            items = if (reset) result.items else items + result.items
            hasMore = result.hasMore
            nextPage = page + 1
            loadState = ListLoadState.Idle
        } catch (e: CancellationException) {
            // The screen left the composition mid-request: allow loading again when it returns
            loadState = ListLoadState.Idle
            throw e
        } catch (e: Exception) {
            loadState = ListLoadState.Error(cause = e.message, onFirstPage = page == 0)
        }
    }
}

/** The paging state of the current `ListScreen` and how to load its pages. */
internal class ListController(val state: ListState, val load: PageLoader)

internal val LocalListController = staticCompositionLocalOf<ListController?> { null }
