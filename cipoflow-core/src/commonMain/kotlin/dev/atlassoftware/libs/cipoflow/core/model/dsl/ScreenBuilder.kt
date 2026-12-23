package dev.atlassoftware.libs.cipoflow.core.model.dsl

import dev.atlassoftware.libs.cipoflow.core.model.component.Button
import dev.atlassoftware.libs.cipoflow.core.model.component.Checkbox
import dev.atlassoftware.libs.cipoflow.core.model.component.InfoRow
import dev.atlassoftware.libs.cipoflow.core.model.component.LinkRow
import dev.atlassoftware.libs.cipoflow.core.model.screen.SettingsGroup
import dev.atlassoftware.libs.cipoflow.core.model.screen.SettingsScreen
import dev.atlassoftware.libs.cipoflow.core.model.component.RadioGroup
import dev.atlassoftware.libs.cipoflow.core.model.component.Select
import dev.atlassoftware.libs.cipoflow.core.model.component.SelectOption
import dev.atlassoftware.libs.cipoflow.core.model.component.Switch
import dev.atlassoftware.libs.cipoflow.core.model.component.Image
import dev.atlassoftware.libs.cipoflow.core.model.component.ImageAlignment
import dev.atlassoftware.libs.cipoflow.core.model.component.Input
import dev.atlassoftware.libs.cipoflow.core.model.component.InputType
import dev.atlassoftware.libs.cipoflow.core.model.component.ScaleType
import dev.atlassoftware.libs.cipoflow.core.model.component.ScreenComponent
import dev.atlassoftware.libs.cipoflow.core.model.component.Section
import dev.atlassoftware.libs.cipoflow.core.model.component.Spacer
import dev.atlassoftware.libs.cipoflow.core.model.component.Text
import dev.atlassoftware.libs.cipoflow.core.model.form.DEFAULT_REQUIRED_FIELD_MESSAGE
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormSection
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListLayout
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.CellAlignment
import dev.atlassoftware.libs.cipoflow.core.model.screen.TableColumn
import dev.atlassoftware.libs.cipoflow.core.model.screen.ScreenDefinition
import dev.atlassoftware.libs.cipoflow.core.model.action.Action as UiAction

/**
 * DslMarker to prevent improper nesting of DSL builders.
 * For example, you shouldn't be able to define a `screen` inside another `screen`.
 */
@DslMarker
annotation class ScreenDsl

/**
 * The main entry point for the DSL. Creates a [ScreenDefinition].
 *
 * Usage:
 * val homeScreen = screen("home") {
 * title = "Home"
 * content { ... }
 * }
 */
fun screen(id: String, block: ScreenBuilder.() -> Unit): ScreenDefinition {
    return ScreenBuilder(id).apply(block).build()
}

@ScreenDsl
class ScreenBuilder(private val id: String) {
    var title: String = ""
    private val components = mutableListOf<ScreenComponent>()

    /** Defines the body of the screen. */
    fun content(block: ContentBuilder.() -> Unit) {
        components.addAll(ContentBuilder().apply(block).build())
    }

    fun build(): ScreenDefinition = ScreenDefinition(id, title, components)
}

@ScreenDsl
class ContentBuilder {
    private val components = mutableListOf<ScreenComponent>()

    /** Adds a section to the content. */
    fun section(id: String, block: SectionBuilder.() -> Unit) {
        components.add(SectionBuilder(id).apply(block).build())
    }

    /** Adds a button to the content. */
    fun button(id: String, block: ButtonBuilder.() -> Unit) {
        components.add(ButtonBuilder(id).apply(block).build())
    }

    /** Adds a simple text component. */
    fun text(id: String, text: String) {
        components.add(Text(id, text))
    }

    /** Adds vertical spacing. */
    fun spacer(id: String, heightInDp: Int) {
        components.add(Spacer(id, heightInDp))
    }

    /** Adds an image component. */
    fun image(id: String, block: ImageBuilder.() -> Unit) {
        components.add(ImageBuilder(id).apply(block).build())
    }

