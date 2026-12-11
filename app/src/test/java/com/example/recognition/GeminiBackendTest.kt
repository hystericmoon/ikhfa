package com.example.recognition

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiBackendTest {

    @Test
    fun buildRequestPayloadIncludesAudioAndSystemInstruction() {
        val payload = GeminiBackend.buildRequestPayload(
            systemInstruction = "Transcribe Quran",
            wavBytes = byteArrayOf(1, 2, 3, 4),
            userPrompt = "Go",
            temperature = 0.0,
            maxOutputTokens = 512,
            responseMimeType = "application/json",
            responseSchema = JSONObject().put("type", "OBJECT")
        )
        val root = JSONObject(payload)
        assertTrue(root.has("system_instruction"))
        assertTrue(root.has("contents"))
        val genConfig = root.getJSONObject("generationConfig")
        assertEquals(0.0, genConfig.getDouble("temperature"), 0.001)
        assertEquals(512, genConfig.getInt("maxOutputTokens"))
        assertEquals("application/json", genConfig.getString("responseMimeType"))
    }

    @Test
    fun parseCandidateTextJoinsPartsCleanly() {
        val responseJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "بسم الله " },
                      { "text": "الرحمن الرحيم" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        assertEquals("بسم الله الرحمن الرحيم", GeminiBackend.parseCandidateText(responseJson))
    }

    @Test
    fun generateAudioPromptWithRestRetriesTransient429And503() = runBlocking {
        val attempts = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val attempt = attempts.incrementAndGet()
                val (code, body) = when (attempt) {
                    1 -> 429 to """{"error":{"message":"Rate limit"}}"""
                    2 -> 503 to """{"error":{"message":"Unavailable"}}"""
                    else -> 200 to """{"candidates":[{"content":{"parts":[{"text":"قل هو الله أحد"}]}}]}"""
                }
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("status $code")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val text = GeminiBackend.generateAudioPromptWithRest(
            httpClient = client,
            apiKey = "test-key",
            systemInstruction = "Test",
            wavBytes = byteArrayOf(1, 2, 3, 4),
            userPrompt = "Transcribe"
        )
        assertEquals(3, attempts.get())
        assertEquals("قل هو الله أحد", text)
    }

    @Test
    fun generateAudioPromptWithRestDoesNotRetry400() = runBlocking {
        val attempts = AtomicInteger(0)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                attempts.incrementAndGet()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body("""{"error":{"message":"Bad payload"}}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        var caught: GeminiBackend.GeminiRestException? = null
        try {
            GeminiBackend.generateAudioPromptWithRest(
                httpClient = client,
                apiKey = "test-key",
                systemInstruction = "Test",
                wavBytes = byteArrayOf(1, 2, 3, 4),
                userPrompt = "Transcribe"
            )
        } catch (e: GeminiBackend.GeminiRestException) {
            caught = e
        }
        assertEquals(1, attempts.get())
        assertEquals(400, caught?.httpCode)
    }
}
