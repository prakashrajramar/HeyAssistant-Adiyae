package com.heyassistant.ai.domain.usecase

import com.heyassistant.ai.actions.CommandParser
import com.heyassistant.ai.actions.PhoneActionExecutor
import com.heyassistant.ai.ai.conversation.ConversationManager
import com.heyassistant.ai.ai.provider.AiResult
import com.heyassistant.ai.domain.model.ActionExecutionResult
import com.heyassistant.ai.domain.model.AssistantSettings
import com.heyassistant.ai.domain.model.ConversationMessage
import com.heyassistant.ai.domain.model.PhoneAction

sealed interface AssistantTurnResult {
    data class Reply(
        val text: String,
        val actionSummary: String? = null,
        val isError: Boolean = false
    ) : AssistantTurnResult

    data class ConfirmationRequired(
        val action: PhoneAction,
        val title: String,
        val detail: String
    ) : AssistantTurnResult
}

class ProcessUserInputUseCase(
    private val actionExecutor: PhoneActionExecutor,
    private val conversationManager: ConversationManager
) {
    suspend operator fun invoke(
        userText: String,
        history: List<ConversationMessage>,
        settings: AssistantSettings
    ): AssistantTurnResult {
        val parsedAction = CommandParser.parse(userText)
        if (parsedAction != null) {
            return when (val result = actionExecutor.execute(parsedAction, confirmed = false)) {
                is ActionExecutionResult.Success -> AssistantTurnResult.Reply(
                    text = result.spokenMessage,
                    actionSummary = result.actionSummary
                )
                is ActionExecutionResult.NeedsConfirmation -> AssistantTurnResult.ConfirmationRequired(
                    action = result.action,
                    title = result.title,
                    detail = result.detail
                )
                is ActionExecutionResult.Failure -> AssistantTurnResult.Reply(
                    text = result.reason,
                    isError = true
                )
            }
        }

        return when (val aiResult = conversationManager.ask(userText, history, settings)) {
            is AiResult.Success -> AssistantTurnResult.Reply(text = aiResult.reply)
            is AiResult.Failure -> AssistantTurnResult.Reply(
                text = aiResult.userMessage,
                isError = true
            )
        }
    }
}
