package dev.atlassoftware.libs.cipoflow.compose

import dev.atlassoftware.libs.cipoflow.compose.config.CipoFlowAppBuilder
import dev.atlassoftware.libs.cipoflow.compose.config.CipoFlowComposeAppDefinition
import dev.atlassoftware.libs.cipoflow.core.model.dsl.formScreen
import dev.atlassoftware.libs.cipoflow.core.model.dsl.screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AppDefinitionTest {

    private val home = screen("home") { title = "Home" }
    private val form = formScreen("form") { title = "Form" }

    @Test
    fun startScreenMatchesTheConfiguredId() {
        assertEquals(form, CipoFlowComposeAppDefinition(listOf(home, form), "form").getStartScreen())
    }

    @Test
    fun startScreenFallsBackToFirstScreenWhenIdIsEmptyOrUnknown() {
        assertEquals(home, CipoFlowComposeAppDefinition(listOf(home, form), "").getStartScreen())
        assertEquals(home, CipoFlowComposeAppDefinition(listOf(home, form), "missing").getStartScreen())
    }

    @Test
    fun startScreenFailsWithoutScreens() {
        assertFailsWith<IllegalStateException> {
            CipoFlowComposeAppDefinition(emptyList(), "home").getStartScreen()
        }
    }

    @Test
    fun builderCollectsScreensOfAnyTypeAndStartId() {
        val definition = CipoFlowAppBuilder().apply {
            screens(home)
            screens(form)
            startScreenId = "form"
        }.build()
        assertEquals(listOf(home, form), definition.screens)
        assertEquals("form", definition.startScreenId)
    }

    @Test
    fun builderDefaultsToEmptyStartId() {
        val definition = CipoFlowAppBuilder().apply { screens(home) }.build()
        assertEquals("", definition.startScreenId)
        assertEquals(home, definition.getStartScreen())
    }
}
