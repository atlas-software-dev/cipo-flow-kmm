package dev.atlassoftware.libs.cipoflow.compose

import dev.atlassoftware.libs.cipoflow.compose.state.ListLoadState
import dev.atlassoftware.libs.cipoflow.compose.state.ListState
import dev.atlassoftware.libs.cipoflow.core.model.list.ListItem
import dev.atlassoftware.libs.cipoflow.core.model.list.ListPage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ListStateTest {

    /** Fake backend: [total] items split in pages of [pageSize]; records requested pages. */
    private class FakeSource(private val total: Int = 5, private val pageSize: Int = 2) {
        val requested = mutableListOf<Int>()
        var failNext = false

        suspend fun load(page: Int): ListPage {
            requested += page
            if (failNext) {
                failNext = false
                error("boom")
            }
            val start = page * pageSize
            val end = minOf(start + pageSize, total)
            return ListPage((start until end).map { ListItem("$it", "Item $it") }, hasMore = end < total)
        }
    }

    private fun ListState.ids() = items.map { it.id }

    @Test
    fun initialLoadFetchesFirstPage() = runTest {
        val source = FakeSource()
        val state = ListState()

        state.loadInitial(source::load)

        assertEquals(listOf("0", "1"), state.ids())
        assertTrue(state.hasMore)
        assertEquals(ListLoadState.Idle, state.loadState)
    }

    @Test
    fun initialLoadRunsOnlyOnce() = runTest {
        val source = FakeSource()
        val state = ListState()

        state.loadInitial(source::load)
        state.loadInitial(source::load)

        assertEquals(listOf(0), source.requested)
    }

    @Test
    fun loadMoreAppendsPagesUntilTheEnd() = runTest {
        val source = FakeSource(total = 5, pageSize = 2)
        val state = ListState()

        state.loadInitial(source::load)
        state.loadMore(source::load)
        state.loadMore(source::load)
        state.loadMore(source::load) // no more pages: ignored

        assertEquals(listOf("0", "1", "2", "3", "4"), state.ids())
        assertFalse(state.hasMore)
        assertEquals(listOf(0, 1, 2), source.requested)
    }

    @Test
    fun loadMoreBeforeInitialLoadIsIgnored() = runTest {
        val source = FakeSource()
        ListState().loadMore(source::load)
        assertTrue(source.requested.isEmpty())
    }

    @Test
    fun emptyResultEndsTheList() = runTest {
        val state = ListState()
        state.loadInitial { ListPage(emptyList(), hasMore = false) }
        assertTrue(state.items.isEmpty())
        assertFalse(state.hasMore)
        assertEquals(ListLoadState.Idle, state.loadState)
    }

    @Test
    fun firstPageErrorCanBeRetried() = runTest {
        val source = FakeSource().apply { failNext = true }
        val state = ListState()

        state.loadInitial(source::load)
        val error = assertIs<ListLoadState.Error>(state.loadState)
        assertTrue(error.onFirstPage)
        assertEquals("boom", error.cause)
        assertTrue(state.items.isEmpty())

        state.retry(source::load)
        assertEquals(listOf("0", "1"), state.ids())
        assertEquals(ListLoadState.Idle, state.loadState)
    }

    @Test
    fun nextPageErrorKeepsItemsBlocksLoadMoreAndRetriesSamePage() = runTest {
        val source = FakeSource()
        val state = ListState()
        state.loadInitial(source::load)

        source.failNext = true
        state.loadMore(source::load)
        assertFalse(assertIs<ListLoadState.Error>(state.loadState).onFirstPage)
        assertEquals(listOf("0", "1"), state.ids())

        state.loadMore(source::load) // blocked until retry
        state.retry(source::load)

        assertEquals(listOf("0", "1", "2", "3"), state.ids())
        assertEquals(listOf(0, 1, 1), source.requested)
    }

    @Test
    fun refreshReplacesItemsAndRestartsPaging() = runTest {
        val source = FakeSource()
        val state = ListState()
        state.loadInitial(source::load)
        state.loadMore(source::load)

        state.refresh(source::load)
        assertEquals(listOf("0", "1"), state.ids())

        state.loadMore(source::load)
        assertEquals(listOf(0, 1, 0, 1), source.requested)
        assertEquals(listOf("0", "1", "2", "3"), state.ids())
    }

    @Test
    fun failedRefreshKeepsCurrentItems() = runTest {
        val source = FakeSource()
        val state = ListState()
        state.loadInitial(source::load)

        source.failNext = true
        state.refresh(source::load)

        assertEquals(listOf("0", "1"), state.ids())
        assertTrue(assertIs<ListLoadState.Error>(state.loadState).onFirstPage)
    }

    @Test
    fun retryWithoutErrorDoesNothing() = runTest {
        val source = FakeSource()
        val state = ListState()
        state.loadInitial(source::load)
        state.retry(source::load)
        assertEquals(listOf(0), source.requested)
    }

    @Test
    fun overlappingRequestsAreIgnored() = runTest {
        val gate = CompletableDeferred<Unit>()
        val requested = mutableListOf<Int>()
        val state = ListState()
        val slowLoad: suspend (Int) -> ListPage = { page ->
            requested += page
            gate.await()
            ListPage(listOf(ListItem("$page", "Item")), hasMore = true)
        }

        val job = launch { state.loadInitial(slowLoad) }
        runCurrent()
        assertEquals(ListLoadState.LoadingFirstPage, state.loadState)

        state.refresh(slowLoad)
        state.loadMore(slowLoad)
        gate.complete(Unit)
        job.join()

        assertEquals(listOf(0), requested)
        assertEquals(ListLoadState.Idle, state.loadState)
    }

    @Test
    fun cancelledLoadResetsStateSoItCanLoadAgain() = runTest {
        val state = ListState()
        val job = launch { state.loadInitial { CompletableDeferred<ListPage>().await() } }
        runCurrent()
        assertEquals(ListLoadState.LoadingFirstPage, state.loadState)

        job.cancel()
        job.join()
        assertEquals(ListLoadState.Idle, state.loadState)

        state.loadInitial { ListPage(listOf(ListItem("a", "A")), hasMore = false) }
        assertEquals(listOf("a"), state.ids())
    }
}
