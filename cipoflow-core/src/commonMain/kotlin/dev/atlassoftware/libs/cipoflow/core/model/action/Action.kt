package dev.atlassoftware.libs.cipoflow.core.model.action

/**
 * Actions triggered by components.
 *
 * The library applies a default behavior to the built-in actions. The host app can intercept
 * any of them (or handle [Custom]) through
 * [dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate.onAction].
 */
sealed class Action {
    data class Navigate(val screenId: String) : Action()
    data class ShowToast(val message: String) : Action()
    data class InputChanged(val id: String, val value: String) : Action()
    data object GoBack : Action()

    /**
     * Validates the inputs of the current screen and sends their values to
     * [dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate.onSubmit].
     *
     * @param formId identifies the form for the host app (usually the screen id).
     */
    data class Submit(val formId: String) : Action()

    /** App-defined action. The library ignores it: handle it in `CipoFlowDelegate.onAction`. */
    data class Custom(val name: String, val payload: Map<String, String> = emptyMap()) : Action()
}
