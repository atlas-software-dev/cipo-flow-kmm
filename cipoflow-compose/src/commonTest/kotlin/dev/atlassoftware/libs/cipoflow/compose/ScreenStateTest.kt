package dev.atlassoftware.libs.cipoflow.compose

import androidx.compose.runtime.saveable.SaverScope
import dev.atlassoftware.libs.cipoflow.compose.state.ScreenState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ScreenStateTest {

    @Test
    fun startsWithInitialValuesAndNoErrors() {
        val state = ScreenState(mapOf("name" to "Ana", "email" to ""))
        assertEquals("Ana", state.valueOf("name"))
        assertEquals("", state.valueOf("email"))
        assertEquals("", state.valueOf("unknown"))
        assertTrue(state.errors.isEmpty())
        assertFalse(state.isSubmitting)
    }

    @Test
    fun setValueUpdatesTheValueAndClearsOnlyItsError() {
        val state = ScreenState(mapOf("name" to "", "email" to ""))
        state.replaceErrors(mapOf("name" to "Required", "email" to "Required"))

        state.setValue("name", "Bia")

        assertEquals("Bia", state.valueOf("name"))
        assertEquals(mapOf("email" to "Required"), state.errors.toMap())
    }

    @Test
    fun dataIsASnapshotOfTheCurrentValues() {
        val state = ScreenState(mapOf("a" to "1"))
        val before = state.data()
        state.setValue("a", "2")
        state.setValue("b", "3")
        assertEquals(mapOf("a" to "1"), before)
        assertEquals(mapOf("a" to "2", "b" to "3"), state.data())
    }

    @Test
    fun replaceErrorsDropsPreviousErrors() {
        val state = ScreenState(emptyMap())
        state.replaceErrors(mapOf("a" to "x"))
        state.replaceErrors(mapOf("b" to "y"))
        assertEquals(mapOf("b" to "y"), state.errors.toMap())
        state.replaceErrors(emptyMap())
        assertTrue(state.errors.isEmpty())
    }

    @Test
    fun saverRestoresValuesButNotErrors() {
        val state = ScreenState(mapOf("name" to "Ana", "note" to ""))
        state.setValue("note", "hello, world")
        state.replaceErrors(mapOf("name" to "err"))

        val saved = with(ScreenState.Saver) { SaverScope { true }.save(state) }
        val restored = ScreenState.Saver.restore(assertNotNull(saved))

        assertEquals(mapOf("name" to "Ana", "note" to "hello, world"), assertNotNull(restored).data())
        assertTrue(restored.errors.isEmpty())
    }
}
