package com.example.ui.navigation

object IkhfaRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_SURAH_LIST = "surah_list"
    const val ROUTE_REVIEW = "review"
    const val ROUTE_PRACTICE = "practice"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_READER_SETTINGS = "reader_settings"
    const val ROUTE_IMAM_TEST = "imam_test"
    const val ROUTE_MASTERY_MAP = "mastery_map"
    const val ROUTE_SURAH_PUZZLE = "surah_puzzle"
    const val ROUTE_SEARCH = "unified_search"

    const val ARG_SURAH_NUMBER = "surahNumber"
    const val ARG_INITIAL_AYAH = "initialAyah"
    const val ARG_START_AYAH = "startAyah"
    const val ARG_END_AYAH = "endAyah"
    const val ARG_HADITH_ID = "hadithId"

    const val ROUTE_HADITH_BASE = "hadith"
    const val ROUTE_HADITH = "$ROUTE_HADITH_BASE?$ARG_HADITH_ID={$ARG_HADITH_ID}"

    const val ROUTE_READER = "reader/{$ARG_SURAH_NUMBER}?$ARG_INITIAL_AYAH={$ARG_INITIAL_AYAH}"
    const val ROUTE_RECITE = "recite/{$ARG_SURAH_NUMBER}?$ARG_START_AYAH={$ARG_START_AYAH}&$ARG_END_AYAH={$ARG_END_AYAH}"
    const val ROUTE_COMMUTE = "commute/{$ARG_SURAH_NUMBER}?$ARG_START_AYAH={$ARG_START_AYAH}&$ARG_END_AYAH={$ARG_END_AYAH}"

    fun hadithRoute(hadithId: String? = null): String =
        if (hadithId.isNullOrBlank()) ROUTE_HADITH_BASE
        else "$ROUTE_HADITH_BASE?$ARG_HADITH_ID=$hadithId"

    fun readerRoute(surahNumber: Int, initialAyah: Int = 1): String =
        "reader/$surahNumber?$ARG_INITIAL_AYAH=$initialAyah"

    fun reciteRoute(surahNumber: Int, startAyah: Int = 1, endAyah: Int = -1): String =
        "recite/$surahNumber?$ARG_START_AYAH=$startAyah&$ARG_END_AYAH=$endAyah"

    fun commuteRoute(surahNumber: Int, startAyah: Int = 1, endAyah: Int = -1): String =
        "commute/$surahNumber?$ARG_START_AYAH=$startAyah&$ARG_END_AYAH=$endAyah"
}
