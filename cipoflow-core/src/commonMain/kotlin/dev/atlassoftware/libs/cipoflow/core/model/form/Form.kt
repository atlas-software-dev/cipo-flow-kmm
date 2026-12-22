package dev.atlassoftware.libs.cipoflow.core.model.form

import dev.atlassoftware.libs.cipoflow.core.model.action.Action

/** Values of a screen's inputs, keyed by input id. */
typealias FormData = Map<String, String>

/** Outcome of [dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate.onSubmit]. */
sealed interface SubmitResult {
    /**
     * @param message optional feedback shown to the user.
     * @param then action executed after success; overrides `FormScreen.onSuccess` when set.
     */
    data class Success(val message: String? = null, val then: Action? = null) : SubmitResult

    /**
     * @param message optional feedback shown to the user.
     * @param fieldErrors error messages shown under the inputs, keyed by input id.
     */
    data class Error(
        val message: String? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
    ) : SubmitResult
}
