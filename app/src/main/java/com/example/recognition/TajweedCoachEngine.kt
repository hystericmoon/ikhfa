package com.example.recognition

import java.io.File

/**
 * Engine-agnostic contract for on-demand AI Tajweed & Pronunciation coaching.
 * Concrete AI implementations live strictly inside [com.example.recognition].
 */
data class TajweedCoachTip(
    val arabicWord: String,
    val ruleCategory: String, // e.g., Madd, Ghunnah, Qalqalah, Makharij, Ikhfa / Idgham
    val guidance: String
)

data class TajweedCoachFeedback(
    val overallScore: Int, // 0..100
    val summary: String,
    val strengths: List<String>,
    val tips: List<TajweedCoachTip>
)

sealed interface TajweedCoachResult {
    data class Success(val feedback: TajweedCoachFeedback) : TajweedCoachResult
    data class Error(val message: String) : TajweedCoachResult
}

interface TajweedCoachEngine {
    suspend fun evaluateRecitation(
        audioWavFile: File,
        expectedArabicText: String,
        surahNumber: Int,
        ayahNumber: Int,
        languageCode: String // "en" or "id"
    ): TajweedCoachResult
}
