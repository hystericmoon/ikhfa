package com.example.align

/**
 * Pure Kotlin recitation alignment status per Quranic word.
 * Full normalizer and windowed Levenshtein aligner will be added in Phase 2.
 */
enum class WordStatus {
    PENDING,
    CORRECT,
    SKIPPED,
    WRONG
}
