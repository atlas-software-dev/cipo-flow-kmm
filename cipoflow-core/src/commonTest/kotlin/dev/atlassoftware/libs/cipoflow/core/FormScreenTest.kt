package dev.atlassoftware.libs.cipoflow.core

import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.DEFAULT_REQUIRED_FIELD_MESSAGE
import dev.atlassoftware.libs.cipoflow.core.model.form.initialFormData
import dev.atlassoftware.libs.cipoflow.core.model.form.fields
import dev.atlassoftware.libs.cipoflow.core.model.form.validate
import dev.atlassoftware.libs.cipoflow.core.model.dsl.formScreen
import dev.atlassoftware.libs.cipoflow.core.model.dsl.screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormScreenTest {

    private val form = formScreen("sign_up") {
        title = "Sign up"
        submitText = "Send"
        requiredFieldMessage = "Mandatory"
        section("personal") {
            title = "Personal data"
            fields {
                input("name") { label = "Name"; isRequired = true }
                input("nickname") { initialValue = "neo" }
            }
        }
        section("extra") {
            fields {
                text("hint", "Optional fields")
                input("locked") { isRequired = true; isEnabled = false }
            }
        }
        onSuccess(Action.GoBack)
    }

    @Test
    fun dslBuildsSectionsAndSettings() {
        assertEquals("Sign up", form.title)
        assertEquals("Send", form.submitText)
        assertEquals(Action.GoBack, form.onSuccess)
        assertEquals(listOf("personal", "extra"), form.sections.map { it.id })
        assertEquals("Personal data", form.sections[0].title)
        assertEquals(null, form.sections[1].title)
        assertEquals(2, form.sections[1].items.size)
    }

    @Test
    fun inputsAreCollectedFromAllSections() {
        assertEquals(listOf("name", "nickname", "locked"), form.fields().map { it.id })
        assertEquals(mapOf("name" to "", "nickname" to "neo", "locked" to ""), form.initialFormData())
    }

    @Test
    fun validationFlagsOnlyEnabledRequiredBlankInputs() {
        assertEquals(mapOf("name" to "Mandatory"), form.validate(form.initialFormData()))
        assertEquals(mapOf("name" to "Mandatory"), form.validate(mapOf("name" to "   ")))
        assertTrue(form.validate(mapOf("name" to "Ana")).isEmpty())
    }

    @Test
    fun contentScreenInputsInsideSectionsAreFound() {
        val content = screen("home") {
            content {
                input("top") { isRequired = true }
                section("box") { items { input("nested") { initialValue = "x" } } }
            }
        }
        assertEquals(mapOf("top" to "", "nested" to "x"), content.initialFormData())
        assertEquals(mapOf("top" to DEFAULT_REQUIRED_FIELD_MESSAGE), content.validate(content.initialFormData()))
    }
}
