package dev.atlassoftware.libs.cipoflow.compose.state

import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.SubmitResult
import dev.atlassoftware.libs.cipoflow.core.model.form.validate
import dev.atlassoftware.libs.cipoflow.core.model.screen.FormScreen
import dev.atlassoftware.libs.cipoflow.core.model.screen.Screen
import kotlin.coroutines.cancellation.CancellationException

/**
 * Handles [Action.Submit]: validates required inputs, calls the delegate and applies the
 * result (field errors, feedback message, follow-up action).
 */
internal suspend fun submitForm(
    screen: Screen,
    formId: String,
    state: ScreenState,
    delegate: CipoFlowDelegate,
    showMessage: (String) -> Unit,
    dispatch: (Action) -> Unit,
) {
    if (state.isSubmitting) return

    val data = state.data()
    val validationErrors = screen.validate(data)
    state.replaceErrors(validationErrors)
    if (validationErrors.isNotEmpty()) return

    state.isSubmitting = true
    val result = try {
        delegate.onSubmit(formId, data)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SubmitResult.Error(message = e.message ?: "Could not submit the form")
    } finally {
        state.isSubmitting = false
    }

    when (result) {
        is SubmitResult.Success -> {
            result.message?.let(showMessage)
            (result.then ?: (screen as? FormScreen)?.onSuccess)?.let(dispatch)
        }
        is SubmitResult.Error -> {
            state.replaceErrors(result.fieldErrors)
            result.message?.let(showMessage)
        }
    }
}
