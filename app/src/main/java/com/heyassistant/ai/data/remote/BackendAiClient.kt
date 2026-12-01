package com.heyassistant.ai.data.remote

import com.heyassistant.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

class BackendAiClient(
    private val httpClient: OkHttpClient = defaultClient(),
    private val accessTokenProvider: suspend () -> String? = { null }
) {

    suspend fun sendChat(
        baseUrl: String,
        requestPayload: AiBackendRequest
    ): AiBackendResponse = withContext(Dispatchers.IO) {

        val normalizedUrl = validateAndBuildChatUrl(baseUrl)

        // Only send authentication tokens to the trusted backend.
        if (normalizedUrl != TRUSTED_CHAT_URL) {
            throw AiBackendException.InvalidUrl(
                "Please configure the trusted HeyAssistant backend URL."
            )
        }

        // Retrieve or refresh the Supabase access token.
        val accessToken = accessTokenProvider()

        if (accessToken.isNullOrBlank()) {
            throw AiBackendException.ServerError(
                statusCode = 401,
                message = "Please sign in to use cloud AI."
            )
        }

        // Prepare JSON request.
        val jsonBody = JSONObject().apply {

            put("systemPrompt", requestPayload.systemPrompt)
            put("languageTag", requestPayload.languageTag)
            put("concise", requestPayload.concise)
            put("deviceTimeIso", requestPayload.deviceTimeIso)

            put("messages", JSONArray().apply {

                requestPayload.messages.forEach { turn ->

                    put(JSONObject().apply {
                        put("role", turn.role)
                        put("content", turn.content)
                    })
                }
            })
        }

        // Create authenticated HTTP request.
        val request = Request.Builder()
            .url(normalizedUrl)
            .post(
                jsonBody.toString()
                    .toRequestBody(JSON_MEDIA_TYPE)
            )
            .header("Accept", "application/json")
            .header("Authorization", "Bearer $accessToken")
            .header(
                "X-Client-App",
                "HeyAssistant-Android/${BuildConfig.VERSION_NAME}"
            )
            .build()

        // Send request to Render backend.
        val response = try {

            httpClient.newCall(request).execute()

        } catch (e: IOException) {

            throw AiBackendException.NetworkUnavailable(
                "Could not reach the AI backend. Check your internet connection.",
                e
            )
        }

        // Process backend response.
        response.use { res ->

            val rawBody = res.body?.string().orEmpty()

            when {

                res.code == 401 -> {

                    throw AiBackendException.ServerError(
                        statusCode = 401,
                        message = "Authentication expired. Please sign in again."
                    )
                }

                res.code == 429 -> {

                    throw AiBackendException.RateLimited(
                        "Rate limit reached. Please wait and try again."
                    )
                }

                !res.isSuccessful -> {

                    val serverMsg = parseErrorMessage(rawBody)

                    throw AiBackendException.ServerError(
                        statusCode = res.code,
                        message = serverMsg
                            ?: "AI backend returned HTTP ${res.code}."
                    )
                }
            }

            parseSuccessResponse(rawBody)
        }
    }

    // Validate backend URL.
    internal fun validateAndBuildChatUrl(
        baseUrl: String
    ): String {

        val trimmed = baseUrl.trim().trimEnd('/')

        if (trimmed.isEmpty()) {

            throw AiBackendException.InvalidUrl(
                "Backend URL is empty."
            )
        }

        val uri = try {

            URI(trimmed)

        } catch (e: Exception) {

            throw AiBackendException.InvalidUrl(
                "Invalid backend URL format."
            )
        }

        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()

        val isLocalLoopback =
            host == "localhost" ||
            host == "127.0.0.1" ||
            host == "10.0.2.2"

        if (
            scheme != "https" &&
            !(scheme == "http" && isLocalLoopback)
        ) {

            throw AiBackendException.InvalidUrl(
                "HTTPS is required for remote AI backend URLs."
            )
        }

        if (host == "api.heyassistant.example") {

            throw AiBackendException.InvalidUrl(
                "Configure your deployed backend URL in Settings."
            )
        }

        return "$trimmed/chat"
    }

    // Extract backend error message.
    private fun parseErrorMessage(
        rawBody: String
    ): String? {

        if (rawBody.isBlank()) return null

        return runCatching {

            JSONObject(rawBody)
                .optString("error")
                .takeIf { it.isNotBlank() }

        }.getOrNull()
    }

    // Parse successful Gemini AI response.
    private fun parseSuccessResponse(
        rawBody: String
    ): AiBackendResponse {

        if (rawBody.isBlank()) {

            throw AiBackendException.InvalidResponse(
                "AI backend returned an empty response."
            )
        }

        val json = try {

            JSONObject(rawBody)

        } catch (e: Exception) {

            throw AiBackendException.InvalidResponse(
                "AI backend returned malformed JSON."
            )
        }

        val reply = json.optString("reply").trim()

        if (reply.isEmpty()) {

            throw AiBackendException.InvalidResponse(
                "AI backend response missing reply text."
            )
        }

        return AiBackendResponse(
            reply = reply,
            providerUsed = json.optString(
                "provider",
                "proxy"
            ),
            modelUsed = json.optString(
                "model",
                "unknown"
            )
        )
    }

    companion object {

        private const val TRUSTED_CHAT_URL =
            "https://heyassistant-backend.onrender.com/v1/chat"

        private val JSON_MEDIA_TYPE =
            "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(180, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(210, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
    }
}