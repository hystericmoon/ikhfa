package com.example

import com.example.audio.AcousticMirrorAnalyzer
import com.example.audio.PaceVerdict
import com.example.data.AcousticContourParser
import com.example.data.AppLanguage
import com.example.data.ConceptSearchParser
import com.example.data.MutashabihTrapKind
import com.example.data.MutashabihatTrapsParser
import com.example.data.PackAssetLoader
import com.example.data.QuranHadithLinkParser
import com.example.data.SurahSectionParser
import com.example.data.WordMeaningParser
import com.example.data.WordTimingSpan
import com.example.memorization.StarterJourneys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class ColabTenXSuiteTest {

    private fun openPackText(filename: String): String {
        val candidates = listOf(
            File("src/main/assets/packs/$filename"),
            File("app/src/main/assets/packs/$filename")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Missing pack asset $filename (cwd=${File(".").absolutePath})")
        return file.inputStream().use { PackAssetLoader.readMaybeGzipText(it) }
    }

    @Test
    fun bundledMutashabihatTraps_parseCleanlyAndCoverAllKinds() {
        val traps = MutashabihatTrapsParser.parseJson(openPackText("mutashabihat_traps.json.gz"))
        assertTrue("Expected >= 900 fused traps, got ${traps.size}", traps.size >= 900)
        val kinds = traps.map { it.kind }.toSet()
        assertTrue(MutashabihTrapKind.OPENING in kinds)
        assertTrue(MutashabihTrapKind.ENDING in kinds)
        assertTrue(MutashabihTrapKind.INTERIOR in kinds)
        assertTrue(traps.all { it.surah1 in 1..114 && it.surah2 in 1..114 && it.ayah1 >= 1 && it.ayah2 >= 1 })
        assertTrue(traps.all { it.diffIndices1.isNotEmpty() || it.diffIndices2.isNotEmpty() })
    }

    @Test
    fun bundledColabAcousticContours_coverHusaryAlafasyAndMinshawi() {
        listOf("husary", "alafasy", "minshawi").forEach { reciter ->
            val map = AcousticContourParser.parseJson(openPackText("acoustic_contours/$reciter.json.gz"))
            assertTrue("Expected >= 6220 ayahs for $reciter, got ${map.size}", map.size >= 6220)
            val fatihah = map[1001]
            assertNotNull("Missing 1:1 for $reciter", fatihah)
            assertEquals(32, fatihah!!.pitchBins.size)
            assertEquals(32, fatihah.energyBins.size)
            assertTrue(fatihah.pitchBins.any { it > 0f })
            assertEquals(4, fatihah.wordDurationsMs.size)
        }
    }

    @Test
    fun bundledQuranHadithLinks_containVerifiedPointersWithoutHadithText() {
        val raw = openPackText("quran_hadith_links.json.gz")
        val links = QuranHadithLinkParser.parseJson(raw)
        assertTrue("Expected >= 700 linked ayahs, got ${links.size}", links.size >= 700)
        val totalPointers = links.values.sumOf { it.size }
        assertTrue("Expected >= 2000 pointers, got $totalPointers", totalPointers >= 2000)
        val ayatKursi = links[2255].orEmpty()
        assertTrue("Expected Bukhari 2311 linked to 2:255", ayatKursi.any { it.ref == "bukhari:2311" })
        val validBooks = setOf("bukhari", "muslim", "abudawud", "tirmidhi", "nasai", "ibnmajah")
        assertTrue(links.values.flatten().all { it.bookKey in validBooks && it.hadithNumber > 0 })
    }

    @Test
    fun bundledConceptSearch_matchesEnglishIndonesianAndArabic() {
        val concepts = ConceptSearchParser.parseJson(openPackText("concept_search.json.gz"))
        assertTrue("Expected >= 25 concepts, got ${concepts.size}", concepts.size >= 25)
        assertTrue(concepts.all { it.key.isNotBlank() && it.titleEn.isNotBlank() && it.titleId.isNotBlank() })
        assertTrue(concepts.all { it.ayat.isNotEmpty() })

        assertEquals("anxiety", ConceptSearchParser.rankConcepts(concepts, "galau").first().key)
        assertEquals("anxiety", ConceptSearchParser.rankConcepts(concepts, "anxious").first().key)
        assertEquals("provision", ConceptSearchParser.rankConcepts(concepts, "rezeki").first().key)
        assertEquals("parents", ConceptSearchParser.rankConcepts(concepts, "orang tua").first().key)
        assertEquals("patience", ConceptSearchParser.rankConcepts(concepts, "صبر").first().key)
    }

    @Test
    fun bundledSurahSections_coverAll114SurahsWithAyatAlKursi() {
        val sections = SurahSectionParser.parseJson(openPackText("surah_sections.json.gz"))
        assertEquals(114, sections.size)
        val baqara = sections[2].orEmpty()
        assertTrue(baqara.any { it.startAyah == 255 && it.endAyah == 255 && it.titleEn.contains("Kursi") })
        val kahf = sections[18].orEmpty()
        assertTrue(kahf.any { it.titleId.contains("Ashabul Kahfi") })
        assertTrue(sections.values.flatten().all { it.startAyah in 1..it.endAyah })
    }

    @Test
    fun acousticMirrorAnalyzer_detectsSinePitchAndPaceVerdicts() {
        val sr = 16_000
        val seconds = 2.0
        val count = (sr * seconds).toInt()
        val buf = ByteBuffer.allocate(44 + count * 2).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + count * 2)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1)
        buf.putShort(1)
        buf.putInt(sr)
        buf.putInt(sr * 2)
        buf.putShort(2)
        buf.putShort(16)
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(count * 2)
        for (i in 0 until count) {
            val sample = (sin(2.0 * PI * 200.0 * i / sr) * 0.6 * 32767.0).toInt().toShort()
            buf.putShort(sample)
        }
        val wav = buf.array()

        val balanced = AcousticMirrorAnalyzer.analyzeWavBytes(
            wav,
            qariWordTimings = listOf(WordTimingSpan(0, 1000), WordTimingSpan(1000, 2000))
        )
        assertNotNull(balanced)
        assertEquals(32, balanced!!.energyBins.size)
        assertEquals(32, balanced.pitchBins.size)
        assertTrue(balanced.pitchBins.any { it > 0f })
        assertEquals(PaceVerdict.BALANCED, balanced.verdict)

        val faster = AcousticMirrorAnalyzer.analyzeWavBytes(
            wav,
            qariWordTimings = listOf(WordTimingSpan(0, 3500))
        )
        assertEquals(PaceVerdict.FASTER_THAN_QARI, faster!!.verdict)

        val slower = AcousticMirrorAnalyzer.analyzeWavBytes(
            wav,
            qariWordTimings = listOf(WordTimingSpan(0, 1000))
        )
        assertEquals(PaceVerdict.SLOWER_THAN_QARI, slower!!.verdict)

        val rhythm = AcousticMirrorAnalyzer.qariRhythmFromWordTimings(
            listOf(WordTimingSpan(0, 500), WordTimingSpan(900, 1500)),
            bins = 16
        )
        assertEquals(16, rhythm.size)
        assertTrue(rhythm.any { it > 0.5f } && rhythm.any { it < 0.3f })
    }

    @Test
    fun colabDropInParsers_decodeContoursMeaningsAndHadithPointers() {
        val contourJson = """{"version":1,"reciterId":"husary","binsPerAyah":4,"ayahs":{"1:1":{"f0":[0,128,255,1],"amp":[0,128,255,64],"wdur":[300,500]}}}"""
        val contours = AcousticContourParser.parseJson(contourJson)
        val c = contours[1001]
        assertNotNull(c)
        assertEquals(0f, c!!.pitchBins[0], 0.001f)
        assertEquals(1f, c.pitchBins[2], 0.01f)
        assertEquals(listOf(300, 500), c.wordDurationsMs)

        val meaningJson = """{"version":1,"roots":["رحم"],"en":["Most Merciful"],"id":["Maha Penyayang"],"ayahs":{"1:1":[[0,0,0],[-1,-1,-1]]}}"""
        val parsed = WordMeaningParser.parseJson(meaningJson)
        assertFalse(parsed.isEmpty)
        val entry = parsed.getWordMeaning(1, 1, 0)
        assertEquals("Most Merciful", entry?.localizedMeaning(AppLanguage.ENGLISH))
        assertEquals("Maha Penyayang", entry?.localizedMeaning(AppLanguage.INDONESIAN))
        assertEquals("رحم", entry?.root)
        assertEquals(1, parsed.getRootFamily("رحم").size)

        val linksJson = """{"version":1,"links":{"2:255":[["bukhari",2311,95],["muslim",810,92]]}}"""
        val links = QuranHadithLinkParser.parseJson(linksJson)
        assertEquals(2, links[2255]?.size)
        assertEquals("bukhari:2311", links[2255]?.first()?.ref)
    }

    @Test
    fun starterJourneys_areValidAndNonEmpty() {
        assertTrue(StarterJourneys.all.size >= 4)
        StarterJourneys.all.forEach { j ->
            assertTrue(j.targetDays > 0)
            assertTrue(j.dailyAyatGoal > 0)
            assertTrue(j.firstSurah in 1..114)
            assertTrue(j.firstStartAyah in 1..j.firstEndAyah)
        }
    }
}
