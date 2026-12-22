package dev.atlassoftware.libs.cipoflow.compose.renderer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.atlassoftware.libs.cipoflow.compose.state.ListController
import dev.atlassoftware.libs.cipoflow.compose.state.ListLoadState
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.list.ListItem
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListLayout
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListScreen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** How close to the end (in items) the next page starts loading. */
private const val LOAD_MORE_THRESHOLD = 3

/** Body of a [ListScreen]: paged list with loading, empty and error states and pull-to-refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RenderListScreen(
    screen: ListScreen,
    controller: ListController,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = controller.state
    val load by rememberUpdatedState(controller.load)
    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    LaunchedEffect(screen.id) { state.loadInitial { load(it) } }

    // Requests the next page when the user scrolls near the end. Re-evaluated after every load,
    // so a page that doesn't fill the screen still triggers the next one.
    LaunchedEffect(lazyListState, state) {
        snapshotFlow {
            val lastVisible = lazyListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val nearEnd = lastVisible >= state.items.size - 1 - LOAD_MORE_THRESHOLD
            nearEnd && state.items.isNotEmpty() && state.hasMore && state.loadState == ListLoadState.Idle
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { state.loadMore { load(it) } }
    }

    PullToRefreshBox(
        isRefreshing = state.loadState == ListLoadState.Refreshing,
        onRefresh = { scope.launch { state.refresh { load(it) } } },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val loadState = state.loadState
            when {
                state.items.isNotEmpty() -> {
                    when (screen.layout) {
                        ListLayout.Cards -> items(state.items) { item ->
                            RenderListItemCard(item) {
                                onAction(item.action ?: Action.ItemClicked(screen.id, item.id))
                            }
                        }
                    }
                    footer(screen, loadState) { scope.launch { state.retry { load(it) } } }
                }
                loadState is ListLoadState.Error -> fullScreenItem {
                    Text(
                        text = screen.errorMessage,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { scope.launch { state.retry { load(it) } } }) {
                        Text(screen.retryText)
                    }
                }
                !state.hasMore && loadState == ListLoadState.Idle -> fullScreenItem {
                    Text(
                        text = screen.emptyMessage,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // First load (also covers the frame before LaunchedEffect starts it)
                loadState != ListLoadState.Refreshing -> fullScreenItem { CircularProgressIndicator() }
            }
        }
    }
}

private fun LazyListScope.footer(screen: ListScreen, loadState: ListLoadState, onRetry: () -> Unit) {
    when (loadState) {
        ListLoadState.LoadingMore -> item {
            Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }
        is ListLoadState.Error -> item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = screen.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetry) { Text(screen.retryText) }
            }
        }
        else -> Unit
    }
}

/** A single item filling the list viewport, so pull-to-refresh also works on empty/error states. */
private fun LazyListScope.fullScreenItem(content: @Composable () -> Unit) {
    item {
        Column(
            modifier = Modifier.fillParentMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun RenderListItemCard(item: ListItem, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item.imageUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.title, style = MaterialTheme.typography.titleMedium)
                item.subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            item.trailing?.let {
                Spacer(Modifier.width(8.dp))
                Text(text = it, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