    /** Adds an input component using a builder. */
    fun input(id: String, block: InputBuilder.() -> Unit) {
        components.add(InputBuilder(id).apply(block).build())
    }

    /** Adds a simple text input component. */
    fun textInput(
        id: String,
        label: String? = null,
        placeholder: String? = null,
        initialValue: String = ""
    ) {
        components.add(
            Input(
                id = id,
                label = label,
                placeholder = placeholder,
                initialValue = initialValue
            )
        )
    }

    /** Adds a checkbox; when required it must be checked. Value: "true"/"false". */
    fun checkbox(id: String, block: CheckboxBuilder.() -> Unit) {
        components.add(CheckboxBuilder(id).apply(block).build())
    }

    /** Adds an on/off switch. Value: "true"/"false". */
    fun switch(id: String, block: SwitchBuilder.() -> Unit) {
        components.add(SwitchBuilder(id).apply(block).build())
    }

    /** Adds a dropdown. Value: the chosen option's value. */
    fun select(id: String, block: SelectBuilder.() -> Unit) {
        components.add(SelectBuilder(id).apply(block).build())
    }

    /** Adds a group of radio buttons. Value: the chosen option's value. */
    fun radioGroup(id: String, block: RadioGroupBuilder.() -> Unit) {
        components.add(RadioGroupBuilder(id).apply(block).build())
    }

    /** Adds a clickable row (title, summary, chevron) that runs [LinkRowBuilder.onClick]. */
    fun linkRow(id: String, block: LinkRowBuilder.() -> Unit) {
        components.add(LinkRowBuilder(id).apply(block).build())
    }

    /** Adds a read-only row showing [title] and [value]. */
    fun infoRow(id: String, title: String, value: String) {
        components.add(InfoRow(id, title, value))
    }

    fun build(): List<ScreenComponent> = components.toList()
}

@ScreenDsl
class SectionBuilder(private val id: String) {
    var title: String = ""
    private val itemsBuilder = ContentBuilder()

    /** Defines the components inside this section. */
    fun items(block: ContentBuilder.() -> Unit) {
        itemsBuilder.apply(block)
    }

    fun build(): Section = Section(id, title, itemsBuilder.build())
}

@ScreenDsl
class ButtonBuilder(private val id: String) {
    var text: String = ""
    var action: UiAction? = null

    /** Sets the action to be performed when the button is clicked. */
    fun onClick(action: UiAction) {
        this.action = action
    }

    fun build(): Button = Button(id, text, action)
}

@ScreenDsl
class ImageBuilder(private val id: String) {
    var url: String = ""
    var contentDescription: String? = null
    var scaleType: ScaleType = ScaleType.Fit
    var cornerRadius: Int = 0
    var width: Int? = null
    var height: Int? = null
    var alignment: ImageAlignment = ImageAlignment.Center

    fun build(): Image = Image(
        id = id,
        url = url,
        contentDescription = contentDescription,
        scaleType = scaleType,
        cornerRadius = cornerRadius,
        width = width,
        height = height,
        alignment = alignment
    )
}

@ScreenDsl
class InputBuilder(private val id: String) {
    var label: String? = null
    var placeholder: String? = null
    var initialValue: String = ""
    var inputType: InputType = InputType.Text()
    var isRequired: Boolean = false
    var isEnabled: Boolean = true
    var isReadOnly: Boolean = false
    var errorMessage: String? = null
    var helperText: String? = null
    var onValueChangeAction: UiAction? = null

    /** Sets the input type to Text with custom parameters. */
    fun textType(
        isSingleLine: Boolean = true,
        maxLines: Int = 1,
        isPassword: Boolean = false
    ) {
        inputType = InputType.Text(
            isSingleLine = isSingleLine,
            maxLines = maxLines,
            isPassword = isPassword
        )
    }

    /** Sets the input type to Number (integer or decimal). */
    fun numberType(isDecimal: Boolean = false) {
        inputType = InputType.Number(isDecimal = isDecimal)
    }

    /** Sets the input type to Date with optional format. */
    fun dateType(format: String = "yyyy-MM-dd") {
        inputType = InputType.Date(format = format)
    }

