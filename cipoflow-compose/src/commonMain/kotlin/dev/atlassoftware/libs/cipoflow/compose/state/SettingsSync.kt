package dev.atlassoftware.libs.cipoflow.compose.state

import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.screen.SettingsScreen
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

/** Loads the current values of a settings screen from the app. Fields are disabled meanwhile. */
internal suspend fun loadSettings(
    screen: SettingsScreen,
    state: ScreenState,
    delegate: CipoFlowDelegate,
    showMessage: (String) -> Unit,
) {
    state.isLoading = true
    try {
        state.applyCommitted(delegate.loadSettings(screen.id))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        showMessage(screen.loadErrorMessage)
    } finally {
        state.isLoading = false
    }
}

/**
 * Saves one changed setting. The field already shows [value]; if the app rejects it, the field
 * goes back to the last confirmed value (unless the user changed it again in the meantime, in
 * which case the newer save decides).
 */
internal suspend fun saveSetting(
    screen: SettingsScreen,
    state: ScreenState,
    delegate: CipoFlowDelegate,
    key: String,
    value: String,
    showMessage: (String) -> Unit,
) {
    state.saveMutex.withLock {
        val saved = try {
            delegate.onSettingChanged(screen.id, key, value)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        if (saved) {
            state.committedValues[key] = value
        } else {
            if (state.valueOf(key) == value) {
                state.values[key] = state.committedValues[key].orEmpty()
            }
            showMessage(screen.saveErrorMessage)
        }
    }
}
