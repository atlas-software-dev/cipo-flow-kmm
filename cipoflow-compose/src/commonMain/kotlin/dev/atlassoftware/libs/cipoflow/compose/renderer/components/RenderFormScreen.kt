package dev.atlassoftware.libs.cipoflow.compose.renderer.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.atlassoftware.libs.cipoflow.compose.renderer.ComponentRenderer
import dev.atlassoftware.libs.cipoflow.compose.state.LocalScreenState
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormSection

/** Body of a [FormScreen]: one card per section and the submit button. */
@Composable
internal fun RenderFormScreen(screen: FormScreen, onAction: (Action) -> Unit) {
    screen.sections.forEach { section ->
        RenderFormSection(section, onAction)
    }

    val isSubmitting = LocalScreenState.current?.isSubmitting == true
    Button(
        onClick = { onAction(Action.Submit(screen.id)) },
        enabled = !isSubmitting,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    ) {
        if (isSubmitting) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Text(screen.submitText)
        }
    }
}

@Composable
private fun RenderFormSection(section: FormSection, onAction: (Action) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            section.title?.let {
                Text(text = it, style = MaterialTheme.typography.titleMedium)
            }
            section.description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (section.title != null || section.description != null) {
                Spacer(modifier = Modifier.height(8.dp))
            }
            section.items.forEach { item ->
                ComponentRenderer(item, onAction)
            }
        }
    }
}
