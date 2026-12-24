package com.example.ui.navigation

import android.net.Uri

object IkhfaRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_SURAH_LIST = "surah_list"
    const val ROUTE_REVIEW = "review"
    const val ROUTE_PRACTICE = "practice"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_READER_SETTINGS = "reader_settings"
    const val ROUTE_SEARCH = "unified_search"

    const val ARG_SURAH_NUMBER = "surahNumber"
    const val ARG_INITIAL_AYAH = "initialAyah"
    const val ARG_START_AYAH = "startAyah"
    const val ARG_END_AYAH = "endAyah"
    const val ARG_HADITH_ID = "hadithId"

    const val ROUTE_HADITH_BASE = "hadith"
    /** "book:row" of a Six Books hadith, and a Six Books search. */
    const val ARG_BOOK_HADITH = "bookHadith"
    const val ARG_BOOK_QUERY = "bookQuery"
    /** The book and grade that narrow [ARG_BOOK_QUERY]. */
    const val ARG_BOOK_COLLECTION = "bookCollection"
    const val ARG_BOOK_GRADE = "bookGrade"

    const val ROUTE_HADITH = "$ROUTE_HADITH_BASE?$ARG_HADITH_ID={$ARG_HADITH_ID}" +
        "&$ARG_BOOK_HADITH={$ARG_BOOK_HADITH}&$ARG_BOOK_QUERY={$ARG_BOOK_QUERY}" +
        "&$ARG_BOOK_COLLECTION={$ARG_BOOK_COLLECTION}&$ARG_BOOK_GRADE={$ARG_BOOK_GRADE}"

    /** Set when a layout switch replaced the reader, so that it does not count as reading. */
    const val ARG_LAYOUT_SWITCH = "layoutSwitch"
    const val ROUTE_READER = "reader/{$ARG_SURAH_NUMBER}?$ARG_INITIAL_AYAH={$ARG_INITIAL_AYAH}" +
        "&$ARG_LAYOUT_SWITCH={$ARG_LAYOUT_SWITCH}"
    const val ROUTE_RECITE = "recite/{$ARG_SURAH_NUMBER}?$ARG_START_AYAH={$ARG_START_AYAH}&$ARG_END_AYAH={$ARG_END_AYAH}"
    const val ROUTE_COMMUTE = "commute/{$ARG_SURAH_NUMBER}?$ARG_START_AYAH={$ARG_START_AYAH}&$ARG_END_AYAH={$ARG_END_AYAH}"

    fun hadithRoute(hadithId: String? = null): String =
        if (hadithId.isNullOrBlank()) ROUTE_HADITH_BASE
        else "$ROUTE_HADITH_BASE?$ARG_HADITH_ID=$hadithId"

    fun bookHadithRoute(ref: String): String = "$ROUTE_HADITH_BASE?$ARG_BOOK_HADITH=${Uri.encode(ref)}"

    fun bookSearchRoute(query: String, collection: String? = null, grade: String? = null): String =
        "$ROUTE_HADITH_BASE?$ARG_BOOK_QUERY=${Uri.encode(query)}" +
            collection?.let { "&$ARG_BOOK_COLLECTION=${Uri.encode(it)}" }.orEmpty() +
            grade?.let { "&$ARG_BOOK_GRADE=${Uri.encode(it)}" }.orEmpty()

    fun readerRoute(surahNumber: Int, initialAyah: Int = 1, layoutSwitch: Boolean = false): String =
        "reader/$surahNumber?$ARG_INITIAL_AYAH=$initialAyah" +
            if (layoutSwitch) "&$ARG_LAYOUT_SWITCH=true" else ""

    fun reciteRoute(surahNumber: Int, startAyah: Int = 1, endAyah: Int = -1): String =
        "recite/$surahNumber?$ARG_START_AYAH=$startAyah&$ARG_END_AYAH=$endAyah"

    fun commuteRoute(surahNumber: Int, startAyah: Int = 1, endAyah: Int = -1): String =
        "commute/$surahNumber?$ARG_START_AYAH=$startAyah&$ARG_END_AYAH=$endAyah"
}
