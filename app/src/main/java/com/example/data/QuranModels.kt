package com.example.data

enum class RevelationType {
    MECCAN,
    MEDINAN
}

data class SurahInfo(
    val number: Int,
    val arabicName: String,
    val transliteration: String,
    val englishName: String,
    val indonesianName: String,
    val ayahCount: Int,
    val revelationType: RevelationType,
    val bismillah: String?,
    val juzNumbers: List<Int>,
    val juzStartAyahs: Map<Int, Int>
) {
    fun localizedMeaning(language: AppLanguage): String = when (language) {
        AppLanguage.INDONESIAN -> indonesianName
        AppLanguage.ENGLISH -> englishName
    }

    fun startAyahForJuz(juz: Int?): Int {
        if (juz == null) return 1
        return juzStartAyahs[juz] ?: 1
    }
}

data class JuzInfo(
    val number: Int,
    val startSurah: Int,
    val startAyah: Int
)

data class MushafPageStart(
    val page: Int,
    val surah: Int,
    val ayah: Int
)

data class HizbQuarterStart(
    val quarter: Int,
    val surah: Int,
    val ayah: Int
)

data class MushafPageContent(
    val pageNumber: Int,
    val juz: Int,
    val hizb: Int,
    val ayat: List<Ayah>
)

/**
 * Single Quran ayah backed by unmodified Tanzil Uthmani display words and
 * Tanzil Simple-Clean match words (guaranteed 1:1 count per ayah).
 */
data class Ayah(
    val surah: Int,
    val ayah: Int,
    val juz: Int,
    val displayWords: List<String>,
    val matchWords: List<String>
) {
    val displayText: String
        get() = displayWords.joinToString(separator = " ")

    val matchText: String
        get() = matchWords.joinToString(separator = " ")
}

data class ReadingBookmark(
    val surahNumber: Int,
    val ayahNumber: Int,
    val updatedAtMillis: Long = 0L
)

enum class AppThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class PaletteCategory {
    CLASSIC,
    MASCULINE,
    FEMININE
}

enum class AppColorPalette(
    val key: String,
    val category: PaletteCategory
) {
    // 5 Classic Editorial themes
    PAPER("paper", PaletteCategory.CLASSIC),
    SEPIA("sepia", PaletteCategory.CLASSIC),
    SAGE("sage", PaletteCategory.CLASSIC),
    PURE("pure", PaletteCategory.CLASSIC),
    MIDNIGHT("midnight", PaletteCategory.CLASSIC),

    // 5 Masculine 60:30:10 themes (Light + Dark)
    OBSIDIAN_GOLD("obsidian_gold", PaletteCategory.MASCULINE),
    CEDAR_FOREST("cedar_forest", PaletteCategory.MASCULINE),
    ATLAS_NAVY("atlas_navy", PaletteCategory.MASCULINE),
    DESERT_SLATE("desert_slate", PaletteCategory.MASCULINE),
    ROYAL_TEAL("royal_teal", PaletteCategory.MASCULINE),

    // 5 Feminine 60:30:10 themes (Light + Dark)
    ROSE_QUARTZ("rose_quartz", PaletteCategory.FEMININE),
    LAVENDER_MIST("lavender_mist", PaletteCategory.FEMININE),
    PEACH_BLOSSOM("peach_blossom", PaletteCategory.FEMININE),
    JADE_PEARL("jade_pearl", PaletteCategory.FEMININE),
    SAKURA_CREAM("sakura_cream", PaletteCategory.FEMININE);

    companion object {
        fun fromKey(key: String?): AppColorPalette =
            entries.firstOrNull { it.key == key } ?: PAPER

        fun byCategory(category: PaletteCategory): List<AppColorPalette> =
            entries.filter { it.category == category }
    }
}

enum class ArabicFontOption(val key: String) {
    AMIRI_QURAN("amiri_quran"),
    AMIRI_CLASSIC("amiri_classic");

    companion object {
        fun fromKey(key: String?): ArabicFontOption =
            entries.firstOrNull { it.key == key } ?: AMIRI_QURAN
    }
}

enum class ReaderLayoutMode(val key: String) {
    AYAH_BY_AYAH("ayah_by_ayah"),
    MUSHAF_PAGE("mushaf_page");

    companion object {
        fun fromKey(key: String?): ReaderLayoutMode =
            entries.firstOrNull { it.key == key } ?: AYAH_BY_AYAH
    }
}

enum class AyahNumberStyle(val key: String) {
    ARABIC_INDIC("arabic_indic"),
    WESTERN("western");

    companion object {
        fun fromKey(key: String?): AyahNumberStyle =
            entries.firstOrNull { it.key == key } ?: ARABIC_INDIC
    }
}

enum class ConcealmentStyle(val key: String) {
    PILL("pill"),
    UNDERLINE("underline"),
    GHOST("ghost");

    companion object {
        fun fromKey(key: String?): ConcealmentStyle =
            entries.firstOrNull { it.key == key } ?: PILL
    }
}

enum class AlignerStrictness(val key: String, val matchThreshold: Double) {
    LENIENT("lenient", 0.72),
    BALANCED("balanced", 0.80),
    STRICT("strict", 0.88);

    companion object {
        fun fromKey(key: String?): AlignerStrictness =
            entries.firstOrNull { it.key == key } ?: BALANCED
    }
}

enum class RecognitionEngineMode(val key: String) {
    GEMINI_CLOUD("gemini_cloud"),
    ON_DEVICE_OFFLINE("on_device_offline");

    companion object {
        fun fromKey(key: String?): RecognitionEngineMode =
            entries.firstOrNull { it.key == key } ?: GEMINI_CLOUD
    }
}

