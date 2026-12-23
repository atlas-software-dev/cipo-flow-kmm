package dev.atlassoftware.libs.cipoflow.compose.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import dev.atlassoftware.libs.cipoflow.core.model.form.FormData
import dev.atlassoftware.libs.cipoflow.core.model.form.initialFormData
import dev.atlassoftware.libs.cipoflow.core.model.screen.Screen
import kotlinx.coroutines.sync.Mutex

/**
 * Per-screen UI state: the current input values, their error messages and whether a submit
 * is in progress. Values survive navigation and configuration changes.
 */
@Stable
internal class ScreenState(initialValues: Map<String, String>) {
    val values = mutableStateMapOf<String, String>().apply { putAll(initialValues) }
    val errors = mutableStateMapOf<String, String>()
    var isSubmitting by mutableStateOf(false)

    /** True while a settings screen loads its values; fields are disabled meanwhile. */
    var isLoading by mutableStateOf(false)

    /** Last values confirmed by the app (settings screens revert to these when a save fails). */
    val committedValues: MutableMap<String, String> = initialValues.toMutableMap()

    /** Serializes settings saves, so they reach the app in the order the user made them. */
    val saveMutex = Mutex()

    fun valueOf(id: String): String = values[id].orEmpty()

    /** Updates a value and clears its error, since the user is fixing it. */
    fun setValue(id: String, value: String) {
        values[id] = value
        errors.remove(id)
    }

    fun data(): FormData = values.toMap()

    /** Applies values loaded from the app as both current and confirmed values. */
    fun applyCommitted(loaded: Map<String, String>) {
        values.putAll(loaded)
        committedValues.putAll(loaded)
    }

    fun replaceErrors(newErrors: Map<String, String>) {
        errors.clear()
        errors.putAll(newErrors)
    }

    companion object {
        // Stored as [key1, value1, key2, value2, ...]; errors are transient and not saved
        val Saver = listSaver<ScreenState, String>(
            save = { state -> state.values.flatMap { (key, value) -> listOf(key, value) } },
            restore = { list -> ScreenState(list.chunked(2).associate { it[0] to it[1] }) },
        )
    }
}

@Composable
internal fun rememberScreenState(screen: Screen): ScreenState =
    rememberSaveable(screen.id, saver = ScreenState.Saver) {
        ScreenState(screen.initialFormData())
    }

/** The state of the screen being rendered; null outside a CipoFlow screen. */
internal val LocalScreenState = staticCompositionLocalOf<ScreenState?> { null }
