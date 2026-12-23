package dev.atlassoftware.libs.cipoflow.compose

import dev.atlassoftware.libs.cipoflow.compose.state.ScreenState
import dev.atlassoftware.libs.cipoflow.compose.state.loadSettings
import dev.atlassoftware.libs.cipoflow.compose.state.saveSetting
import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.dsl.settingsScreen
import dev.atlassoftware.libs.cipoflow.core.model.form.initialFormData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsSyncTest {

    private val screen = settingsScreen("settings") {
        saveErrorMessage = "Save failed"
        loadErrorMessage = "Load failed"
        group("g") {
            items {
                switch("dark") { label = "Dark" }
                select("lang") { option("en"); option("pt"); initialValue = "en" }
            }
        }
    }

    private class FakeSettings(
        val stored: MutableMap<String, String> = mutableMapOf(),
        var accept: (String, String) -> Boolean = { _, _ -> true },
        var failLoad: Boolean = false,
    ) : CipoFlowDelegate {
        val saves = mutableListOf<Pair<String, String>>()
        override suspend fun loadSettings(screenId: String): Map<String, String> {
            if (failLoad) error("disk error")
            return stored.toMap()
        }
        override suspend fun onSettingChanged(screenId: String, key: String, value: String): Boolean {
            saves += key to value
            return accept(key, value).also { if (it) stored[key] = value }
        }
    }

    private fun newState() = ScreenState(screen.initialFormData())

    /** Mimics the UI: the field shows the new value, then the save runs. */
    private suspend fun change(state: ScreenState, delegate: FakeSettings, key: String, value: String, messages: MutableList<String>) {
        state.setValue(key, value)
        saveSetting(screen, state, delegate, key, value) { messages += it }
    }

    @Test
    fun loadAppliesStoredValuesAndKeepsInitialForMissingKeys() = runTest {
        val state = newState()
        loadSettings(screen, state, FakeSettings(mutableMapOf("dark" to "true"))) {}
        assertEquals(mapOf("dark" to "true", "lang" to "en"), state.data())
        assertFalse(state.isLoading)
    }

    @Test
    fun fieldsAreBusyWhileLoading() = runTest {
        val gate = CompletableDeferred<Map<String, String>>()
        val delegate = object : CipoFlowDelegate {
            override suspend fun loadSettings(screenId: String) = gate.await()
        }
        val state = newState()
        val job = launch { loadSettings(screen, state, delegate) {} }
        runCurrent()
        assertTrue(state.isLoading)
        gate.complete(mapOf("lang" to "pt"))
        job.join()
        assertFalse(state.isLoading)
        assertEquals("pt", state.valueOf("lang"))
    }

    @Test
    fun loadFailureShowsMessageAndKeepsValues() = runTest {
        val state = newState()
        val messages = mutableListOf<String>()
        loadSettings(screen, state, FakeSettings(failLoad = true)) { messages += it }
        assertEquals(listOf("Load failed"), messages)
        assertEquals(screen.initialFormData(), state.data())
        assertFalse(state.isLoading)
    }

    @Test
    fun acceptedChangeIsKept() = runTest {
        val delegate = FakeSettings()
        val state = newState()
        val messages = mutableListOf<String>()

        change(state, delegate, "dark", "true", messages)

        assertEquals("true", state.valueOf("dark"))
        assertEquals("true", delegate.stored["dark"])
        assertTrue(messages.isEmpty())
    }

    @Test
    fun rejectedChangeRevertsToLastConfirmedValue() = runTest {
        val delegate = FakeSettings(mutableMapOf("lang" to "pt"), accept = { key, _ -> key != "lang" })
        val state = newState()
        loadSettings(screen, state, delegate) {}
        val messages = mutableListOf<String>()

        change(state, delegate, "lang", "en", messages)

        assertEquals("pt", state.valueOf("lang"))
        assertEquals(listOf("Save failed"), messages)
    }

    @Test
    fun exceptionWhileSavingAlsoReverts() = runTest {
        val delegate = FakeSettings(accept = { _, _ -> error("io") })
        val state = newState()
        val messages = mutableListOf<String>()

        change(state, delegate, "dark", "true", messages)

        assertEquals("false", state.valueOf("dark"))
        assertEquals(listOf("Save failed"), messages)
    }

    @Test
    fun failedSaveDoesNotOverrideANewerChange() = runTest {
        val delegate = FakeSettings(accept = { _, value -> value != "true" })
        val state = newState()
        val messages = mutableListOf<String>()

        state.setValue("dark", "true")
        state.setValue("dark", "false") // user toggled again before the first save finished
        saveSetting(screen, state, delegate, "dark", "true") { messages += it }

        assertEquals("false", state.valueOf("dark"))
        assertEquals(listOf("Save failed"), messages)
    }

    @Test
    fun savesRunInTheOrderTheyWereMade() = runTest {
        val gate = CompletableDeferred<Unit>()
        val order = mutableListOf<String>()
        val delegate = object : CipoFlowDelegate {
            override suspend fun onSettingChanged(screenId: String, key: String, value: String): Boolean {
                order += "start $value"
                if (value == "1") gate.await()
                order += "end $value"
                return true
            }
        }
        val state = newState()
        val first = launch { saveSetting(screen, state, delegate, "lang", "1") {} }
        val second = launch { saveSetting(screen, state, delegate, "lang", "2") {} }
        runCurrent()
        assertEquals(listOf("start 1"), order)

        gate.complete(Unit)
        first.join()
        second.join()
        assertEquals(listOf("start 1", "end 1", "start 2", "end 2"), order)
        assertEquals("2", state.committedValues["lang"])
    }
}