enum class AppLanguage(val code: String) {
    ENGLISH("en"),
    INDONESIAN("in");

    fun defaultTranslationKey(): String = when (this) {
        INDONESIAN -> TranslationKeys.INDONESIAN_COMPLEX
        ENGLISH -> TranslationKeys.ENGLISH_ROWWAD
    }

    companion object {
        fun fromCode(code: String?): AppLanguage = when (code?.lowercase()) {
            "id", "in" -> INDONESIAN
            else -> ENGLISH
        }
    }
}

enum class HideMode(val key: String) {
    SHOW_ALL("show_all"),
    HIDE_UPCOMING("hide_upcoming"),
    HIDE_WHOLE_AYAH("hide_whole_ayah"),
    FIRST_LETTER_ONLY("first_letter_only"),
    SMART_FADE("smart_fade"),
    TRANSITION_DRILL("transition_drill");

    companion object {
        fun fromKey(key: String?): HideMode =
            entries.firstOrNull { it.key == key } ?: HIDE_UPCOMING
    }
}

enum class ReciterOption(
    val id: String,
    val displayName: String,
    val styleLabel: String,
    val everyAyahFolder: String
) {
    ALAFASY(
        id = "alafasy",
        displayName = "Mishary Rashid Alafasy",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Alafasy_128kbps"
    ),
    HUSARY(
        id = "husary",
        displayName = "Mahmoud Khalil Al-Husary",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Husary_128kbps"
    ),
    MINSHAWI(
        id = "minshawi",
        displayName = "Mohamed Siddiq Al-Minshawi",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Minshawy_Murattal_128kbps"
    ),
    SUDAIS(
        id = "sudais",
        displayName = "Abdurrahman As-Sudais",
        styleLabel = "Murattal · 192 kbps",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps"
    ),
    ABDUL_BASIT(
        id = "abdul_basit",
        displayName = "Abdul Basit Abdus Samad",
        styleLabel = "Murattal · 192 kbps",
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps"
    ),
    SHATRI(
        id = "shatri",
        displayName = "Abu Bakr Al-Shatri",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Abu_Bakr_Ash-Shaatree_128kbps"
    );

    companion object {
        fun fromId(id: String?): ReciterOption =
            entries.firstOrNull { it.id == id } ?: ALAFASY
    }
}

object TranslationKeys {
    const val INDONESIAN_COMPLEX = "indonesian_complex"
    const val INDONESIAN_SABIQ = "indonesian_sabiq"
    const val ENGLISH_ROWWAD = "english_rwwad"
    const val OFF = ""
}

data class ReaderPreferences(
    val arabicFontSizeSp: Float = DEFAULT_ARABIC_FONT_SP,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.PAPER,
    val arabicFontOption: ArabicFontOption = ArabicFontOption.AMIRI_QURAN,
    val arabicLineHeightMultiplier: Float = DEFAULT_LINE_HEIGHT,
    val translationFontSizeSp: Float = DEFAULT_TRANSLATION_FONT_SP,
    val wordSpacingDp: Float = DEFAULT_WORD_SPACING_DP,
    val readerLayoutMode: ReaderLayoutMode = ReaderLayoutMode.AYAH_BY_AYAH,
    val ayahNumberStyle: AyahNumberStyle = AyahNumberStyle.ARABIC_INDIC,
    val tajweedColorsEnabled: Boolean = false,
    val mutashabihatAlertsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val concealmentStyle: ConcealmentStyle = ConcealmentStyle.PILL,
    val alignerStrictness: AlignerStrictness = AlignerStrictness.BALANCED,
    val hesitationThresholdSeconds: Int = DEFAULT_HESITATION_SEC,
    val hapticFeedbackEnabled: Boolean = true,
    val handsFreeWhisperEnabled: Boolean = false,
    val recognitionEngineMode: RecognitionEngineMode = RecognitionEngineMode.GEMINI_CLOUD,
    val playbackSpeed: Float = 1.0f,
    val pauseToRepeatFactor: Float = 0f,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val bookmark: ReadingBookmark? = null,
    val selectedTranslationKey: String = TranslationKeys.ENGLISH_ROWWAD,
    val defaultHideMode: HideMode = HideMode.HIDE_UPCOMING,
    val selectedReciter: ReciterOption = ReciterOption.ALAFASY,
    val onboardingCompleted: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 7,
    val dailyReminderMinute: Int = 0,
    val lastTranslationCheckMillis: Long = 0L,
    val autoUpdateEnabled: Boolean = true,
    val autoUpdateWifiOnly: Boolean = true,
    val lastAppUpdateCheckMillis: Long = 0L
) {
    val isTranslationEnabledInReader: Boolean
        get() = selectedTranslationKey.isNotBlank()

    companion object {
        const val MIN_ARABIC_FONT_SP = 22f
        const val MAX_ARABIC_FONT_SP = 48f
        const val DEFAULT_ARABIC_FONT_SP = 30f

        const val MIN_TRANSLATION_FONT_SP = 12f
        const val MAX_TRANSLATION_FONT_SP = 22f
        const val DEFAULT_TRANSLATION_FONT_SP = 14.5f

        const val MIN_LINE_HEIGHT = 1.75f
        const val MAX_LINE_HEIGHT = 2.60f
        const val DEFAULT_LINE_HEIGHT = 2.15f

        const val MIN_WORD_SPACING_DP = 4f
        const val MAX_WORD_SPACING_DP = 16f
        const val DEFAULT_WORD_SPACING_DP = 8f

        const val DEFAULT_HESITATION_SEC = 3
    }
}
