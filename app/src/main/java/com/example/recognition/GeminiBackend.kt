package com.example.recognition

import android.content.Context
import android.util.Base64
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Shared backend resolver for Gemini features:
 * - Uses Firebase AI Logic when Google AI Studio's `google-services.json` is bundled.
 * - Falls back to Gemini Developer REST API when `GEMINI_API_KEY` is provided in `.env`.
 */
object GeminiBackend {

    private const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val PRIMARY_REST_MODEL = "gemini-3.5-flash-lite"
    private const val FALLBACK_REST_MODEL = "gemini-3.5-flash-lite"
    private val RETRY_DELAYS_MS = longArrayOf(1_200L, 2_500L)
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val fallbackHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .build()
    }

    fun isFirebaseInitialized(context: Context): Boolean {
        return runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
    }

    fun configuredApiKey(): String {
        return runCatching { BuildConfig.GEMINI_API_KEY.trim() }.getOrDefault("")
    }

    fun isGeminiAvailable(context: Context): Boolean {
        return isFirebaseInitialized(context) || configuredApiKey().isNotBlank()
    }

    suspend fun generateAudioPromptWithRest(
        httpClient: OkHttpClient = fallbackHttpClient,
        apiKey: String = configuredApiKey(),
        systemInstruction: String,
        wavBytes: ByteArray,
        userPrompt: String,
        temperature: Double = 0.0,
        maxOutputTokens: Int? = null,
        responseMimeType: String? = null,
        responseSchema: JSONObject? = null
    ): String = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        require(cleanKey.isNotEmpty()) { "GEMINI_API_KEY is not configured." }

        val requestBodyJson = buildRequestPayload(
            systemInstruction = systemInstruction,
            wavBytes = wavBytes,
            userPrompt = userPrompt,
            temperature = temperature,
            maxOutputTokens = maxOutputTokens,
            responseMimeType = responseMimeType,
            responseSchema = responseSchema
        )

        val models = listOf(PRIMARY_REST_MODEL, FALLBACK_REST_MODEL, FALLBACK_REST_MODEL)
        var lastError: Exception? = null
        for (attempt in models.indices) {
            try {
                return@withContext executeGenerateContent(httpClient, cleanKey, models[attempt], requestBodyJson)
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                if (!isTransientRestError(err) || attempt == models.lastIndex) {
                    throw err
                }
                lastError = err
                delay(RETRY_DELAYS_MS[attempt])
            }
        }
        throw (lastError ?: IOException("Gemini REST request failed"))
    }

    private fun executeGenerateContent(
        httpClient: OkHttpClient,
        apiKey: String,
        modelName: String,
        payloadJson: String
    ): String {
        val url = "$GEMINI_API_BASE/$modelName:generateContent"
        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .post(payloadJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw GeminiRestException(response.code, parseRestErrorMessage(raw, response.code))
            }
            return parseCandidateText(raw)
        }
    }

    internal fun buildRequestPayload(
        systemInstruction: String,
        wavBytes: ByteArray,
        userPrompt: String,
        temperature: Double,
        maxOutputTokens: Int?,
        responseMimeType: String?,
        responseSchema: JSONObject?
    ): String {
        val base64Audio = Base64.encodeToString(wavBytes, Base64.NO_WRAP)

        val generationConfig = JSONObject().apply {
            put("temperature", temperature)
            if (maxOutputTokens != null) put("maxOutputTokens", maxOutputTokens)
            if (!responseMimeType.isNullOrBlank()) put("responseMimeType", responseMimeType)
            if (responseSchema != null) put("responseSchema", responseSchema)
        }

        val parts = JSONArray().apply {
            put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "audio/wav")
                        .put("data", base64Audio)
                )
            )
            put(JSONObject().put("text", userPrompt))
        }

        return JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", parts)
                )
            )
            put("generationConfig", generationConfig)
        }.toString()
    }

    internal fun parseCandidateText(responseJson: String): String {
        val root = JSONObject(responseJson)
        val candidates = root.optJSONArray("candidates") ?: return ""
        val firstCandidate = candidates.optJSONObject(0) ?: return ""
        val content = firstCandidate.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val text = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (text.isNotEmpty()) sb.append(text)
        }
        return sb.toString()
    }

    private fun parseRestErrorMessage(raw: String, httpCode: Int): String {
        return runCatching {
            JSONObject(raw).optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: "Gemini REST request failed (HTTP $httpCode)"
    }

    private fun isTransientRestError(err: Throwable): Boolean {
        if (err is GeminiRestException) {
            return err.httpCode in setOf(408, 429, 500, 502, 503, 504)
        }
        return err is IOException
    }

    class GeminiRestException(val httpCode: Int, message: String) : IOException(message)
}
