package dev.atlassoftware.libs.cipoflow.core.model.form

import dev.atlassoftware.libs.cipoflow.core.model.component.Input
import dev.atlassoftware.libs.cipoflow.core.model.component.ScreenComponent
import dev.atlassoftware.libs.cipoflow.core.model.component.Section
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.Screen
import dev.atlassoftware.libs.cipoflow.core.model.screen.ScreenDefinition

const val DEFAULT_REQUIRED_FIELD_MESSAGE = "Required field"

/** All [Input] components of the list, including the ones nested in sections. */
fun List<ScreenComponent>.inputs(): List<Input> = flatMap { component ->
    when (component) {
        is Input -> listOf(component)
        is Section -> component.items.inputs()
        else -> emptyList()
    }
}

/** All [Input] components of the screen. */
fun Screen.inputs(): List<Input> = when (this) {
    is ScreenDefinition -> content.inputs()
    is FormScreen -> sections.flatMap { it.items }.inputs()
    is ListScreen -> emptyList()
}

/** The starting values of the screen's inputs. */
fun Screen.initialFormData(): FormData = inputs().associate { it.id to it.initialValue }

/**
 * Checks the required (and enabled) inputs.
 *
 * @return error messages keyed by input id; empty when the data is valid.
 */
fun Screen.validate(
    data: FormData,
    requiredMessage: String = (this as? FormScreen)?.requiredFieldMessage ?: DEFAULT_REQUIRED_FIELD_MESSAGE,
): Map<String, String> = inputs()
    .filter { it.isRequired && it.isEnabled && data[it.id].isNullOrBlank() }
    .associate { it.id to requiredMessage }
