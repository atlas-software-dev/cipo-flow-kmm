package dev.atlassoftware.libs.cipoflow.core.delegate

import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.FormData
import dev.atlassoftware.libs.cipoflow.core.model.form.SubmitResult
import dev.atlassoftware.libs.cipoflow.core.model.list.ListPage

/**
 * The host app's entry point into CipoFlow's behavior.
 *
 * Screens and components are plain data; anything that needs the app (sending a form,
 * calling an API, analytics, custom navigation) goes through this delegate. All methods have
 * defaults, so implement only what you need.
 */
interface CipoFlowDelegate {

    /**
     * Called for every action before the library's default handling.
     *
     * @return `true` if the app handled the action (the library then does nothing),
     * `false` to let the library apply its default behavior.
     */
    fun onAction(action: Action): Boolean = false

    /**
     * Sends a validated form. Runs on the UI coroutine scope: switch dispatchers for
     * blocking work. Exceptions are reported as [SubmitResult.Error].
     *
     * @param formId the id given to [Action.Submit] (the screen id for a `FormScreen`).
     * @param data the input values, keyed by input id.
     */
    suspend fun onSubmit(formId: String, data: FormData): SubmitResult = SubmitResult.Success()

    /**
     * Loads one page of a `ListScreen`. Runs on the UI coroutine scope: switch dispatchers
     * for blocking work. Throwing shows the screen's error state with a retry button.
     *
     * @param listId the id of the `ListScreen`.
     * @param page zero-based page index.
     * @param pageSize the screen's configured page size.
     */
    suspend fun loadPage(listId: String, page: Int, pageSize: Int): ListPage =
        ListPage(items = emptyList(), hasMore = false)

    /**
     * Current values of a `SettingsScreen`, keyed by field id. Called every time the screen
     * opens; fields missing from the map keep their initial value.
     */
    suspend fun loadSettings(screenId: String): Map<String, String> = emptyMap()

    /**
     * Persists one setting right after the user changes it.
     *
     * @param key the field id.
     * @param value the new value ("true"/"false" for switches and checkboxes, the option value
     *   for selects and radio groups).
     * @return `true` if saved; `false` (or throwing) reverts the field and shows an error.
     */
    suspend fun onSettingChanged(screenId: String, key: String, value: String): Boolean = true
}