    fun build(): Input = Input(
        id = id,
        label = label,
        placeholder = placeholder,
        initialValue = initialValue,
        inputType = inputType,
        isRequired = isRequired,
        isEnabled = isEnabled,
        isReadOnly = isReadOnly,
        errorMessage = errorMessage,
        helperText = helperText,
        onValueChangeAction = onValueChangeAction
    )
}

/**
 * Creates a [FormScreen]: fields grouped in sections plus a submit button.
 *
 * Usage:
 * val signUp = formScreen("sign_up") {
 *     title = "Sign up"
 *     section("personal") {
 *         title = "Personal data"
 *         fields { input("name") { label = "Name"; isRequired = true } }
 *     }
 *     onSuccess(Action.GoBack)
 * }
 */
fun formScreen(id: String, block: FormScreenBuilder.() -> Unit): FormScreen {
    return FormScreenBuilder(id).apply(block).build()
}

@ScreenDsl
class FormScreenBuilder(private val id: String) {
    var title: String = ""
    var submitText: String = "Submit"
    var requiredFieldMessage: String = DEFAULT_REQUIRED_FIELD_MESSAGE
    private var onSuccess: UiAction? = null
    private val sections = mutableListOf<FormSection>()

    /** Adds a group of fields. */
    fun section(id: String, block: FormSectionBuilder.() -> Unit) {
        sections.add(FormSectionBuilder(id).apply(block).build())
    }

    /** Action executed after a successful submit (e.g. `Action.GoBack`). */
    fun onSuccess(action: UiAction) {
        onSuccess = action
    }

    fun build(): FormScreen = FormScreen(
        id = id,
        title = title,
        sections = sections.toList(),
        submitText = submitText,
        onSuccess = onSuccess,
        requiredFieldMessage = requiredFieldMessage,
    )
}

@ScreenDsl
class FormSectionBuilder(private val id: String) {
    var title: String? = null
    var description: String? = null
    private val itemsBuilder = ContentBuilder()

    /** Defines the fields (and supporting components) of this section. */
    fun fields(block: ContentBuilder.() -> Unit) {
        itemsBuilder.apply(block)
    }

    fun build(): FormSection = FormSection(id, title, description, itemsBuilder.build())
}

/**
 * Creates a [ListScreen] whose items are loaded by `CipoFlowDelegate.loadPage`.
 *
 * Usage:
 * val products = listScreen("products") {
 *     title = "Products"
 *     pageSize = 15
 *     emptyMessage = "No products yet"
 * }
 */
fun listScreen(id: String, block: ListScreenBuilder.() -> Unit): ListScreen {
    return ListScreenBuilder(id).apply(block).build()
}

@ScreenDsl
class ListScreenBuilder(private val id: String) {
    var title: String = ""
    var layout: ListLayout = ListLayout.Cards
    var pageSize: Int = 20
    var emptyMessage: String = "No items"
    var errorMessage: String = "Could not load the items"
    var retryText: String = "Try again"

    /** Shows one card per item (the default layout). */
    fun cards() {
        layout = ListLayout.Cards
    }

    /** Shows the items as a table; each item's `cells` fill the columns in order. */
    fun table(block: TableBuilder.() -> Unit) {
        layout = ListLayout.Table(TableBuilder().apply(block).build())
    }

    fun build(): ListScreen {
        require(pageSize > 0) { "pageSize must be positive, was $pageSize" }
        return ListScreen(id, title, layout, pageSize, emptyMessage, errorMessage, retryText)
    }
}

@ScreenDsl
class TableBuilder {
    private val columns = mutableListOf<TableColumn>()

    /**
     * Adds a column.
     * @param width minimum width in dp.
     */
    fun column(title: String, width: Int = 120, alignment: CellAlignment = CellAlignment.Start) {
        columns.add(TableColumn(title, width, alignment))
    }

    fun build(): List<TableColumn> = columns.toList()
}

@ScreenDsl
class CheckboxBuilder(private val id: String) {
    var label: String = ""
    var initialChecked: Boolean = false
    var isRequired: Boolean = false
    var isEnabled: Boolean = true

