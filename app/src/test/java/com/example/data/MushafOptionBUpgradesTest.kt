package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MushafOptionBUpgradesTest {

    @Test
    fun scriptStyle_autoPairsRecommendedArabicFontsAndSeparatesUthmaniFromImlaei() {
        assertTrue(ScriptStyle.UTHMANI.isRasmUthmani)
        assertTrue(ScriptStyle.UTHMANI_REGULAR.isRasmUthmani)
        assertTrue(ScriptStyle.SHEMERLY.isRasmUthmani)
        assertTrue(ScriptStyle.TAJWEED.isRasmUthmani)
        assertFalse(ScriptStyle.INDO_PAK.isRasmUthmani)
        assertFalse(ScriptStyle.LPMQ.isRasmUthmani)

        assertEquals(ArabicFontOption.KFGQPC_HAFS, ScriptStyle.UTHMANI.recommendedFont())
        assertEquals(ArabicFontOption.KFGQPC_HAFS, ScriptStyle.UTHMANI_REGULAR.recommendedFont())
        assertEquals(ArabicFontOption.KFGQPC_HAFS, ScriptStyle.SHEMERLY.recommendedFont())
        assertEquals(ArabicFontOption.INDOPAK_NASTALIQ, ScriptStyle.INDO_PAK.recommendedFont())
        assertEquals(ArabicFontOption.NOTO_NASKH_ARABIC, ScriptStyle.LPMQ.recommendedFont())

        assertEquals(ArabicFontOption.KFGQPC_HAFS, ReaderPreferences().arabicFontOption)
    }

    @Test
    fun rasmImlaeiFormatter_expandsUthmaniConventionsWhileKeepingOneToOneWordCount() {
        val uthmaniWords = listOf("ٱلصَّلَوٰةَ", "ٱلْكِتَٰبُ", "ءَامَنُوا۟", "ٱلرَّحۡمَٰنِ")
        val ayah = Ayah(
            surah = 2,
            ayah = 3,
            juz = 1,
            displayWords = uthmaniWords,
            matchWords = listOf("الصلاة", "الكتاب", "امنوا", "الرحمن")
        )

        val imlaei = QuranScriptFormatter.formatDisplayWords(ayah, ScriptStyle.LPMQ)
        assertEquals(uthmaniWords.size, imlaei.size)
        // As-Salah expands waw+dagger alif -> alif
        assertTrue("Expected alif in الصَّلَاةَ, got ${imlaei[0]}", imlaei[0].contains('ا') && !imlaei[0].contains('و'))
        // Al-Kitab expands medial dagger alif -> explicit alif
        assertTrue("Expected explicit alif in الْكِتَابُ, got ${imlaei[1]}", imlaei[1].contains("تَا"))
        // Amanu converts hamza+fatha+alif -> alif madda and strips silent round zero
        assertTrue("Expected آ in آمَنُوا, got ${imlaei[2]}", imlaei[2].startsWith("آ"))
        assertFalse(imlaei[2].contains('\u06DF'))
        // Ar-Rahman retains traditional fathah berdiri (dagger alif)
        assertTrue("Expected dagger alif preserved in الرحمن, got ${imlaei[3]}", imlaei[3].contains('\u0670'))

        // Rasm Uthmani keeps original unchanged
        val uthmani = QuranScriptFormatter.formatDisplayWords(ayah, ScriptStyle.UTHMANI)
        assertEquals(uthmaniWords, uthmani)
    }

    @Test
    fun madinahLineLayoutRepository_parsesQuranComResponseAndRoundTripsDiskCache() {
        val sampleApiJson = """
            {
              "verses": [
                {
                  "verse_key": "112:1",
                  "words": [
                    {"char_type_name": "word", "line_number": 3, "text_imlaei": "قُلْ", "text_indopak": "قُلۡ"},
                    {"char_type_name": "word", "line_number": 3, "text_imlaei": "هُوَ", "text_indopak": "هُوَ"},
                    {"char_type_name": "word", "line_number": 3, "text_imlaei": "اللَّهُ", "text_indopak": "اللّٰهُ"},
                    {"char_type_name": "word", "line_number": 3, "text_imlaei": "أَحَدٌ", "text_indopak": "اَحَدٌ"},
                    {"char_type_name": "end", "line_number": 3}
                  ]
                },
                {
                  "verse_key": "112:2",
                  "words": [
                    {"char_type_name": "word", "line_number": 4, "text_imlaei": "اللَّهُ", "text_indopak": "اللّٰهُ"},
                    {"char_type_name": "word", "line_number": 4, "text_imlaei": "الصَّمَدُ", "text_indopak": "الصَّمَدُ"},
                    {"char_type_name": "end", "line_number": 4}
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = DefaultMadinahLineLayoutRepository.parseQuranComPageResponse(604, sampleApiJson)
        assertNotNull(parsed)
        parsed!!
        assertEquals(604, parsed.pageNumber)
        assertEquals(3, parsed.wordLineNumbers[Triple(112, 1, 0)])
        assertEquals(3, parsed.wordLineNumbers[Triple(112, 1, 3)])
        assertEquals(3, parsed.ayahMarkerLines[112 to 1])
        assertEquals(4, parsed.wordLineNumbers[Triple(112, 2, 0)])
        assertEquals(4, parsed.ayahMarkerLines[112 to 2])
        assertEquals("قُلْ", parsed.imlaeiWords[Triple(112, 1, 0)])
        assertEquals("أَحَدٌ", parsed.imlaeiWords[Triple(112, 1, 3)])
        assertEquals("اللّٰهُ", parsed.indopakWords[Triple(112, 2, 0)])

        // Round-trip through disk cache serializer/parser
        val cachedJson = DefaultMadinahLineLayoutRepository.serializePageLineMap(parsed)
        val restored = DefaultMadinahLineLayoutRepository.parseCachedPageLineMap(cachedJson)
        assertNotNull(restored)
        assertEquals(parsed, restored)
    }

    @Test
    fun buildLinesFromExactMap_placesWordsOnExactMadinahLinesAndPrefersExactImlaeiText() {
        val ayah1 = Ayah(
            surah = 112,
            ayah = 1,
            juz = 30,
            displayWords = listOf("قُلۡ", "هُوَ", "ٱللَّهُ", "أَحَدٌ"),
            matchWords = listOf("قل", "هو", "الله", "احد")
        )
        val ayah2 = Ayah(
            surah = 112,
            ayah = 2,
            juz = 30,
            displayWords = listOf("ٱللَّهُ", "ٱلصَّمَدُ"),
            matchWords = listOf("الله", "الصمد")
        )
        val page = MushafPageContent(pageNumber = 604, juz = 30, hizb = 60, ayat = listOf(ayah1, ayah2))
        val lineMap = MadinahPageLineMap(
            pageNumber = 604,
            wordLineNumbers = mapOf(
                Triple(112, 1, 0) to 3,
                Triple(112, 1, 1) to 3,
                Triple(112, 1, 2) to 3,
                Triple(112, 1, 3) to 3,
                Triple(112, 2, 0) to 4,
                Triple(112, 2, 1) to 4
            ),
            ayahMarkerLines = mapOf(
                (112 to 1) to 3,
                (112 to 2) to 4
            ),
            imlaeiWords = mapOf(
                Triple(112, 1, 0) to "قُلْ",
                Triple(112, 1, 1) to "هُوَ",
                Triple(112, 1, 2) to "اللَّهُ",
                Triple(112, 1, 3) to "أَحَدٌ",
                Triple(112, 2, 0) to "اللَّهُ",
                Triple(112, 2, 1) to "الصَّمَدُ"
            )
        )

        val surahMap = mapOf(
            112 to SurahInfo(
                number = 112,
                arabicName = "الإخلاص",
                transliteration = "Al-Ikhlas",
                englishName = "The Sincerity",
                indonesianName = "Ikhlas",
                ayahCount = 4,
                revelationType = RevelationType.MECCAN,
                bismillah = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ",
                juzNumbers = listOf(30),
                juzStartAyahs = mapOf(30 to 1)
            )
        )

        val lines = QuranScriptFormatter.buildLinesFromExactMap(
            page = page,
            surahMap = surahMap,
            scriptStyle = ScriptStyle.LPMQ,
            lineMap = lineMap
        )

        val textLines = lines.filterIsInstance<QuranScriptFormatter.MushafLineItem.TextLine>()
        assertEquals(2, textLines.size)
        assertEquals(3, textLines[0].lineNumber)
        assertEquals(4, textLines[1].lineNumber)

        val line3Words = textLines[0].tokens.filterIsInstance<QuranScriptFormatter.MushafLineToken.Word>()
        assertEquals(listOf("قُلْ", "هُوَ", "اللَّهُ", "أَحَدٌ"), line3Words.map { it.displayText })

        // Null lineMap gracefully falls back offline without dropping words
        val fallbackLines = QuranScriptFormatter.buildLinesFromExactMap(
            page = page,
            surahMap = surahMap,
            scriptStyle = ScriptStyle.UTHMANI,
            lineMap = null
        )
        val fallbackWords = fallbackLines.filterIsInstance<QuranScriptFormatter.MushafLineItem.TextLine>()
            .sumOf { line -> line.tokens.count { it is QuranScriptFormatter.MushafLineToken.Word } }
        assertEquals(6, fallbackWords)
    }
}
