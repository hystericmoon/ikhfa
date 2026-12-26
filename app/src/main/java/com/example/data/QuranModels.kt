package com.example.data

import androidx.annotation.StringRes
import com.example.R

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
    DEEP,
    SOFT
}

enum class AppColorPalette(
    val key: String,
    val category: PaletteCategory
) {
    // 6 Deep 60:30:10 themes (Light + Dark); Ikhfa Indigo is the brand default
    IKHFA_INDIGO("ikhfa_indigo", PaletteCategory.DEEP),
    OBSIDIAN_GOLD("obsidian_gold", PaletteCategory.DEEP),
    CEDAR_FOREST("cedar_forest", PaletteCategory.DEEP),
    ATLAS_NAVY("atlas_navy", PaletteCategory.DEEP),
    DESERT_SLATE("desert_slate", PaletteCategory.DEEP),
    ROYAL_TEAL("royal_teal", PaletteCategory.DEEP),

    // 5 Soft 60:30:10 themes (Light + Dark)
    ROSE_QUARTZ("rose_quartz", PaletteCategory.SOFT),
    LAVENDER_MIST("lavender_mist", PaletteCategory.SOFT),
    PEACH_BLOSSOM("peach_blossom", PaletteCategory.SOFT),
    JADE_PEARL("jade_pearl", PaletteCategory.SOFT),
    SAKURA_CREAM("sakura_cream", PaletteCategory.SOFT);

    companion object {
        fun fromKey(key: String?): AppColorPalette =
            entries.firstOrNull { it.key == key } ?: IKHFA_INDIGO

        fun byCategory(category: PaletteCategory): List<AppColorPalette> =
            entries.filter { it.category == category }
    }
}

enum class ArabicFontOption(val key: String) {
    AMIRI_QURAN("amiri_quran"),
    AMIRI_CLASSIC("amiri_classic"),
    KFGQPC_HAFS("kfgqpc_hafs"),
    SCHEHERAZADE_NEW("scheherazade_new"),
    NOTO_NASKH_ARABIC("noto_naskh_arabic"),
    INDOPAK_NASTALIQ("indopak_nastaliq");

    companion object {
        fun fromKey(key: String?): ArabicFontOption =
            entries.firstOrNull { it.key == key } ?: KFGQPC_HAFS
    }
}

enum class ScriptStyle(val key: String) {
    /** Madani Mushaf (1421) — Rasm Uthmani with muted sage-teal & soft gold edition accents. */
    UTHMANI("uthmani"),
    /** Classic Madani Mushaf (1405) — Rasm Uthmani with crisp ink-black / charcoal edition styling. */
    UTHMANI_REGULAR("uthmani_regular"),
    /** Shemerly Mushaf — Rasm Uthmani with warm terracotta & amber-gold edition styling. */
    SHEMERLY("shemerly"),
    /** Indo-Pak script — South Asian Nastaliq / Indo-Pak orthographic conventions. */
    INDO_PAK("indo_pak"),
    /** Rasm Imla'i (Iqro' / Kemenag LPMQ) — Indonesian & Iqro' phonetic spelling conventions, distinct from Rasm Uthmani. */
    LPMQ("lpmq"),
    /** Legacy key preserved for preference migration; Tajweed colors are toggled independently. */
    TAJWEED("tajweed");

    val isRasmUthmani: Boolean
        get() = this == UTHMANI || this == UTHMANI_REGULAR || this == SHEMERLY || this == TAJWEED

    val isImlaeiOrIndoPak: Boolean
        get() = this == INDO_PAK || this == LPMQ

    fun recommendedFont(): ArabicFontOption = when (this) {
        UTHMANI, UTHMANI_REGULAR, SHEMERLY, TAJWEED -> ArabicFontOption.KFGQPC_HAFS
        INDO_PAK -> ArabicFontOption.INDOPAK_NASTALIQ
        LPMQ -> ArabicFontOption.NOTO_NASKH_ARABIC
    }

