package dev.atlassoftware.libs.cipoflow.compose.renderer.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.atlassoftware.libs.cipoflow.compose.renderer.ComponentRenderer
import dev.atlassoftware.libs.cipoflow.compose.state.LocalScreenState
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.screen.SettingsScreen

/** Body of a [SettingsScreen]: one card per group, items separated by dividers. */
@Composable
internal fun RenderSettingsScreen(screen: SettingsScreen, onAction: (Action) -> Unit) {
    if (LocalScreenState.current?.isLoading == true) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
    }
    screen.groups.forEach { group ->
        group.title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
            )
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                group.items.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider()
                    ComponentRenderer(item, onAction)
                }
            }
        }
    }
}
