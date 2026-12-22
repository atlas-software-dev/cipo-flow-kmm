package org.example.poke

import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.FormData
import dev.atlassoftware.libs.cipoflow.core.model.form.SubmitResult
import dev.atlassoftware.libs.cipoflow.core.model.list.ListItem
import dev.atlassoftware.libs.cipoflow.core.model.list.ListPage
import kotlinx.coroutines.delay

/** Sample host behavior: handles custom actions and simulates a form submission request. */
object SampleDelegate : CipoFlowDelegate {

    private const val TOTAL_PRODUCTS = 40
    private var failedOnce = false

    override fun onAction(action: Action): Boolean = when (action) {
        is Action.Custom -> {
            println("Custom action '${action.name}' with payload ${action.payload}")
            true
        }
        is Action.ItemClicked -> {
            println("Item '${action.itemId}' clicked in list '${action.listId}'")
            true
        }
        else -> false
    }

    override suspend fun loadPage(listId: String, page: Int, pageSize: Int): ListPage {
        delay(800) // simulates a network call
        // Fails the second page once, to show the retry footer
        if (page == 1 && !failedOnce) {
            failedOnce = true
            error("Simulated network error")
        }
        val start = page * pageSize
        val end = minOf(start + pageSize, TOTAL_PRODUCTS)
        val items = (start until end).map { index ->
            ListItem(
                id = "product_$index",
                title = "Product #${index + 1}",
                subtitle = "Category ${index % 4 + 1}",
                description = "A short description of product ${index + 1}, loaded from page ${page + 1}.",
                imageUrl = "https://picsum.photos/seed/cipo$index/200",
                trailing = "R$ ${(index + 1) * 10},00",
            )
        }
        return ListPage(items = items, hasMore = end < TOTAL_PRODUCTS)
    }

    override suspend fun onSubmit(formId: String, data: FormData): SubmitResult {
        delay(1_000) // simulates a network call
        val email = data["user_email"].orEmpty()
        return if ("@" !in email) {
            SubmitResult.Error(
                message = "Please fix the highlighted fields",
                fieldErrors = mapOf("user_email" to "Invalid email address")
            )
        } else {
            SubmitResult.Success(message = "Thanks, ${data["full_name"]}! Form submitted.")
        }
    }
}