    companion object {
        fun fromKey(key: String?): ScriptStyle = when (key) {
            "simple_imlai", "imlaei" -> LPMQ
            "madani_1421" -> UTHMANI
            "madani_1405", "classic_madani" -> UTHMANI_REGULAR
            else -> entries.firstOrNull { it.key == key } ?: UTHMANI
        }
    }
}

enum class ReadingSurfacePreset(val key: String) {
    APP_THEME("app_theme"),
    WARM_MUSHAF_IVORY("warm_mushaf_ivory"),
    AGED_PARCHMENT("aged_parchment"),
    TRUE_BLACK_OLED("true_black_oled");

    companion object {
        fun fromKey(key: String?): ReadingSurfacePreset =
            entries.firstOrNull { it.key == key } ?: APP_THEME
    }
}

enum class MushafDisplayStyle(val key: String) {
    FLOW("flow"),
    FIXED_15_LINE("fixed_15_line");

    companion object {
        fun fromKey(key: String?): MushafDisplayStyle =
            entries.firstOrNull { it.key == key } ?: FIXED_15_LINE
    }
}

enum class StudyProfile(val key: String) {
    COMMUTE_MODE("commute_mode"),
    DEEP_HIFZ("deep_hifz"),
    NIGHT_READ("night_read");

    companion object {
        fun fromKey(key: String?): StudyProfile? =
            entries.firstOrNull { it.key == key }
    }
}

enum class MistakeFeedbackStyle(val key: String) {
    VIBRATION_ONLY("vibration_only"),
    SOFT_TONE("soft_tone"),
    SILENT_HIGHLIGHT("silent_highlight");

    companion object {
        fun fromKey(key: String?): MistakeFeedbackStyle =
            entries.firstOrNull { it.key == key } ?: VIBRATION_ONLY
    }
}

enum class DailyGoalType(val key: String) {
    AYAT("ayat"),
    PAGES("pages"),
    MINUTES("minutes");

