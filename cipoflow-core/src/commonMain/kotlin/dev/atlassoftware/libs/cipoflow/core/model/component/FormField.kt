package dev.atlassoftware.libs.cipoflow.core.model.component

/**
 * A component that holds a value the user can edit. Its value is stored in the screen state
 * (as a String, keyed by [id]), validated on submit and sent to `CipoFlowDelegate.onSubmit`.
 */
sealed interface FormField : ScreenComponent {
    val isRequired: Boolean
    val isEnabled: Boolean

    /** The value before the user changes anything. */
    val initialFieldValue: String

    /** Whether [value] counts as "not filled" for the required-field check. */
    fun isEmptyValue(value: String?): Boolean = value.isNullOrBlank()
}

/** An option of a [Select] or [RadioGroup]: [value] is stored and sent, [label] is shown. */
data class SelectOption(val value: String, val label: String)

/**
 * A checkbox. Value: `"true"` or `"false"`.
 * When [isRequired], it must be checked (e.g. accepting terms).
 */
data class Checkbox(
    override val id: String,
    val label: String,
    val initialChecked: Boolean = false,
    override val isRequired: Boolean = false,
    override val isEnabled: Boolean = true,
) : FormField {
    override val initialFieldValue: String get() = initialChecked.toString()
    override fun isEmptyValue(value: String?): Boolean = value != "true"
}

/** An on/off switch with an optional description. Value: `"true"` or `"false"`. */
data class Switch(
    override val id: String,
    val label: String,
    val description: String? = null,
    val initialChecked: Boolean = false,
    override val isEnabled: Boolean = true,
) : FormField {
    override val isRequired: Boolean get() = false
    override val initialFieldValue: String get() = initialChecked.toString()
}

/** A dropdown to pick one of [options]. Value: the chosen option's `value` (empty if none). */
data class Select(
    override val id: String,
    val label: String? = null,
    val options: List<SelectOption>,
    val placeholder: String? = null,
    val initialValue: String = "",
    override val isRequired: Boolean = false,
    override val isEnabled: Boolean = true,
) : FormField {
    override val initialFieldValue: String get() = initialValue
}

/** A group of radio buttons to pick one of [options]. Value: the chosen option's `value`. */
data class RadioGroup(
    override val id: String,
    val label: String? = null,
    val options: List<SelectOption>,
    val initialValue: String = "",
    override val isRequired: Boolean = false,
    override val isEnabled: Boolean = true,
) : FormField {
    override val initialFieldValue: String get() = initialValue
}
