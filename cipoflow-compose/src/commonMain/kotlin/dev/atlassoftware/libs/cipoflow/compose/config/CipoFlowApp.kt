package dev.atlassoftware.libs.cipoflow.compose.config

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.atlassoftware.libs.cipoflow.compose.renderer.ScreenRenderer
import dev.atlassoftware.libs.cipoflow.compose.state.ListController
import dev.atlassoftware.libs.cipoflow.compose.state.ListState
import dev.atlassoftware.libs.cipoflow.compose.state.LocalListController
import dev.atlassoftware.libs.cipoflow.compose.state.LocalScreenState
import dev.atlassoftware.libs.cipoflow.compose.state.loadSettings
import dev.atlassoftware.libs.cipoflow.compose.state.saveSetting
import dev.atlassoftware.libs.cipoflow.compose.state.rememberScreenState
import dev.atlassoftware.libs.cipoflow.compose.state.submitForm
import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.screen.ListScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.Screen
import dev.atlassoftware.libs.cipoflow.core.model.screen.SettingsScreen
import kotlinx.coroutines.launch

/**
 * Componente principal da biblioteca CipoFlow.
 *
 * @param definition Uma definição pré-construída da aplicação. Se fornecida, o [block] é ignorado.
 * @param navController O controlador de navegação. Se fornecido, permite controlar a navegação externamente.
 * @param delegate Comportamento do app hospedeiro: intercepta ações e envia formulários.
 * @param block Bloco DSL para definir as telas e a tela inicial.
 */
@Composable
fun CipoFlowComposeApp(
    definition: CipoFlowComposeAppDefinition? = null,
    navController: NavHostController = rememberNavController(),
    delegate: CipoFlowDelegate = DefaultDelegate,
    block: (CipoFlowAppBuilder.() -> Unit)? = null
) {
    // Reconstrói a definição sempre que a 'definition' ou o 'block' mudar.
    val app = remember(definition, block) {
        definition ?: CipoFlowAppBuilder().apply(block ?: {}).build()
    }

    val screenRegistry = remember(app.screens) {
        app.screens.associateBy { it.id }
    }

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // One paging state per ListScreen, kept while the app is composed (survives navigation)
    val listStates = remember(app.screens) { mutableMapOf<String, ListState>() }

    CompositionLocalProvider(
        LocalScreenRegistry provides screenRegistry,
        LocalNavController provides navController
    ) {
        NavHost(
            navController = navController,
            startDestination = app.getStartScreen().id
        ) {
            app.screens.forEach { screen ->
                composable(route = screen.id) {
                    val screenState = rememberScreenState(screen)
                    val listController = (screen as? ListScreen)?.let { list ->
                        ListController(listStates.getOrPut(list.id) { ListState() }) { page ->
                            delegate.loadPage(list.id, page, list.pageSize)
                        }
                    }

                    fun showMessage(message: String) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
                        }
                    }

                    // The delegate sees every action first; unhandled ones get the default behavior
                    fun dispatch(action: Action) {
                        if (delegate.onAction(action)) return
                        when (action) {
                            is Action.Navigate -> {
                                // Ignore navigation to unregistered screens instead of crashing
                                if (action.screenId in screenRegistry) {
                                    navController.navigate(action.screenId)
                                } else {
                                    println("CipoFlow: screen '${action.screenId}' is not registered; navigation ignored.")
                                }
                            }
                            is Action.GoBack -> navController.popBackStack()
                            is Action.ShowToast -> showMessage(action.message)
                            is Action.Submit -> coroutineScope.launch {
                                submitForm(
                                    screen = screen,
                                    formId = action.formId,
                                    state = screenState,
                                    delegate = delegate,
                                    showMessage = ::showMessage,
                                    dispatch = ::dispatch,
                                )
                            }
                            // Settings screens save every change right away
                            is Action.InputChanged -> if (screen is SettingsScreen) {
                                coroutineScope.launch {
                                    saveSetting(screen, screenState, delegate, action.id, action.value, ::showMessage)
                                }
                            }
                            is Action.ItemClicked, is Action.Custom -> Unit
                        }
                    }

                    if (screen is SettingsScreen) {
                        LaunchedEffect(screen.id) {
                            loadSettings(screen, screenState, delegate, ::showMessage)
                        }
                    }

                    val canPop = navController.previousBackStackEntry != null

                    CompositionLocalProvider(
                        LocalScreenState provides screenState,
                        LocalListController provides listController,
                    ) {
                        ScreenRenderer.Render(
                            screen = screen,
                            showBackButton = canPop,
                            actionDelegate = ::dispatch,
                            snackbarHostState = snackbarHostState
                        )
                    }
                }
            }
        }
    }
}

/** Used when the app passes no delegate: every action gets the library's default behavior. */
private object DefaultDelegate : CipoFlowDelegate

class CipoFlowAppBuilder {
    private val screens = mutableListOf<Screen>()
    var startScreenId = ""
    fun screens(vararg screenList: Screen) {
        screens.addAll(screenList)
    }
    fun build(): CipoFlowComposeAppDefinition = CipoFlowComposeAppDefinition(screens.toList(), startScreenId)
}
