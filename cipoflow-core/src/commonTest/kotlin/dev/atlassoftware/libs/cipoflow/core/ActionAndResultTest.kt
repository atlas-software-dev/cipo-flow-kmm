package dev.atlassoftware.libs.cipoflow.core

import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.SubmitResult
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActionAndResultTest {

    @Test
    fun actionsAreComparedByValue() {
        assertEquals(Action.Navigate("a"), Action.Navigate("a"))
        assertNotEquals(Action.Navigate("a"), Action.Navigate("b"))
        assertEquals(Action.Submit("form"), Action.Submit("form"))
        assertEquals(Action.Custom("x", mapOf("k" to "v")), Action.Custom("x", mapOf("k" to "v")))
        assertEquals("GoBack", Action.GoBack.toString())
    }

    @Test
    fun customActionPayloadDefaultsToEmpty() {
        assertTrue(Action.Custom("x").payload.isEmpty())
    }

    @Test
    fun submitResultDefaults() {
        val success = SubmitResult.Success()
        assertNull(success.message)
        assertNull(success.then)
        val error = SubmitResult.Error()
        assertNull(error.message)
        assertTrue(error.fieldErrors.isEmpty())
    }

    @Test
    fun delegateDefaultsLetTheLibraryHandleEverything() {
        val delegate = object : CipoFlowDelegate {}
        assertFalse(delegate.onAction(Action.GoBack))
        assertFalse(delegate.onAction(Action.Custom("x")))

        var result: Result<SubmitResult>? = null
        suspend { delegate.onSubmit("form", mapOf("a" to "b")) }
            .startCoroutine(Continuation(EmptyCoroutineContext) { result = it })
        assertEquals(SubmitResult.Success(), result?.getOrThrow())
    }
}
