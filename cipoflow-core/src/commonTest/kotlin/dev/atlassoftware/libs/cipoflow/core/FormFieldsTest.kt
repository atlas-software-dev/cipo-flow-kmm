package dev.atlassoftware.libs.cipoflow.core

import dev.atlassoftware.libs.cipoflow.core.model.component.Checkbox
import dev.atlassoftware.libs.cipoflow.core.model.component.RadioGroup
import dev.atlassoftware.libs.cipoflow.core.model.component.Select
import dev.atlassoftware.libs.cipoflow.core.model.component.SelectOption
import dev.atlassoftware.libs.cipoflow.core.model.component.Switch
import dev.atlassoftware.libs.cipoflow.core.model.dsl.formScreen
import dev.atlassoftware.libs.cipoflow.core.model.dsl.screen
import dev.atlassoftware.libs.cipoflow.core.model.form.fields
import dev.atlassoftware.libs.cipoflow.core.model.form.initialFormData
import dev.atlassoftware.libs.cipoflow.core.model.form.validate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FormFieldsTest {

    private val form = formScreen("prefs") {
        requiredFieldMessage = "Required"
        section("main") {
            fields {
                input("name") {}
                select("country") {
                    label = "Country"
                    placeholder = "Pick one"
                    isRequired = true
                    option("br", "Brazil")
                    option("pt")
                }
                radioGroup("plan") {
                    label = "Plan"
                    option("free", "Free")
                    option("pro", "Pro")
                    initialValue = "free"
                    isRequired = true
                }
                switch("news") {
                    label = "Newsletter"
                    description = "Weekly"
                    initialChecked = true
                }
                section("nested") {
                    items {
                        checkbox("terms") {
                            label = "I accept"
                            isRequired = true
                        }
                    }
                }
            }
        }
    }

    @Test
    fun dslBuildsEveryFieldType() {
        val items = form.sections.single().items
        assertEquals(
            Select("country", "Country", listOf(SelectOption("br", "Brazil"), SelectOption("pt", "pt")), "Pick one", "", true, true),
            items[1]
        )
        assertEquals(RadioGroup("plan", "Plan", listOf(SelectOption("free", "Free"), SelectOption("pro", "Pro")), "free", true, true), items[2])
        assertEquals(Switch("news", "Newsletter", "Weekly", initialChecked = true), items[3])
    }

    @Test
    fun fieldsAreCollectedInOrderIncludingNestedOnes() {
        assertEquals(listOf("name", "country", "plan", "news", "terms"), form.fields().map { it.id })
    }

    @Test
    fun initialValuesUseEachFieldsRepresentation() {
        assertEquals(
            mapOf("name" to "", "country" to "", "plan" to "free", "news" to "true", "terms" to "false"),
            form.initialFormData()
        )
    }

    @Test
    fun requiredCheckboxMustBeCheckedAndRequiredSelectMustHaveAValue() {
        assertEquals(
            mapOf("country" to "Required", "terms" to "Required"),
            form.validate(form.initialFormData())
        )
        val filled = form.initialFormData() + mapOf("country" to "pt", "terms" to "true")
        assertTrue(form.validate(filled).isEmpty())
    }

    @Test
    fun requiredRadioGroupWithoutSelectionFails() {
        val data = form.initialFormData() + mapOf("country" to "br", "terms" to "true", "plan" to "")
        assertEquals(mapOf("plan" to "Required"), form.validate(data))
    }

    @Test
    fun switchIsNeverRequired() {
        val switch = Switch("s", "S")
        assertFalse(switch.isRequired)
        assertEquals("false", switch.initialFieldValue)
    }

    @Test
    fun checkboxEmptinessDependsOnBeingChecked() {
        val checkbox = Checkbox("c", "C", isRequired = true)
        assertTrue(checkbox.isEmptyValue("false"))
        assertTrue(checkbox.isEmptyValue(null))
        assertFalse(checkbox.isEmptyValue("true"))
    }

    @Test
    fun disabledRequiredFieldsAreNotValidated() {
        val s = screen("s") { content { checkbox("c") { isRequired = true; isEnabled = false } } }
        assertTrue(s.validate(s.initialFormData()).isEmpty())
    }

    @Test
    fun optionsAreValidated() {
        assertFailsWith<IllegalArgumentException> { screen("s") { content { select("x") { } } } }
        assertFailsWith<IllegalArgumentException> {
            screen("s") { content { radioGroup("x") { option("a"); option("a") } } }
        }
        assertFailsWith<IllegalArgumentException> {
            screen("s") { content { select("x") { option("a"); initialValue = "b" } } }
        }
    }
}
