package dev.atlassoftware.libs.cipoflow.core.model.form

import dev.atlassoftware.libs.cipoflow.core.model.component.FormField
import dev.atlassoftware.libs.cipoflow.core.model.component.ScreenComponent
import dev.atlassoftware.libs.cipoflow.core.model.component.Section
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.Screen
import dev.atlassoftware.libs.cipoflow.core.model.screen.ScreenDefinition
import dev.atlassoftware.libs.cipoflow.core.model.screen.SettingsScreen

const val DEFAULT_REQUIRED_FIELD_MESSAGE = "Required field"

/** All [FormField]s of the list (inputs, checkboxes, selects...), including the ones nested in sections. */
fun List<ScreenComponent>.fields(): List<FormField> = flatMap { component ->
    when (component) {
        is FormField -> listOf(component)
        is Section -> component.items.fields()
        else -> emptyList()
    }
}

/** All [FormField]s of the screen. */
fun Screen.fields(): List<FormField> = when (this) {
    is ScreenDefinition -> content.fields()
    is FormScreen -> sections.flatMap { it.items }.fields()
    is ListScreen -> emptyList()
    is SettingsScreen -> groups.flatMap { it.items }.fields()
}

/** The starting values of the screen's fields. */
fun Screen.initialFormData(): FormData = fields().associate { it.id to it.initialFieldValue }

/**
 * Checks the required (and enabled) fields. What counts as empty depends on the field
 * (e.g. an unchecked required checkbox).
 *
 * @return error messages keyed by field id; empty when the data is valid.
 */
fun Screen.validate(
    data: FormData,
    requiredMessage: String = (this as? FormScreen)?.requiredFieldMessage ?: DEFAULT_REQUIRED_FIELD_MESSAGE,
): Map<String, String> = fields()
    .filter { it.isRequired && it.isEnabled && it.isEmptyValue(data[it.id]) }
    .associate { it.id to requiredMessage }
