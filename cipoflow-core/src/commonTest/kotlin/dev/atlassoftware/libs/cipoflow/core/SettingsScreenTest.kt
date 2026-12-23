package dev.atlassoftware.libs.cipoflow.core

import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.component.InfoRow
import dev.atlassoftware.libs.cipoflow.core.model.component.LinkRow
import dev.atlassoftware.libs.cipoflow.core.model.dsl.screen
import dev.atlassoftware.libs.cipoflow.core.model.dsl.settingsScreen
import dev.atlassoftware.libs.cipoflow.core.model.form.fields
import dev.atlassoftware.libs.cipoflow.core.model.form.initialFormData
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsScreenTest {

    private val settings = settingsScreen("settings") {
        title = "Settings"
        saveErrorMessage = "Save failed"
        group("account") {
            title = "Account"
            items {
                infoRow("email", "Email", "a@b.c")
                linkRow("profile") {
                    title = "Profile"
                    summary = "Edit"
                    onClick(Action.Navigate("profile"))
                }
            }
        }
        group("prefs") {
            items {
                switch("dark") { label = "Dark"; initialChecked = true }
                select("lang") { option("en"); option("pt"); initialValue = "en" }
            }
        }
    }

    @Test
    fun dslBuildsGroupsAndMessages() {
        assertEquals("Settings", settings.title)
        assertEquals("Save failed", settings.saveErrorMessage)
        assertEquals("Could not load the settings", settings.loadErrorMessage)
        assertEquals(listOf("account", "prefs"), settings.groups.map { it.id })
        assertEquals("Account", settings.groups[0].title)
        assertNull(settings.groups[1].title)
    }

    @Test
    fun rowsKeepTheirData() {
        val items = settings.groups[0].items
        assertEquals(InfoRow("email", "Email", "a@b.c"), items[0])
        assertEquals(LinkRow("profile", "Profile", "Edit", Action.Navigate("profile")), items[1])
    }

    @Test
    fun linkRowWithoutClickHasNoAction() {
        val row = screen("s") { content { linkRow("r") { title = "R" } } }.content.single()
        assertEquals(LinkRow("r", "R"), row)
    }

    @Test
    fun onlyFieldsCountAsSettingsValues() {
        assertEquals(listOf("dark", "lang"), settings.fields().map { it.id })
        assertEquals(mapOf("dark" to "true", "lang" to "en"), settings.initialFormData())
    }

    @Test
    fun delegateDefaultsLoadNothingAndAcceptEveryChange() {
        val delegate = object : CipoFlowDelegate {}
        var loaded: Result<Map<String, String>>? = null
        var saved: Result<Boolean>? = null
        suspend { delegate.loadSettings("settings") }
            .startCoroutine(Continuation(EmptyCoroutineContext) { loaded = it })
        suspend { delegate.onSettingChanged("settings", "dark", "false") }
            .startCoroutine(Continuation(EmptyCoroutineContext) { saved = it })
        assertTrue(loaded!!.getOrThrow().isEmpty())
        assertTrue(saved!!.getOrThrow())
    }
}
