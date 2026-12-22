package org.example.poke

import dev.atlassoftware.libs.cipoflow.core.delegate.CipoFlowDelegate
import dev.atlassoftware.libs.cipoflow.core.model.action.Action
import dev.atlassoftware.libs.cipoflow.core.model.form.FormData
import dev.atlassoftware.libs.cipoflow.core.model.form.SubmitResult
import kotlinx.coroutines.delay

/** Sample host behavior: handles custom actions and simulates a form submission request. */
object SampleDelegate : CipoFlowDelegate {

    override fun onAction(action: Action): Boolean {
        if (action is Action.Custom) {
            println("Custom action '${action.name}' with payload ${action.payload}")
            return true
        }
        return false
    }

    override suspend fun onSubmit(formId: String, data: FormData): SubmitResult {
        delay(1_000) // simulates a network call
        val email = data["user_email"].orEmpty()
        return if ("@" !in email) {
            SubmitResult.Error(
                message = "Please fix the highlighted fields",
                fieldErrors = mapOf("user_email" to "Invalid email address")
            )
        } else {
            SubmitResult.Success(message = "Thanks, ${data["full_name"]}! Form submitted.")
        }
    }
}
