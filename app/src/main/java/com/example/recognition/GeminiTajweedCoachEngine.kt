package com.example.recognition

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val COACH_TAG = "GeminiTajweedCoach"
private const val COACH_PRIMARY_TIMEOUT_MS = 25_000L
private const val COACH_FALLBACK_TIMEOUT_MS = 35_000L

private val COACH_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val COACH_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val COACH_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Firebase AI Logic implementation of [TajweedCoachEngine].
 * Strictly isolated inside [com.example.recognition].
 * Evaluates a user's local 16 kHz WAV recitation against the authentic Arabic ayah
 * and returns structured, gentle Tajweed & pronunciation coaching feedback.
 */
class GeminiTajweedCoachEngine(
    private val context: Context,
    private val httpClient: OkHttpClient? = null
) : TajweedCoachEngine {

    private val feedbackSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "overallScore" to Schema.integer("Overall recitation clarity and Tajweed score from 0 to 100."),
                "summary" to Schema.string("One warm, encouraging 1-2 sentence summary of the recitation."),
                "strengths" to Schema.array(
                    items = Schema.string("A specific thing the reciter did well."),
                    description = "1 to 3 concise strengths."
                ),
                "tips" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "arabicWord" to Schema.string("The exact Arabic word from the ayah."),
                            "ruleCategory" to Schema.string("Short Tajweed category: Madd, Ghunnah, Qalqalah, Makharij, Ikhfa, Idgham, or Pace."),
                            "guidance" to Schema.string("Clear, gentle, actionable 1-2 sentence tip for improving this word.")
                        )
                    ),
                    description = "Up to 4 specific word-pinned Tajweed or pronunciation tips. Empty if recitation was spotless."
                )
            )
        )
    }

    private fun createCoachModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = feedbackSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(COACH_SYSTEM_PROMPT)
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        createCoachModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createCoachModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    override suspend fun evaluateRecitation(
        audioWavFile: File,
        expectedArabicText: String,
        surahNumber: Int,
        ayahNumber: Int,
        languageCode: String
    ): TajweedCoachResult = withContext(Dispatchers.IO) {
        if (!audioWavFile.exists() || audioWavFile.length() <= 44L) {
            return@withContext TajweedCoachResult.Error("No recording found to evaluate.")
        }
        if (!hasInternetConnection()) {
            return@withContext TajweedCoachResult.Error("No internet connection. Connect to the internet to run AI Tajweed coaching.")
        }

        val wavBytes = runCatching { audioWavFile.readBytes() }.getOrElse { err ->
            return@withContext TajweedCoachResult.Error(err.localizedMessage ?: "Failed to read audio recording.")
        }

        val targetLanguageName = resolveCoachLanguageName(languageCode)
        val userPrompt = "Evaluate this recitation of Quran Surah $surahNumber, Ayah $ayahNumber.\n" +
            "Expected Arabic ayah: $expectedArabicText\n" +
            "Write summary, strengths, and tip guidance in $targetLanguageName. " +
            "Keep arabicWord in exact Arabic script from the ayah."

        try {
            val rawJson = when {
                GeminiBackend.isFirebaseInitialized(context) -> {
                    val promptContent = content {
                        inlineData(wavBytes, "audio/wav")
                        text(userPrompt)
                    }
                    try {
                        callModelWithFallback(promptContent)
                    } catch (firebaseErr: Exception) {
                        if (firebaseErr is CancellationException && firebaseErr !is TimeoutCancellationException) {
                            throw firebaseErr
                        }
                        if (GeminiBackend.configuredApiKey().isNotBlank()) {
                            Log.w(
                                COACH_TAG,
                                "Firebase AI Logic coach failed (${firebaseErr.javaClass.simpleName}); falling back to REST"
                            )
                            callRestCoach(wavBytes, userPrompt)
                        } else {
                            throw firebaseErr
                        }
                    }
                }
                GeminiBackend.configuredApiKey().isNotBlank() -> {
                    callRestCoach(wavBytes, userPrompt)
                }
                else -> {
                    return@withContext TajweedCoachResult.Error(
                        "AI Tajweed Coach requires a Gemini API key in local builds (add GEMINI_API_KEY in .env, or build via Google AI Studio)."
                    )
                }
            }
            val parsed = parseFeedbackJson(rawJson)
            TajweedCoachResult.Success(parsed)
        } catch (e: TimeoutCancellationException) {
            TajweedCoachResult.Error("Tajweed analysis timed out. Please try again.")
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw e
        } catch (e: Exception) {
            Log.e(COACH_TAG, "Tajweed coach evaluation failed", e)
            TajweedCoachResult.Error(e.localizedMessage ?: "AI Tajweed evaluation failed.")
        }
    }

    private suspend fun callRestCoach(wavBytes: ByteArray, userPrompt: String): String {
        return withTimeout(COACH_FALLBACK_TIMEOUT_MS) {
            val restSchema = buildRestFeedbackSchema()
            if (httpClient != null) {
                GeminiBackend.generateAudioPromptWithRest(
                    httpClient = httpClient,
                    systemInstruction = COACH_SYSTEM_PROMPT,
                    wavBytes = wavBytes,
                    userPrompt = userPrompt,
                    temperature = 0.2,
                    maxOutputTokens = 4096,
                    responseMimeType = "application/json",
                    responseSchema = restSchema
                )
            } else {
                GeminiBackend.generateAudioPromptWithRest(
                    systemInstruction = COACH_SYSTEM_PROMPT,
                    wavBytes = wavBytes,
                    userPrompt = userPrompt,
                    temperature = 0.2,
                    maxOutputTokens = 4096,
                    responseMimeType = "application/json",
                    responseSchema = restSchema
                )
            }
        }
    }

    private suspend fun callModelWithFallback(input: com.google.firebase.ai.type.Content): String {
        return try {
            withTimeout(COACH_PRIMARY_TIMEOUT_MS) {
                streamToText(primaryModel, input)
            }
        } catch (primaryErr: Throwable) {
            if (primaryErr is CancellationException && primaryErr !is TimeoutCancellationException) {
                throw primaryErr
            }
            if (!shouldFallback(primaryErr)) {
                throw primaryErr
            }
            Log.w(COACH_TAG, "Primary coach model failed (${primaryErr.javaClass.simpleName}); retrying fallback")
            withTimeout(COACH_FALLBACK_TIMEOUT_MS) {
                streamToText(fallbackModel, input)
            }
        }
    }

    private suspend fun streamToText(
        model: GenerativeModel,
        input: com.google.firebase.ai.type.Content
    ): String {
        val sb = StringBuilder()
        model.generateContentStream(input).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        val result = sb.toString().trim()
        if (result.isEmpty()) {
            throw IllegalStateException("Empty response from AI Tajweed coach.")
        }
        return result
    }

    private fun parseFeedbackJson(raw: String): TajweedCoachFeedback {
        val cleaned = raw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleaned)
        val score = obj.optInt("overallScore", 0).coerceIn(0, 100)
        val summary = obj.optString("summary", "").trim()

        val strengths = mutableListOf<String>()
        obj.optJSONArray("strengths")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) strengths.add(s)
            }
        }

        val tips = mutableListOf<TajweedCoachTip>()
        obj.optJSONArray("tips")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val word = item.optString("arabicWord", "").trim()
                val category = item.optString("ruleCategory", "Tajweed").trim()
                val guidance = item.optString("guidance", "").trim()
                if (guidance.isNotEmpty()) {
                    tips.add(
                        TajweedCoachTip(
                            arabicWord = word,
                            ruleCategory = category,
                            guidance = guidance
                        )
                    )
                }
            }
        }

        return TajweedCoachFeedback(
            overallScore = score,
            summary = summary,
            strengths = strengths,
            tips = tips
        )
    }

    private fun shouldFallback(e: Throwable): Boolean {
        if (e is TimeoutCancellationException) return true
        if (e is QuotaExceededException || e is RequestTimeoutException) return true
        if (e is ServerException) {
            val msg = e.message?.lowercase().orEmpty()
            if (COACH_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return true
        }
        val msg = e.message?.lowercase().orEmpty()
        if (COACH_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
        return COACH_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
            COACH_TRANSIENT_PHRASES.any { it in msg }
    }

    private fun hasInternetConnection(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun buildRestFeedbackSchema(): JSONObject {
        val tipProps = JSONObject()
            .put("arabicWord", JSONObject().put("type", "STRING"))
            .put("ruleCategory", JSONObject().put("type", "STRING"))
            .put("guidance", JSONObject().put("type", "STRING"))
        val tipItem = JSONObject()
            .put("type", "OBJECT")
            .put("properties", tipProps)
            .put("required", JSONArray().put("arabicWord").put("ruleCategory").put("guidance"))

        val props = JSONObject()
            .put("overallScore", JSONObject().put("type", "INTEGER"))
            .put("summary", JSONObject().put("type", "STRING"))
            .put(
                "strengths",
                JSONObject()
                    .put("type", "ARRAY")
                    .put("items", JSONObject().put("type", "STRING"))
            )
            .put(
                "tips",
                JSONObject()
                    .put("type", "ARRAY")
                    .put("items", tipItem)
            )

        return JSONObject()
            .put("type", "OBJECT")
            .put("properties", props)
            .put("required", JSONArray().put("overallScore").put("summary").put("strengths").put("tips"))
    }

    internal companion object {
        fun resolveCoachLanguageName(languageCode: String): String {
            return if (
                languageCode.equals("id", ignoreCase = true) ||
                languageCode.equals("in", ignoreCase = true)
            ) {
                "Indonesian (Bahasa Indonesia)"
            } else {
                "English"
            }
        }

        const val COACH_SYSTEM_PROMPT =
            "You are a respectful, knowledgeable, and encouraging Quran Tajweed teacher. " +
                "Listen carefully to the student's audio recitation of the given ayah and compare it " +
                "against the exact expected Arabic text. Focus on Madd lengths, Ghunnah nasalization, " +
                "Qalqalah bounce, Makharij letter articulation, Ikhfa/Idgham transitions, and word accuracy. " +
                "If the recording is mostly silence or unintelligible, reflect that honestly with a low score " +
                "and a gentle suggestion to re-record closer to the microphone. " +
                "Always respond strictly in the requested feedback language (English or Indonesian) while " +
                "keeping arabicWord in authentic Arabic script."
    }
}
