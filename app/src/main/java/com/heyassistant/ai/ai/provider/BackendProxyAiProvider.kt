package com.heyassistant.ai.ai.provider

import com.heyassistant.ai.data.remote.AiBackendException
import com.heyassistant.ai.data.remote.AiBackendRequest
import com.heyassistant.ai.data.remote.AiChatTurn
import com.heyassistant.ai.data.remote.BackendAiClient
import com.heyassistant.ai.domain.model.MessageRole

class BackendProxyAiProvider(
    private val client: BackendAiClient
) : AiProvider {

    override val providerId: String = "backend_proxy"

    override suspend fun generateReply(request: AiRequest): AiResult {
        val turns = buildList {
            request.conversationHistory
                .filter { it.role != MessageRole.SYSTEM && !it.isError }
                .takeLast(14)
                .forEach { msg ->
                    val role = if (msg.role == MessageRole.USER) "user" else "assistant"
                    add(AiChatTurn(role = role, content = msg.content))
                }
            if (lastOrNull()?.role != "user" || lastOrNull()?.content != request.userMessage) {
                add(AiChatTurn(role = "user", content = request.userMessage))
            }
        }

        val payload = AiBackendRequest(
            systemPrompt = request.systemPrompt,
            messages = turns,
            languageTag = request.settings.languageTag,
            concise = request.settings.conciseResponses,
            deviceTimeIso = request.deviceTimeIso
        )

        return try {
            val response = client.sendChat(request.settings.backendBaseUrl, payload)
            AiResult.Success(
                reply = response.reply,
                providerLabel = "${response.providerUsed} (${response.modelUsed})"
            )
        } catch (e: AiBackendException.InvalidUrl) {
            AiResult.Failure(
                userMessage = e.message ?: "Configure your HTTPS AI backend URL in Settings.",
                technicalDetail = e.message
            )
        } catch (e: AiBackendException.RateLimited) {
            AiResult.Failure(
                userMessage = e.message ?: "Too many requests right now. Please wait a moment.",
                technicalDetail = e.message
            )
        } catch (e: AiBackendException.NetworkUnavailable) {
            AiResult.Failure(
                userMessage = "I couldn't reach the AI server. Check your internet connection or switch to On-Device Local Mode in Settings.",
                technicalDetail = e.message
            )
        } catch (e: AiBackendException) {
            AiResult.Failure(
                userMessage = e.message ?: "The AI service had trouble responding.",
                technicalDetail = e.message
            )
        }
    }
}
