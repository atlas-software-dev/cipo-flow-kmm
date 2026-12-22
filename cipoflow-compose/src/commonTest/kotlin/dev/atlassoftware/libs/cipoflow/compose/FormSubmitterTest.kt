package dev.atlassoftware.libs.cipoflow.compose

import dev.atlassoftware.libs.cipoflow.compose.state.ScreenState
import dev.atlassoftware.libs.cipoflow.compose.state.submitForm
import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.FormData
import dev.atlassoftware.libs.cipoflow.core.model.form.SubmitResult
import dev.atlassoftware.libs.cipoflow.core.model.form.initialFormData
import dev.atlassoftware.libs.cipoflow.core.model.dsl.formScreen
import dev.atlassoftware.libs.cipoflow.core.model.dsl.screen
import dev.atlassoftware.libs.cipoflow.core.model.screen.Screen
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FormSubmitterTest {

    private val form = formScreen("sign_up") {
        requiredFieldMessage = "Required"
        section("main") {
            fields {
                input("name") { isRequired = true }
                input("email") { initialValue = "a@b.c" }
            }
        }
        onSuccess(Action.GoBack)
    }

    /** Records what submitForm did. */
    private class Recorder(private val result: () -> SubmitResult) : CipoFlowDelegate {
        val submitted = mutableListOf<Pair<String, FormData>>()
        val messages = mutableListOf<String>()
        val dispatched = mutableListOf<Action>()
        var stateDuringSubmit: Boolean? = null
        lateinit var state: ScreenState

        override suspend fun onSubmit(formId: String, data: FormData): SubmitResult {
            submitted += formId to data
            stateDuringSubmit = state.isSubmitting
            return result()
        }
    }

    private suspend fun submit(
        recorder: Recorder,
        state: ScreenState,
        screen: Screen = form,
        formId: String = screen.id,
    ) {
        recorder.state = state
        submitForm(
            screen = screen,
            formId = formId,
            state = state,
            delegate = recorder,
            showMessage = { recorder.messages += it },
            dispatch = { recorder.dispatched += it },
        )
    }

    @Test
    fun invalidFormShowsErrorsAndDoesNotCallTheDelegate() = runTest {
        val recorder = Recorder { SubmitResult.Success() }
        val state = ScreenState(form.initialFormData())

        submit(recorder, state)

        assertTrue(recorder.submitted.isEmpty())
        assertEquals(mapOf("name" to "Required"), state.errors.toMap())
        assertTrue(recorder.dispatched.isEmpty())
    }

    @Test
    fun validFormSendsCurrentValuesAndRunsOnSuccess() = runTest {
        val recorder = Recorder { SubmitResult.Success(message = "Saved") }
        val state = ScreenState(form.initialFormData())
        state.setValue("name", "Ana")

        submit(recorder, state)

        assertEquals(listOf("sign_up" to mapOf("name" to "Ana", "email" to "a@b.c")), recorder.submitted)
        assertEquals(listOf("Saved"), recorder.messages)
        assertEquals(listOf<Action>(Action.GoBack), recorder.dispatched)
        assertTrue(state.errors.isEmpty())
    }

    @Test
    fun isSubmittingIsTrueOnlyWhileTheDelegateRuns() = runTest {
        val recorder = Recorder { SubmitResult.Success() }
        val state = ScreenState(mapOf("name" to "Ana"))

        submit(recorder, state)

        assertEquals(true, recorder.stateDuringSubmit)
        assertFalse(state.isSubmitting)
    }

    @Test
    fun successThenActionOverridesOnSuccess() = runTest {
        val recorder = Recorder { SubmitResult.Success(then = Action.Navigate("done")) }

        submit(recorder, ScreenState(mapOf("name" to "Ana")))

        assertEquals(listOf<Action>(Action.Navigate("done")), recorder.dispatched)
        assertTrue(recorder.messages.isEmpty())
    }

    @Test
    fun errorResultShowsFieldErrorsAndMessage() = runTest {
        val recorder = Recorder {
            SubmitResult.Error(message = "Fix it", fieldErrors = mapOf("email" to "Invalid"))
        }
        val state = ScreenState(mapOf("name" to "Ana", "email" to "x"))

        submit(recorder, state)

        assertEquals(mapOf("email" to "Invalid"), state.errors.toMap())
        assertEquals(listOf("Fix it"), recorder.messages)
        assertTrue(recorder.dispatched.isEmpty())
    }

    @Test
    fun delegateExceptionBecomesAnErrorMessage() = runTest {
        val recorder = Recorder { throw IllegalStateException("Server down") }
        val state = ScreenState(mapOf("name" to "Ana"))

        submit(recorder, state)

        assertEquals(listOf("Server down"), recorder.messages)
        assertFalse(state.isSubmitting)
        assertTrue(recorder.dispatched.isEmpty())
    }

    @Test
    fun secondSubmitIsIgnoredWhileOneIsInProgress() = runTest {
        val recorder = Recorder { SubmitResult.Success() }
        val state = ScreenState(mapOf("name" to "Ana"))
        state.isSubmitting = true

        submit(recorder, state)

        assertTrue(recorder.submitted.isEmpty())
    }

    @Test
    fun contentScreenSubmitUsesTheGivenFormIdAndNoDefaultAction() = runTest {
        val content = screen("home") { content { input("q") { initialValue = "kotlin" } } }
        val recorder = Recorder { SubmitResult.Success() }

        submit(recorder, ScreenState(content.initialFormData()), screen = content, formId = "search")

        assertEquals(listOf("search" to mapOf("q" to "kotlin")), recorder.submitted)
        assertTrue(recorder.dispatched.isEmpty())
        assertNull(recorder.messages.firstOrNull())
    }
}
