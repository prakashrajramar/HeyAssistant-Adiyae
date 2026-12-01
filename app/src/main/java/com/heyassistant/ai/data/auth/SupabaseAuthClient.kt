package com.heyassistant.ai.data.auth

import com.heyassistant.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SupabaseAuthClient(
    private val sessionStore: AuthSessionStore
) {

    private val baseUrl =
        BuildConfig.SUPABASE_URL.trimEnd('/')

    private val apiKey =
        BuildConfig.SUPABASE_ANON_KEY

    private val mutex = Mutex()

    private val mediaType =
        "application/json".toMediaType()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun login(
        email: String,
        password: String
    ): AuthSession = withContext(Dispatchers.IO) {
        mutex.withLock {
            val body = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }

            val json = post(
                "/auth/v1/token?grant_type=password",
                body
            )

            val session = parseSession(json)

            sessionStore.save(session)

            session
        }
    }

    suspend fun register(
        email: String,
        password: String
    ): AuthSession? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val body = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }

            val json = post("/auth/v1/signup", body)

            if (json.optString("access_token").isBlank()) {
                null
            } else {
                val session = parseSession(json)
                sessionStore.save(session)
                session
            }
        }
    }

    suspend fun restoreSession(): AuthSession? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val session = sessionStore.load()
                    ?: return@withLock null

                if (!session.isExpired()) {
                    return@withLock session
                }

                refreshSession(session)
            }
        }

    private fun refreshSession(
        session: AuthSession
    ): AuthSession {
        val body = JSONObject().apply {
            put("refresh_token", session.refreshToken)
        }

        try {
            val json = post(
                "/auth/v1/token?grant_type=refresh_token",
                body
            )

            val updated = parseSession(json)

            sessionStore.save(updated)

            return updated

        } catch (e: AuthException) {
            if (e.statusCode in listOf(400, 401, 403)) {
                sessionStore.clear()
            }
            throw e
        }
    }

    suspend fun getAccessToken(): String? {
        return restoreSession()?.accessToken
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val session = sessionStore.load()

            try {
                if (session != null) {
                    post(
                        "/auth/v1/logout?scope=local",
                        JSONObject(),
                        session.accessToken
                    )
                }
            } finally {
                sessionStore.clear()
            }
        }
    }

    private fun parseSession(
        json: JSONObject
    ): AuthSession {
        val user = json.getJSONObject("user")

        return AuthSession(
            accessToken = json.getString("access_token"),
            refreshToken = json.getString("refresh_token"),
            userId = user.getString("id"),
            email = user.optString("email"),
            expiresAt = json.optLong(
                "expires_at",
                System.currentTimeMillis() / 1000 +
                    json.optLong("expires_in", 3600)
            )
        )
    }

    private fun post(
        path: String,
        body: JSONObject,
        accessToken: String? = null
    ): JSONObject {

        val builder = Request.Builder()
            .url("$baseUrl$path")
            .header("apikey", apiKey)
            .header("Accept", "application/json")
            .post(body.toString().toRequestBody(mediaType))

        if (accessToken != null) {
            builder.header(
                "Authorization",
                "Bearer $accessToken"
            )
        }

        httpClient.newCall(builder.build())
            .execute().use { response ->

                val raw = response.body?.string().orEmpty()

                val json = if (raw.isBlank()) {
                    JSONObject()
                } else {
                    runCatching {
                        JSONObject(raw)
                    }.getOrElse { JSONObject() }
                }

                if (!response.isSuccessful) {
                    val message = json.optString("msg")
                        .ifBlank {
                            json.optString("message")
                        }
                        .ifBlank {
                            json.optString("error_description")
                        }
                        .ifBlank {
                            "Authentication failed: ${response.code}"
                        }

                    throw AuthException(
                        response.code,
                        message
                    )
                }

                return json
            }
    }

    class AuthException(
        val statusCode: Int,
        message: String
    ) : Exception(message)
}