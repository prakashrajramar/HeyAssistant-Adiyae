package com.heyassistant.ai.data.remote

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackendAiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: BackendAiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = BackendAiClient()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `rejects non-https remote URLs`() = runTest {
        val error = runCatching {
            client.sendChat(
                baseUrl = "http://insecure.example.com/v1",
                requestPayload = samplePayload()
            )
        }.exceptionOrNull()

        assertTrue(error is AiBackendException.InvalidUrl)
    }

    @Test
    fun `parses valid chat reply from proxy`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"reply":"Kotlin coroutines make async code clean.","provider":"gemini","model":"gemini-2.5-flash"}""")
        )

        val baseUrl = server.url("/v1").toString().trimEnd('/')
        val response = client.sendChat(baseUrl, samplePayload())

        assertEquals("Kotlin coroutines make async code clean.", response.reply)
        assertEquals("gemini", response.providerUsed)
    }

    @Test
    fun `maps 429 to RateLimited exception`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{"error":"Rate limit exceeded"}""")
        )

        val baseUrl = server.url("/v1").toString().trimEnd('/')
        val error = runCatching {
            client.sendChat(baseUrl, samplePayload())
        }.exceptionOrNull()

        assertTrue(error is AiBackendException.RateLimited)
    }

    @Test
    fun `rejects malformed JSON response`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("not-json")
        )

        val baseUrl = server.url("/v1").toString().trimEnd('/')
        val error = runCatching {
            client.sendChat(baseUrl, samplePayload())
        }.exceptionOrNull()

        assertTrue(error is AiBackendException.InvalidResponse)
    }

    private fun samplePayload() = AiBackendRequest(
        systemPrompt = "You are Hey Assistant",
        messages = listOf(AiChatTurn("user", "Explain coroutines")),
        languageTag = "en-US",
        concise = true,
        deviceTimeIso = "2026-11-26T12:00:00+05:30"
    )
}
