package dev.atlassoftware.libs.cipoflow.core.model.screen

import dev.atlassoftware.libs.cipoflow.core.model.component.ScreenComponent

/**
 * A settings screen: groups of fields (switch, select, radio group, checkbox) and rows
 * (link, info). There is no submit button: every change is saved right away.
 *
 * - When the screen opens, current values come from `CipoFlowDelegate.loadSettings(id)`.
 * - Each change calls `CipoFlowDelegate.onSettingChanged(id, key, value)`, where `key` is the
 *   field id. If the app rejects it (returns false or throws) the field goes back to its
 *   previous value and [saveErrorMessage] is shown.
 *
 * The library does not persist anything: storage (DataStore, NSUserDefaults, a server...) is
 * up to the app.
 */
data class SettingsScreen(
    override val id: String,
    override val title: String,
    val groups: List<SettingsGroup>,
    val saveErrorMessage: String = "Could not save the setting",
    val loadErrorMessage: String = "Could not load the settings",
) : Screen

/** A titled group of settings. */
data class SettingsGroup(
    val id: String,
    val title: String? = null,
    val items: List<ScreenComponent>,
)