    companion object {
        fun fromKey(key: String?): DailyGoalType =
            entries.firstOrNull { it.key == key } ?: AYAT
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
        INDONESIAN -> TranslationKeys.INDONESIAN_KEMENAG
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

enum class ReciterGroup {
    MASJIDIL_HARAM,
    MASJID_NABAWI,
    OTHER
}

enum class ReciterOption(
    val id: String,
    val displayName: String,
    val styleLabel: String,
    val everyAyahFolder: String,
    val group: ReciterGroup = ReciterGroup.OTHER,
    @StringRes val imamProfileRes: Int? = null,
    val mp3QuranReadId: Int? = null,
    val mp3QuranServerUrl: String? = null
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
    HUSARY_MUALLIM(
        id = "husary_muallim",
        displayName = "Mahmoud Khalil Al-Husary (Muallim)",
        styleLabel = "Muallim teaching · 128 kbps",
        everyAyahFolder = "Husary_Muallim_128kbps"
    ),
    MINSHAWI(
        id = "minshawi",
        displayName = "Mohamed Siddiq Al-Minshawi",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Minshawy_Murattal_128kbps"
    ),
    MAHER_AL_MUAIQLY(
        id = "maher_al_muaiqly",
        displayName = "Maher Al-Muaiqly",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "MaherAlMuaiqly128kbps",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_muaiqly
    ),
    ABDULLAH_AL_JUHANY(
        id = "abdullah_al_juhany",
        displayName = "Abdullah Awad Al-Juhany",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Abdullaah_3awwaad_Al-Juhaynee_128kbps",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_juhany
    ),
    YASSER_AL_DOSARI(
        id = "yasser_al_dosari",
        displayName = "Yasser Al-Dosari",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_dosari
    ),
    BANDAR_BALEELA(
        id = "bandar_baleela",
        displayName = "Bandar Baleela",
        styleLabel = "Murattal · MP3Quran",
        everyAyahFolder = "mp3quran_bandar_baleela",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_baleela,
        mp3QuranReadId = 217,
        mp3QuranServerUrl = "https://cdn.mp3quran.net/audio/bandar-baleela/r1/"
    ),
    BADR_AL_TURKI(
        id = "badr_al_turki",
        displayName = "Badr Al-Turki",
        styleLabel = "Murattal · MP3Quran",
        everyAyahFolder = "mp3quran_badr_turki",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_badr_turki,
        mp3QuranReadId = 254,
        mp3QuranServerUrl = "https://cdn.mp3quran.net/audio/badr-turki/r1/"
    ),
    SAAD_AL_GHAMDI(
        id = "saad_al_ghamdi",
        displayName = "Saad Al-Ghamdi",
        styleLabel = "Murattal · 40 kbps",
        everyAyahFolder = "Ghamadi_40kbps"
    ),
    SAUD_AL_SHURAIM(
        id = "saud_al_shuraim",
        displayName = "Saud Al-Shuraim",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Saood_ash-Shuraym_128kbps",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_shuraim
    ),
    KHALIFA_AL_TUNAIJI(
        id = "khalifa_al_tunaiji",
        displayName = "Khalifa Al-Tunaiji",
        styleLabel = "Murattal · 64 kbps",
        everyAyahFolder = "khalefa_al_tunaiji_64kbps"
    ),
    SUDAIS(
        id = "sudais",
        displayName = "Abdurrahman As-Sudais",
        styleLabel = "Murattal · 192 kbps",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_sudais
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
    ),
    ABDUL_BASIT_MUJAWWAD(
        id = "abdul_basit_mujawwad",
        displayName = "Abdul Basit (Mujawwad)",
        styleLabel = "Mujawwad · 128 kbps",
        everyAyahFolder = "Abdul_Basit_Mujawwad_128kbps"
    ),
    MINSHAWI_MUJAWWAD(
        id = "minshawi_mujawwad",
        displayName = "Mohamed Siddiq Al-Minshawi (Mujawwad)",
        styleLabel = "Mujawwad · 192 kbps",
        everyAyahFolder = "Minshawy_Mujawwad_192kbps"
    ),
    HUSARY_MUJAWWAD(
        id = "husary_mujawwad",
        displayName = "Mahmoud Khalil Al-Husary (Mujawwad)",
        styleLabel = "Mujawwad · 128 kbps",
        everyAyahFolder = "Husary_128kbps_Mujawwad"
    ),
    HUDHAIFY(
        id = "hudhaify",
        displayName = "Ali Al-Hudhaify",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Hudhaify_128kbps",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_hudhaify
    ),
    SALAH_AL_BUDAIR(
        id = "salah_al_budair",
        displayName = "Salah Al-Budair",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Salah_Al_Budair_128kbps",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_budair
    ),
    ABDULLAH_AL_BUAYJAAN(
        id = "abdullah_al_buayjaan",
        displayName = "Abdullah Al-Bu'ayjaan",
        styleLabel = "Murattal · MP3Quran",
        everyAyahFolder = "mp3quran_abdullah_buaijan",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_buayjaan,
        mp3QuranReadId = 58,
        mp3QuranServerUrl = "https://cdn.mp3quran.net/audio/abdullah-buaijan/r1/"
    ),
    AHMAD_TALIB_HAMEED(
        id = "ahmad_talib_hameed",
        displayName = "Ahmad Talib Hameed",
        styleLabel = "Murattal · MP3Quran",
        everyAyahFolder = "mp3quran_ahmad_humaid",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_talib_hameed,
        mp3QuranReadId = 137,
        mp3QuranServerUrl = "https://cdn.mp3quran.net/audio/ahmad-humaid/r1/"
    ),
    ABDULLAH_AL_QARAFI(
        id = "abdullah_al_qarafi",
        displayName = "Dr. Abdullah Al-Qarafi",
        styleLabel = "Murattal · MP3Quran",
        everyAyahFolder = "mp3quran_abdullah_qarafi",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_qarafi,
        mp3QuranReadId = 10914,
        mp3QuranServerUrl = "https://cdn.mp3quran.net/audio/abdullah-qarafi/r1/"
    ),
    MUHAMMAD_BARHAJI(
        id = "muhammad_barhaji",
        displayName = "Muhammad Barhaji",
        styleLabel = "Murattal · MP3Quran",
        everyAyahFolder = "mp3quran_muhammad_burhaji",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_barhaji,
        mp3QuranReadId = 340,
        mp3QuranServerUrl = "https://cdn.mp3quran.net/audio/muhammad-burhaji/r1/"
    ),
    MUHAMMAD_JIBREEL(
        id = "muhammad_jibreel",
        displayName = "Muhammad Jibreel",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Muhammad_Jibreel_128kbps"
    ),
    MUHAMMAD_AYYOUB(
        id = "muhammad_ayyoub",
        displayName = "Muhammad Ayyoub",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Muhammad_Ayyoub_128kbps",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_ayyoub
    ),
    NASSER_ALQATAMI(
        id = "nasser_alqatami",
        displayName = "Nasser Al-Qatami",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "Nasser_Alqatami_128kbps"
    ),
    HANI_RIFAI(
        id = "hani_rifai",
        displayName = "Hani Ar-Rifai",
        styleLabel = "Murattal · 192 kbps",
        everyAyahFolder = "Hani_Rifai_192kbps"
    ),
    ABDULLAH_BASFAR(
        id = "abdullah_basfar",
        displayName = "Abdullah Basfar",
        styleLabel = "Murattal · 192 kbps",
        everyAyahFolder = "Abdullah_Basfar_192kbps"
    ),
    MUHSIN_AL_QASIM(
        id = "muhsin_al_qasim",
        displayName = "Abdul Muhsin Al-Qasim",
        styleLabel = "Murattal · 192 kbps",
        everyAyahFolder = "Muhsin_Al_Qasim_192kbps",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_qasim
    ),
    AHMED_AL_AJAMY(
        id = "ahmed_al_ajamy",
        displayName = "Ahmed ibn Ali Al-Ajamy",
        styleLabel = "Murattal · 128 kbps",
        everyAyahFolder = "ahmed_ibn_ali_al_ajamy_128kbps"
    ),
    IBRAHIM_AKHDAR(
        id = "ibrahim_akhdar",
        displayName = "Ibrahim Al-Akhdar",
        styleLabel = "Murattal · 32 kbps",
        everyAyahFolder = "Ibrahim_Akhdar_32kbps",
        group = ReciterGroup.MASJID_NABAWI,
        imamProfileRes = R.string.reciter_profile_akhdar
    ),
    ALI_JABER(
        id = "ali_jaber",
        displayName = "Ali Jaber",
        styleLabel = "Murattal · 64 kbps",
        everyAyahFolder = "Ali_Jaber_64kbps",
        group = ReciterGroup.MASJIDIL_HARAM,
        imamProfileRes = R.string.reciter_profile_ali_jaber
    ),
    AYMAN_SOWAID(
        id = "ayman_sowaid",
        displayName = "Ayman Rushdi Suwayd",
        styleLabel = "Teaching · 64 kbps",
        everyAyahFolder = "Ayman_Sowaid_64kbps"
    );

    val isMp3QuranSource: Boolean
        get() = mp3QuranReadId != null && mp3QuranServerUrl != null

    companion object {
        fun fromId(id: String?): ReciterOption =
            entries.firstOrNull { it.id == id } ?: ALAFASY
    }
}

object TranslationKeys {
    const val INDONESIAN_KEMENAG = "indonesian_kemenag"
    const val INDONESIAN_COMPLEX = "indonesian_complex"
    const val INDONESIAN_SABIQ = "indonesian_sabiq"
    const val ENGLISH_ROWWAD = "english_rwwad"
    const val OFF = ""
}

data class ReaderPreferences(
    val arabicFontSizeSp: Float = DEFAULT_ARABIC_FONT_SP,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.IKHFA_INDIGO,
    val arabicFontOption: ArabicFontOption = ArabicFontOption.KFGQPC_HAFS,
    val scriptStyle: ScriptStyle = ScriptStyle.UTHMANI,
    val readingSurface: ReadingSurfacePreset = ReadingSurfacePreset.APP_THEME,
    val mushafDisplayStyle: MushafDisplayStyle = MushafDisplayStyle.FIXED_15_LINE,
    val arabicLineHeightMultiplier: Float = DEFAULT_LINE_HEIGHT,
    val translationFontSizeSp: Float = DEFAULT_TRANSLATION_FONT_SP,
    val wordSpacingDp: Float = DEFAULT_WORD_SPACING_DP,
    val readerLayoutMode: ReaderLayoutMode = ReaderLayoutMode.AYAH_BY_AYAH,
    val ayahNumberStyle: AyahNumberStyle = AyahNumberStyle.ARABIC_INDIC,
    val tajweedColorsEnabled: Boolean = false,
    val tajweedMaddEnabled: Boolean = true,
    val tajweedGhunnahEnabled: Boolean = true,
    val tajweedQalqalahEnabled: Boolean = true,
    val tajweedIkhfaEnabled: Boolean = true,
    val tajweedIdghamEnabled: Boolean = true,
    val mutashabihatAlertsEnabled: Boolean = true,
    val showFootnotes: Boolean = true,
    val keepScreenOn: Boolean = true,
    val concealmentStyle: ConcealmentStyle = ConcealmentStyle.PILL,
    val alignerStrictness: AlignerStrictness = AlignerStrictness.BALANCED,
    val hesitationThresholdSeconds: Int = DEFAULT_HESITATION_SEC,
    val hapticFeedbackEnabled: Boolean = true,
    val mistakeFeedbackStyle: MistakeFeedbackStyle = MistakeFeedbackStyle.VIBRATION_ONLY,
    val reciteAutoScrollEnabled: Boolean = true,
    val handsFreeWhisperEnabled: Boolean = false,
    val recognitionEngineMode: RecognitionEngineMode = RecognitionEngineMode.GEMINI_CLOUD,
    val playbackSpeed: Float = 1.0f,
    val pauseToRepeatFactor: Float = 0f,
    val audioDownloadWifiOnly: Boolean = true,
    val activeStudyProfile: StudyProfile? = null,
    val dailyGoalType: DailyGoalType = DailyGoalType.AYAT,
    val dailyGoalTarget: Int = DEFAULT_DAILY_GOAL_AYAT,
    val streakShieldUsedEpochDay: Long = 0L,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val bookmark: ReadingBookmark? = null,
    val savedBookmarks: List<ReadingBookmark> = emptyList(),
    val selectedTranslationKey: String = TranslationKeys.ENGLISH_ROWWAD,
    val showLatinTransliteration: Boolean = false,
    val defaultHideMode: HideMode = HideMode.HIDE_UPCOMING,
    val selectedReciter: ReciterOption = ReciterOption.ALAFASY,
    val onboardingCompleted: Boolean = false,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 7,
    val dailyReminderMinute: Int = 0,
    val lastTranslationCheckMillis: Long = 0L,
    val autoUpdateEnabled: Boolean = true,
    val autoUpdateWifiOnly: Boolean = true,
    val lastAppUpdateCheckMillis: Long = 0L,
    val glassEnabled: Boolean = true
) {
    val isTranslationEnabledInReader: Boolean
        get() = selectedTranslationKey.isNotBlank()

    fun isAyahBookmarked(surahNumber: Int, ayahNumber: Int): Boolean =
        savedBookmarks.any { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }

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
        const val DEFAULT_DAILY_GOAL_AYAT = 10
    }
}