    fun build(): Checkbox = Checkbox(id, label, initialChecked, isRequired, isEnabled)
}

@ScreenDsl
class SwitchBuilder(private val id: String) {
    var label: String = ""
    var description: String? = null
    var initialChecked: Boolean = false
    var isEnabled: Boolean = true

    fun build(): Switch = Switch(id, label, description, initialChecked, isEnabled)
}

/** Shared option list for [SelectBuilder] and [RadioGroupBuilder]. */
@ScreenDsl
abstract class OptionsBuilder {
    protected val options = mutableListOf<SelectOption>()

    /** Adds an option; [label] defaults to the [value]. */
    fun option(value: String, label: String = value) {
        options.add(SelectOption(value, label))
    }

    protected fun validatedOptions(id: String, initialValue: String): List<SelectOption> {
        require(options.isNotEmpty()) { "'$id' needs at least one option" }
        require(options.map { it.value }.toSet().size == options.size) { "'$id' has duplicated option values" }
        require(initialValue.isEmpty() || options.any { it.value == initialValue }) {
            "'$id' initialValue '$initialValue' is not one of its options"
        }
        return options.toList()
    }
}

@ScreenDsl
class SelectBuilder(private val id: String) : OptionsBuilder() {
    var label: String? = null
    var placeholder: String? = null
    var initialValue: String = ""
    var isRequired: Boolean = false
    var isEnabled: Boolean = true

    fun build(): Select = Select(
        id = id,
        label = label,
        options = validatedOptions(id, initialValue),
        placeholder = placeholder,
        initialValue = initialValue,
        isRequired = isRequired,
        isEnabled = isEnabled,
    )
}

@ScreenDsl
class RadioGroupBuilder(private val id: String) : OptionsBuilder() {
    var label: String? = null
    var initialValue: String = ""
    var isRequired: Boolean = false
    var isEnabled: Boolean = true

    fun build(): RadioGroup = RadioGroup(
        id = id,
        label = label,
        options = validatedOptions(id, initialValue),
        initialValue = initialValue,
        isRequired = isRequired,
        isEnabled = isEnabled,
    )
}

@ScreenDsl
class LinkRowBuilder(private val id: String) {
    var title: String = ""
    var summary: String? = null
    private var action: UiAction? = null

    /** Action run when the row is clicked. */
    fun onClick(action: UiAction) {
        this.action = action
    }

    fun build(): LinkRow = LinkRow(id, title, summary, action)
}

/**
 * Creates a [SettingsScreen]: groups of fields saved on every change through the delegate.
 *
 * Usage:
 * val settings = settingsScreen("settings") {
 *     title = "Settings"
 *     group("appearance") {
 *         title = "Appearance"
 *         items { switch("dark_mode") { label = "Dark mode" } }
 *     }
 * }
 */
fun settingsScreen(id: String, block: SettingsScreenBuilder.() -> Unit): SettingsScreen {
    return SettingsScreenBuilder(id).apply(block).build()
}

@ScreenDsl
class SettingsScreenBuilder(private val id: String) {
    var title: String = ""
    var saveErrorMessage: String = "Could not save the setting"
    var loadErrorMessage: String = "Could not load the settings"
    private val groups = mutableListOf<SettingsGroup>()

    /** Adds a titled group of settings. */
    fun group(id: String, block: SettingsGroupBuilder.() -> Unit) {
        groups.add(SettingsGroupBuilder(id).apply(block).build())
    }

    fun build(): SettingsScreen = SettingsScreen(id, title, groups.toList(), saveErrorMessage, loadErrorMessage)
}

@ScreenDsl
class SettingsGroupBuilder(private val id: String) {
    var title: String? = null
    private val itemsBuilder = ContentBuilder()

    /** Defines the settings (fields and rows) of this group. */
    fun items(block: ContentBuilder.() -> Unit) {
        itemsBuilder.apply(block)
    }

    fun build(): SettingsGroup = SettingsGroup(id, title, itemsBuilder.build())
}
