package com.heyassistant.ai.actions

import com.heyassistant.ai.actions.alarm.AlarmHandler
import com.heyassistant.ai.actions.app.AppLaunchHandler
import com.heyassistant.ai.actions.navigation.NavigationHandler
import com.heyassistant.ai.actions.phone.PhoneAndSettingsHandler
import com.heyassistant.ai.domain.model.ActionExecutionResult
import com.heyassistant.ai.domain.model.PhoneAction
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class PhoneActionExecutor(
    private val appLaunchHandler: AppLaunchHandler,
    private val alarmHandler: AlarmHandler,
    private val navigationHandler: NavigationHandler,
    private val phoneAndSettingsHandler: PhoneAndSettingsHandler
) {

    fun execute(action: PhoneAction, confirmed: Boolean = false): ActionExecutionResult {
        if (action.requiresConfirmation && !confirmed) {
            return buildConfirmationRequest(action)
        }

        return when (action) {
            is PhoneAction.OpenApp -> appLaunchHandler.launchApp(action.appNameQuery)
            is PhoneAction.OpenSettings -> phoneAndSettingsHandler.openSettings(action.target)
            is PhoneAction.SetAlarm -> alarmHandler.setAlarm(action.hour, action.minute, action.label)
            is PhoneAction.SetTimer -> alarmHandler.setTimer(action.durationSeconds, action.label)
            PhoneAction.ReadDateTime -> readCurrentDateTime()
            is PhoneAction.WebSearch -> navigationHandler.searchWeb(action.query)
            is PhoneAction.OpenWebsite -> navigationHandler.openWebsite(action.url)
            is PhoneAction.NavigateMaps -> navigationHandler.navigateTo(action.destination)
            is PhoneAction.CreateReminder -> phoneAndSettingsHandler.createReminder(action.title, action.triggerAtMillis)
            is PhoneAction.AdjustVolume -> phoneAndSettingsHandler.adjustVolume(action.direction, action.stream)
            is PhoneAction.CallPhone -> phoneAndSettingsHandler.executeConfirmedCall(action.phoneNumberOrContact)
            is PhoneAction.ComposeSms -> phoneAndSettingsHandler.executeConfirmedSmsCompose(action.recipient, action.messageBody)
        }
    }

    private fun buildConfirmationRequest(action: PhoneAction): ActionExecutionResult.NeedsConfirmation {
        return when (action) {
            is PhoneAction.CallPhone -> ActionExecutionResult.NeedsConfirmation(
                action = action,
                title = "Confirm Phone Call",
                detail = "Do you want me to initiate a call to \"${action.phoneNumberOrContact}\"?"
            )
            is PhoneAction.ComposeSms -> ActionExecutionResult.NeedsConfirmation(
                action = action,
                title = "Confirm SMS Draft",
                detail = if (action.messageBody.isBlank()) {
                    "Open your messaging app to write a text to \"${action.recipient}\"?"
                } else {
                    "Compose SMS to \"${action.recipient}\" with text:\n\"${action.messageBody}\""
                }
            )
            else -> ActionExecutionResult.NeedsConfirmation(
                action = action,
                title = "Confirm Action",
                detail = "Proceed with this device action?"
            )
        }
    }

    private fun readCurrentDateTime(): ActionExecutionResult.Success {
        val now = LocalDateTime.now()
        val formatted = now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy 'at' h:mm a"))
        return ActionExecutionResult.Success(
            spokenMessage = "It is $formatted.",
            actionSummary = "Checked current date & time"
        )
    }
}
