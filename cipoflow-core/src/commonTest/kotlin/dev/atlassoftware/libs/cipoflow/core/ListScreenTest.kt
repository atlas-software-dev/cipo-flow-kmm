package dev.atlassoftware.libs.cipoflow.core

import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.dsl.listScreen
import dev.atlassoftware.libs.cipoflow.core.model.form.initialFormData
import dev.atlassoftware.libs.cipoflow.core.model.form.inputs
import dev.atlassoftware.libs.cipoflow.core.model.form.validate
import dev.atlassoftware.libs.cipoflow.core.model.list.ListItem
import dev.atlassoftware.libs.cipoflow.core.model.list.ListPage
import dev.atlassoftware.libs.cipoflow.core.model.screen.CellAlignment
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListLayout
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.TableColumn
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ListScreenTest {

    @Test
    fun dslUsesDefaults() {
        assertEquals(ListScreen(id = "items", title = ""), listScreen("items") {})
        val defaults = listScreen("items") {}
        assertEquals(ListLayout.Cards, defaults.layout)
        assertEquals(20, defaults.pageSize)
    }

    @Test
    fun dslStoresAllProperties() {
        val screen = listScreen("products") {
            title = "Products"
            pageSize = 15
            emptyMessage = "Nothing"
            errorMessage = "Oops"
            retryText = "Again"
            cards()
        }
        assertEquals(ListScreen("products", "Products", ListLayout.Cards, 15, "Nothing", "Oops", "Again"), screen)
    }

    @Test
    fun dslRejectsNonPositivePageSize() {
        assertFailsWith<IllegalArgumentException> { listScreen("x") { pageSize = 0 } }
    }

    @Test
    fun dslTableBuildsColumnsInOrder() {
        val screen = listScreen("orders") {
            table {
                column("Order", width = 90)
                column("Total", alignment = CellAlignment.End)
            }
        }
        assertEquals(
            ListLayout.Table(
                listOf(
                    TableColumn("Order", 90, CellAlignment.Start),
                    TableColumn("Total", 120, CellAlignment.End),
                )
            ),
            screen.layout
        )
    }

    @Test
    fun lastLayoutCallWins() {
        val screen = listScreen("x") {
            table { column("A") }
            cards()
        }
        assertEquals(ListLayout.Cards, screen.layout)
    }

    @Test
    fun tableRejectsNoColumnsAndInvalidWidths() {
        assertFailsWith<IllegalArgumentException> { listScreen("x") { table { } } }
        assertFailsWith<IllegalArgumentException> { TableColumn("A", width = 0) }
        assertFailsWith<IllegalArgumentException> { ListLayout.Table(emptyList()) }
    }

    @Test
    fun listScreenHasNoInputs() {
        val screen = listScreen("x") {}
        assertTrue(screen.inputs().isEmpty())
        assertTrue(screen.initialFormData().isEmpty())
        assertTrue(screen.validate(emptyMap()).isEmpty())
    }

    @Test
    fun listItemDefaults() {
        val item = ListItem(id = "1", title = "One")
        assertNull(item.subtitle)
        assertNull(item.description)
        assertNull(item.imageUrl)
        assertNull(item.trailing)
        assertNull(item.action)
        assertTrue(item.cells.isEmpty())
    }

    @Test
    fun itemClickedActionComparesByValue() {
        assertEquals(Action.ItemClicked("list", "1"), Action.ItemClicked("list", "1"))
    }

    @Test
    fun delegateDefaultLoadsAnEmptyLastPage() {
        val delegate = object : CipoFlowDelegate {}
        var result: Result<ListPage>? = null
        suspend { delegate.loadPage("list", 0, 20) }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        assertEquals(ListPage(emptyList(), hasMore = false), result?.getOrThrow())
    }
}
