package dev.atlassoftware.libs.cipoflow.compose.renderer.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox as ComposeCheckbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch as ComposeSwitch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.atlassoftware.libs.cipoflow.compose.state.rememberFieldBinding
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.component.Checkbox
import dev.atlassoftware.libs.cipoflow.core.model.component.RadioGroup
import dev.atlassoftware.libs.cipoflow.core.model.component.Select
import dev.atlassoftware.libs.cipoflow.core.model.component.Switch

private fun requiredLabel(label: String, isRequired: Boolean) = if (isRequired) "$label *" else label

@Composable
private fun FieldError(error: String?, modifier: Modifier = Modifier) {
    error?.let {
        Text(
            text = it,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = modifier,
        )
    }
}

@Composable
internal fun RenderCheckbox(component: Checkbox, onAction: (Action) -> Unit, modifier: Modifier = Modifier) {
    val field = rememberFieldBinding(component, onAction)
    val checked = field.value == "true"
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().toggleable(
                value = checked,
                enabled = field.isEnabled,
                role = Role.Checkbox,
                onValueChange = { field.onValueChange(it.toString()) },
            ),
        ) {
            ComposeCheckbox(checked = checked, onCheckedChange = null, enabled = field.isEnabled)
            Spacer(Modifier.width(8.dp))
            Text(requiredLabel(component.label, component.isRequired), style = MaterialTheme.typography.bodyLarge)
        }
        FieldError(field.error, Modifier.padding(start = 12.dp))
    }
}

@Composable
internal fun RenderSwitch(component: Switch, onAction: (Action) -> Unit, modifier: Modifier = Modifier) {
    val field = rememberFieldBinding(component, onAction)
    val checked = field.value == "true"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp).toggleable(
            value = checked,
            enabled = field.isEnabled,
            role = Role.Switch,
            onValueChange = { field.onValueChange(it.toString()) },
        ),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(component.label, style = MaterialTheme.typography.bodyLarge)
            component.description?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        ComposeSwitch(checked = checked, onCheckedChange = null, enabled = field.isEnabled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RenderSelect(component: Select, onAction: (Action) -> Unit, modifier: Modifier = Modifier) {
    val field = rememberFieldBinding(component, onAction)
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = component.options.firstOrNull { it.value == field.value }?.label.orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded && field.isEnabled,
        onExpandedChange = { if (field.isEnabled) expanded = it },
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            enabled = field.isEnabled,
            label = component.label?.let { { Text(requiredLabel(it, component.isRequired)) } },
            placeholder = component.placeholder?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = field.error != null,
            supportingText = field.error?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = field.isEnabled),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            component.options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        field.onValueChange(option.value)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
internal fun RenderRadioGroup(component: RadioGroup, onAction: (Action) -> Unit, modifier: Modifier = Modifier) {
    val field = rememberFieldBinding(component, onAction)
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        component.label?.let {
            Text(requiredLabel(it, component.isRequired), style = MaterialTheme.typography.titleSmall)
        }
        Column(modifier = Modifier.selectableGroup()) {
            component.options.forEach { option ->
                val selected = field.value == option.value
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().selectable(
                        selected = selected,
                        enabled = field.isEnabled,
                        role = Role.RadioButton,
                        onClick = { field.onValueChange(option.value) },
                    ),
                ) {
                    RadioButton(selected = selected, onClick = null, enabled = field.isEnabled)
                    Spacer(Modifier.width(8.dp))
                    Text(option.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        FieldError(field.error, Modifier.padding(start = 12.dp))
    }
}
