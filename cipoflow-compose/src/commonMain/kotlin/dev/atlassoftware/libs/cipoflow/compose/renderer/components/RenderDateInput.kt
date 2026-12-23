package dev.atlassoftware.libs.cipoflow.compose.renderer.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.atlassoftware.libs.cipoflow.compose.state.DateText
import dev.atlassoftware.libs.cipoflow.compose.state.rememberFieldBinding
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.component.Input
import dev.atlassoftware.libs.cipoflow.core.model.component.InputType

/** A read-only field that opens a calendar dialog; the value is stored as text in [type]'s format. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RenderDateInput(
    component: Input,
    type: InputType.Date,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    val field = rememberFieldBinding(component, onAction)
    var showDialog by remember { mutableStateOf(false) }

    // Tapping anywhere on the (read-only) field opens the dialog
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource, field.isEnabled) {
        interactionSource.interactions.collect {
            if (it is PressInteraction.Release && field.isEnabled) showDialog = true
        }
    }

    val labelText = component.label?.let { if (component.isRequired) "$it *" else it }
    val error = field.error ?: component.errorMessage

    OutlinedTextField(
        value = field.value,
        onValueChange = {},
        readOnly = true,
        enabled = field.isEnabled,
        label = labelText?.let { { Text(it) } },
        placeholder = (component.placeholder ?: type.format).let { { Text(it) } },
        trailingIcon = {
            IconButton(onClick = { showDialog = true }, enabled = field.isEnabled) {
                Icon(Icons.Filled.DateRange, contentDescription = "Pick a date")
            }
        },
        isError = error != null,
        supportingText = (error ?: component.helperText)?.let { { Text(it) } },
        singleLine = true,
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    )

    if (showDialog) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateText.parse(field.value, type.format)
        )
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { field.onValueChange(DateText.format(it, type.format)) }
                        showDialog = false
                    },
                    enabled = pickerState.selectedDateMillis != null,
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
