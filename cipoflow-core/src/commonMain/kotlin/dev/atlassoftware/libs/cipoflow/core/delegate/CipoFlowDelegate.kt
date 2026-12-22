package dev.atlassoftware.libs.cipoflow.core.delegate

import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.FormData
import dev.atlassoftware.libs.cipoflow.core.model.form.SubmitResult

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
}
