package dev.atlassoftware.libs.cipoflow.core.model.screen

/**
 * A screen of the app. Each implementation is a different kind of screen
 * (free content, form, ...), rendered by its own layout.
 */
sealed interface Screen {
    /** Unique identifier, also used as the navigation route. */
    val id: String

    /** Text displayed in the top app bar. */
    val title: String
}
