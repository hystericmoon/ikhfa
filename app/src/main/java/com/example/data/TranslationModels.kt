package com.example.data

data class TranslationMeta(
    val key: String,
    val language: String,
    val title: String,
    val publisher: String,
    val version: String,
    val lastUpdate: Long,
    val description: String,
    val source: String = "QuranEnc.com"
)

/**
 * Unmodified QuranEnc.com verse translation and footnotes.
 */
data class AyahTranslation(
    val surah: Int,
    val ayah: Int,
    val text: String,
    val footnotes: String
)

data class FootnoteMarker(
    val number: String,
    val startIndex: Int,
    val endIndex: Int
)

data class FootnoteEntry(
    val number: String,
    val body: String
)

sealed interface TranslationUpdateResult {
    data class UpToDate(val version: String) : TranslationUpdateResult
    data class Updated(val oldVersion: String, val newVersion: String) : TranslationUpdateResult
    data class Failed(val reason: String) : TranslationUpdateResult
}

/**
 * Parses footnote markers (e.g. [1], [2]) inside unmodified QuranEnc translation text
 * and extracts individual footnote entries for the footnote bottom sheet without
 * editing or re-wording any translation or footnote text.
 */
object FootnoteParser {
    private val MARKER_REGEX = Regex("\\[(\\d+)]")
    private val ENTRY_SPLIT_REGEX = Regex("(?=\\[\\d+]\\.?\\s*)")

    fun findMarkers(translationText: String): List<FootnoteMarker> {
        return MARKER_REGEX.findAll(translationText).map { match ->
            FootnoteMarker(
                number = match.groupValues[1],
                startIndex = match.range.first,
                endIndex = match.range.last + 1
            )
        }.toList()
    }

    fun parseFootnotes(rawFootnotes: String): List<FootnoteEntry> {
        if (rawFootnotes.isBlank()) return emptyList()
        val parts = rawFootnotes.split(ENTRY_SPLIT_REGEX).filter { it.isNotBlank() }
        if (parts.isEmpty()) {
            return listOf(FootnoteEntry(number = "1", body = rawFootnotes))
        }
        return parts.mapIndexed { idx, part ->
            val match = MARKER_REGEX.find(part)
            val num = match?.groupValues?.getOrNull(1) ?: (idx + 1).toString()
            FootnoteEntry(number = num, body = part)
        }
    }

    fun reportIssueUrl(translationKey: String, surah: Int, ayah: Int, language: String): String {
        if (translationKey == TranslationKeys.INDONESIAN_KEMENAG) {
            return "https://equran.id/surat/$surah"
        }
        val langSegment = if (language == "id" || language == "in") "id" else "en"
        return "https://quranenc.com/$langSegment/browse/$translationKey/$surah#$ayah"
    }
}
