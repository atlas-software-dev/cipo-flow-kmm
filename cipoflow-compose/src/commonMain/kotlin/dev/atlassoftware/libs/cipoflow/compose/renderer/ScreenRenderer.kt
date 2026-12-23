package dev.atlassoftware.libs.cipoflow.compose.renderer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.atlassoftware.libs.cipoflow.compose.renderer.components.RenderFormScreen
import dev.atlassoftware.libs.cipoflow.compose.renderer.components.RenderListScreen
import dev.atlassoftware.libs.cipoflow.compose.renderer.components.RenderSettingsScreen
import dev.atlassoftware.libs.cipoflow.compose.state.LocalListController
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.Screen
import dev.atlassoftware.libs.cipoflow.core.model.screen.ScreenDefinition
import dev.atlassoftware.libs.cipoflow.core.model.screen.SettingsScreen

object ScreenRenderer {

    /** Renders any [Screen]: shared scaffold (top bar, snackbar) plus the body for its type. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Render(
        screen: Screen,
        showBackButton: Boolean,
        actionDelegate: (Action) -> Unit,
        snackbarHostState: SnackbarHostState
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(screen.title) },
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = { actionDelegate(Action.GoBack) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            when (screen) {
                // Lazy list: must not be nested in the scrolling Column below
                is ListScreen -> LocalListController.current?.let { controller ->
                    RenderListScreen(
                        screen = screen,
                        controller = controller,
                        onAction = actionDelegate,
                        modifier = Modifier.padding(paddingValues),
                    )
                }
                is ScreenDefinition, is FormScreen, is SettingsScreen -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // Scaffold insets must be applied outside the scroll so content doesn't slide under the top bar
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    when (screen) {
                        is ScreenDefinition -> screen.content.forEach { component ->
                            ComponentRenderer(component, actionDelegate)
                        }
                        is FormScreen -> RenderFormScreen(screen, actionDelegate)
                        is SettingsScreen -> RenderSettingsScreen(screen, actionDelegate)
                    }
                }
            }
        }
    }
}
