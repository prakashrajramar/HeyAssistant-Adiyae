package com.heyassistant.ai.data.remote

data class AiChatTurn(
    val role: String,
    val content: String
)

data class AiBackendRequest(
    val systemPrompt: String,
    val messages: List<AiChatTurn>,
    val languageTag: String,
    val concise: Boolean,
    val deviceTimeIso: String
)

data class AiBackendResponse(
    val reply: String,
    val providerUsed: String,
    val modelUsed: String
)

sealed class AiBackendException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InvalidUrl(message: String) : AiBackendException(message)
    class NetworkUnavailable(message: String, cause: Throwable? = null) : AiBackendException(message, cause)
    class RateLimited(message: String) : AiBackendException(message)
    class ServerError(val statusCode: Int, message: String) : AiBackendException(message)
    class InvalidResponse(message: String) : AiBackendException(message)
}
