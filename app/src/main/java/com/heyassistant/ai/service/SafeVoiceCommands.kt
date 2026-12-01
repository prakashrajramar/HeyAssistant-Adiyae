
package com.heyassistant.ai.service

import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.MessageRole
import com.heyassistant.ai.domain.model.MessageInputSource
import java.util.UUID
import com.heyassistant.ai.ai.provider.AiResult
import kotlinx.coroutines.CancellationException
import android.app.KeyguardManager
import android.content.Context
import android.os.BatteryManager
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraCharacteristics
import android.util.Log
import com.heyassistant.ai.HeyAssistantApp
import com.heyassistant.ai.actions.CommandParser
import com.heyassistant.ai.domain.model.PhoneAction
import com.heyassistant.ai.domain.model.ActionExecutionResult
import java.util.Locale

class SafeVoiceCommands(private val context: Context) {
    private val conversationHistory =
    mutableListOf<ConversationMessage>()

private val sessionId = UUID.randomUUID().toString()

private fun remember(role: MessageRole, content: String) {

    conversationHistory.add(
        ConversationMessage(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            role = role,
            content = content,
            timestampMillis = System.currentTimeMillis(),
            source = MessageInputSource.VOICE
        )
    )

    while (conversationHistory.size > 20) {
        conversationHistory.removeAt(0)
    }
}

    suspend fun execute(input: String): String {
        Log.d("SafeVoiceCommands", "Recognized speech: $input")

        val command = input.trim().trimEnd('.', '?', '!')
        val text = command.lowercase(Locale.ROOT)

        return try {

            val keyguard = context.getSystemService(
                KeyguardManager::class.java
            )

            val isLocked = keyguard.isDeviceLocked

            Log.d("SafeVoiceCommands", "Device locked: $isLocked")

            when (text) {

                "turn on flashlight",
                "turn on the flashlight",
                "flashlight on" -> torch(true)

                "turn off flashlight",
                "turn off the flashlight",
                "flashlight off" -> torch(false)

                "battery percentage",
                "check battery",
                "what is my battery percentage" -> {

                    val batteryManager = context.getSystemService(
                        BatteryManager::class.java
                    )

                    val value = batteryManager.getIntProperty(
                        BatteryManager.BATTERY_PROPERTY_CAPACITY
                    )

                    if (value in 0..100) {
                        "Battery is $value percent."
                    } else {
                        "Battery level unavailable."
                    }
                }

                else -> {

                    val action = CommandParser.parse(command)

                    Log.d(
                        "SafeVoiceCommands",
                        "Action: ${action?.javaClass?.simpleName}"
                    )

                    when {

                        action == null -> {
                            if (isLocked) {
                                "Please unlock your phone to ask an AI question."
                            } else {
                                askAI(command)
                            }
                        }

                        action is PhoneAction.ReadDateTime ||
                        action is PhoneAction.AdjustVolume -> {
                            executeAction(action)
                        }

                        isLocked -> {
                            "Please unlock your phone for that command."
                        }

                        action is PhoneAction.CallPhone ||
                        action is PhoneAction.ComposeSms -> {
                            "Please open Hey Assistant to confirm this action."
                        }

                        action is PhoneAction.OpenApp ||
                        action is PhoneAction.OpenSettings ||
                        action is PhoneAction.OpenWebsite ||
                        action is PhoneAction.WebSearch ||
                        action is PhoneAction.NavigateMaps ||
                        action is PhoneAction.SetAlarm ||
                        action is PhoneAction.SetTimer -> {
                            executeAction(action)
                        }

                        else -> {
                            "Please open Hey Assistant for this command."
                        }
                    }
                }
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {

            Log.e("SafeVoiceCommands", "Command failed", e)

            "This command is unavailable on your device."
        }
    }


private suspend fun askAI(input: String): String {

    val container =
        (context.applicationContext as HeyAssistantApp).container

    return try {

        if (container.authClient.getAccessToken().isNullOrBlank()) {
            conversationHistory.clear()
            return "Please sign in to Hey Assistant first."
        }

        val settings =
            container.settingsRepository.getSettingsOnce()

        val result = container.conversationManager.ask(
            userMessage = input,
            history = conversationHistory.toList(),
            settings = settings
        )

        when (result) {

            is AiResult.Success -> {

                remember(MessageRole.USER, input)
                remember(MessageRole.ASSISTANT, result.reply)

                Log.d(
                    "SafeVoiceCommands",
                    "AI response successful. History size: ${conversationHistory.size}"
                )

                result.reply
            }

            is AiResult.Failure -> {
                result.userMessage
            }
        }

    } catch (e: CancellationException) {
        throw e

    } catch (e: Exception) {
        Log.e("SafeVoiceCommands", "AI request failed", e)
        "Sorry, I couldn't connect to the AI service."
    }
}


    private fun executeAction(action: PhoneAction): String {

        val container =
            (context.applicationContext as HeyAssistantApp).container

        return when (
            val result = container.phoneActionExecutor.execute(action)
        ) {
            is ActionExecutionResult.Success ->
                result.spokenMessage

            is ActionExecutionResult.Failure ->
                result.reason

            else ->
                "Please open Hey Assistant to confirm this action."
        }
    }

    private fun torch(enabled: Boolean): String {

        val manager = context.getSystemService(
            CameraManager::class.java
        )

        val id = manager.cameraIdList.firstOrNull {

            manager.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true

        } ?: return "No flashlight available."

        manager.setTorchMode(id, enabled)

        return if (enabled) {
            "Flashlight on."
        } else {
            "Flashlight off."
        }
    }
}
