package dev.atlassoftware.libs.cipoflow.core.model.component

import dev.atlassoftware.libs.cipoflow.core.model.action.Action

/**
 * A clickable row with a title, an optional summary and a chevron, typically used to open
 * another screen (e.g. in a `SettingsScreen`).
 */
data class LinkRow(
    override val id: String,
    val title: String,
    val summary: String? = null,
    val action: Action? = null,
) : ScreenComponent

/** A read-only row showing a title and its value (e.g. app version, signed-in email). */
data class InfoRow(
    override val id: String,
    val title: String,
    val value: String,
) : ScreenComponent
