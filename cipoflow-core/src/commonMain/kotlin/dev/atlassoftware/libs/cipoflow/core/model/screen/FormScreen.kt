package dev.atlassoftware.libs.cipoflow.core.model.screen

import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.component.ScreenComponent
import dev.atlassoftware.libs.cipoflow.core.model.form.DEFAULT_REQUIRED_FIELD_MESSAGE

/**
 * A screen dedicated to data entry: fields grouped in sections plus a submit button.
 *
 * On submit the library validates the required inputs and calls
 * `CipoFlowDelegate.onSubmit(id, data)`. Field errors returned by the delegate are shown
 * under the matching inputs.
 *
 * @property onSuccess action executed after a successful submit (e.g. [Action.GoBack]).
 * @property requiredFieldMessage error shown under empty required inputs.
 */
data class FormScreen(
    override val id: String,
    override val title: String,
    val sections: List<FormSection>,
    val submitText: String = "Submit",
    val onSuccess: Action? = null,
    val requiredFieldMessage: String = DEFAULT_REQUIRED_FIELD_MESSAGE,
) : Screen

/**
 * A group of fields inside a [FormScreen].
 *
 * @property items the fields (inputs) and any supporting component (text, spacer, ...).
 */
data class FormSection(
    val id: String,
    val title: String? = null,
    val description: String? = null,
    val items: List<ScreenComponent>,
)
