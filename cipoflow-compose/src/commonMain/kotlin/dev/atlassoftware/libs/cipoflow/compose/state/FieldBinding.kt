package dev.atlassoftware.libs.cipoflow.compose.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.component.FormField

/** The current value, error and enabled state of a field, and how to change its value. */
internal class FieldBinding(
    val value: String,
    val error: String?,
    val isEnabled: Boolean,
    val onValueChange: (String) -> Unit,
)

/**
 * Binds a [FormField] to the screen state: inside a CipoFlow screen the value lives there
 * (collected on submit, kept across navigation); standalone usage falls back to local state.
 * Every change also dispatches [Action.InputChanged].
 */
@Composable
internal fun rememberFieldBinding(field: FormField, onAction: (Action) -> Unit): FieldBinding {
    val screenState = LocalScreenState.current
    var localValue by rememberSaveable(field.id, field.initialFieldValue) {
        mutableStateOf(field.initialFieldValue)
    }
    return FieldBinding(
        value = screenState?.valueOf(field.id) ?: localValue,
        error = screenState?.errors?.get(field.id),
        isEnabled = field.isEnabled && screenState?.isSubmitting != true && screenState?.isLoading != true,
        onValueChange = { newValue ->
            if (screenState != null) screenState.setValue(field.id, newValue) else localValue = newValue
            onAction(Action.InputChanged(field.id, newValue))
        },
    )
}
