package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WordTimingRepositoryTest {

    private fun gzipBytes(text: String): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        return baos.toByteArray()
    }

    @Test
    fun parseGzipStream_readsMetadataAndTimings() {
        val json = """
            {
              "version": 1,
              "reciterId": "alafasy",
              "everyAyahFolder": "Alafasy_128kbps",
              "model": "wav2vec2-test",
              "ayahCount": 2,
              "meanConfidence": 0.9234,
              "ayahs": {
                "1:1": [[100, 500], [500, 1100], [1200, 1800], [1900, 2600]],
                "2:1": [[250, 4200]]
              }
            }
        """.trimIndent()

        val parsed = WordTimingParser.parseGzipStream(ByteArrayInputStream(gzipBytes(json)))

        assertEquals(1, parsed.version)
        assertEquals("alafasy", parsed.reciterId)
        assertEquals("Alafasy_128kbps", parsed.everyAyahFolder)
        assertEquals(2, parsed.ayahCount)
        assertEquals(0.9234, parsed.meanConfidence, 0.0001)
        assertEquals(
            listOf(
                WordTimingSpan(100, 500),
                WordTimingSpan(500, 1100),
                WordTimingSpan(1200, 1800),
                WordTimingSpan(1900, 2600)
            ),
            parsed.getAyahTimings(1, 1)
        )
        assertEquals(listOf(WordTimingSpan(250, 4200)), parsed.getAyahTimings(2, 1))
        assertNull(parsed.getAyahTimings(9, 9))
    }

    @Test
    fun findActiveWordIndex_handlesBoundariesAndGaps() {
        val json = """
            {"version":1,"reciterId":"alafasy","everyAyahFolder":"Alafasy_128kbps","ayahCount":2,"meanConfidence":0.95,"ayahs":{"1:1":[[100,500],[500,1100],[1300,1800],[2000,2600]],"2:1":[[250,4200]]}}
        """.trimIndent()
        val timings = WordTimingParser.parseJson(json)

        // Negative and leading silence before word 0
        assertNull(timings.findActiveWordIndex(1, 1, -10L))
        assertNull(timings.findActiveWordIndex(1, 1, 0L))
        assertNull(timings.findActiveWordIndex(1, 1, 99L))

        // Exact start and inside word 0
        assertEquals(0, timings.findActiveWordIndex(1, 1, 100L))
        assertEquals(0, timings.findActiveWordIndex(1, 1, 499L))

        // Touching boundary end[0] == start[1] advances cleanly to word 1
        assertEquals(1, timings.findActiveWordIndex(1, 1, 500L))
        assertEquals(1, timings.findActiveWordIndex(1, 1, 1100L))

        // Inter-word CTC gap (1100 < pos < 1300) holds word 1 smoothly without flicker
        assertEquals(1, timings.findActiveWordIndex(1, 1, 1200L))
        assertEquals(1, timings.findActiveWordIndex(1, 1, 1299L))

        // Advances at exact start of word 2
        assertEquals(2, timings.findActiveWordIndex(1, 1, 1300L))
        assertEquals(2, timings.findActiveWordIndex(1, 1, 1999L))

        // Final word and trailing echo
        assertEquals(3, timings.findActiveWordIndex(1, 1, 2000L))
        assertEquals(3, timings.findActiveWordIndex(1, 1, 5000L))

        // Single-word ayah (2:1)
        assertNull(timings.findActiveWordIndex(2, 1, 249L))
        assertEquals(0, timings.findActiveWordIndex(2, 1, 250L))
        assertEquals(0, timings.findActiveWordIndex(2, 1, 4200L))

        // Missing ayah
        assertNull(timings.findActiveWordIndex(3, 1, 1000L))
    }

    @Test
    fun missingReciterReturnsCleanFallback() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AssetWordTimingRepository(context)

        assertFalse(repo.hasTimings("nonexistent_reciter"))
        assertFalse(repo.loadReciter("nonexistent_reciter"))
        assertNull(repo.findActiveWordIndex("nonexistent_reciter", 1, 1, 500L))
        assertNull(repo.getAyahTimings("nonexistent_reciter", 1, 1))
    }

    @Test
    fun bundledAlafasyTimingsMatchQuranAyatOneToOne() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AssetWordTimingRepository(context)
        val quran = AssetQuranRepository(context)

        assertTrue("Expected bundled timings for alafasy", repo.hasTimings("alafasy"))
        assertTrue("Expected alafasy timings to load cleanly", repo.loadReciter("alafasy"))

        val allAyat = quran.getAllAyat()
        assertEquals(6236, allAyat.size)

        var mismatchedCount = 0
        var nonMonotonicCount = 0
        for (ayah in allAyat) {
            val spans = repo.getAyahTimings("alafasy", ayah.surah, ayah.ayah)
            if (spans == null || spans.size != ayah.displayWords.size) {
                mismatchedCount++
                continue
            }
            var prevEnd = 0
            for (span in spans) {
                if (span.startMs < 0 || span.endMs < span.startMs || span.startMs < prevEnd) {
                    nonMonotonicCount++
                    break
                }
                prevEnd = span.endMs
            }
        }

        assertEquals("Every ayah timing count must match displayWords.size 1-to-1", 0, mismatchedCount)
        assertEquals("All timestamps must be non-negative and monotonic", 0, nonMonotonicCount)

        // Spot-check key ayahs
        listOf(1 to 1, 1 to 2, 2 to 1, 2 to 282).forEach { (surah, ayahNum) ->
            val ayah = allAyat.first { it.surah == surah && it.ayah == ayahNum }
            val spans = repo.getAyahTimings("alafasy", surah, ayahNum)
            assertNotNull("Missing spot-check $surah:$ayahNum", spans)
            assertEquals("Spot-check count mismatch $surah:$ayahNum", ayah.displayWords.size, spans!!.size)
            assertNotNull(
                "Expected active word at start of first word for $surah:$ayahNum",
                repo.findActiveWordIndex("alafasy", surah, ayahNum, spans.first().startMs.toLong())
            )
        }
    }

    @Test
    fun bundledAll15RecitersMatchQuranAyatOneToOne() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val quran = AssetQuranRepository(context)
        val allAyat = quran.getAllAyat()
        assertEquals(6236, allAyat.size)
        assertEquals(20, ReciterOption.entries.size)

        val kursi = allAyat.first { it.surah == 2 && it.ayah == 255 }
        val failures = mutableListOf<String>()

        for (reciter in ReciterOption.entries) {
            // Fresh repository per reciter so only one timing table lives in heap at a time.
            val repo = AssetWordTimingRepository(context)
            if (!repo.hasTimings(reciter.id)) {
                failures.add("${reciter.id}: missing timing asset")
                continue
            }
            if (!repo.loadReciter(reciter.id)) {
                failures.add("${reciter.id}: failed to load")
                continue
            }
            var mismatched = 0
            var nonMonotonic = 0
            for (ayah in allAyat) {
                val spans = repo.getAyahTimings(reciter.id, ayah.surah, ayah.ayah)
                if (spans == null || spans.size != ayah.displayWords.size) {
                    mismatched++
                    continue
                }
                var prevEnd = 0
                for (span in spans) {
                    if (span.startMs < 0 || span.endMs < span.startMs || span.startMs < prevEnd) {
                        nonMonotonic++
                        break
                    }
                    prevEnd = span.endMs
                }
            }
            if (mismatched > 0) failures.add("${reciter.id}: $mismatched word-count mismatches")
            if (nonMonotonic > 0) failures.add("${reciter.id}: $nonMonotonic non-monotonic ayahs")

            val firstSpan = repo.getAyahTimings(reciter.id, 1, 1)?.firstOrNull()
            if (firstSpan == null || repo.findActiveWordIndex(reciter.id, 1, 1, firstSpan.startMs.toLong()) != 0) {
                failures.add("${reciter.id}: failed active-word lookup on 1:1")
            }
            val phrases = repo.getAyahPhraseSpans(reciter.id, 2, 255, kursi.displayWords)
            if (phrases.size < 2) {
                failures.add("${reciter.id}: expected >= 2 phrase spans for 2:255, got ${phrases.size}")
            }
        }

        assertTrue("Timing asset validation failures:\n${failures.joinToString("\n")}", failures.isEmpty())
    }

    @Test
    fun parseV2PausesAndPhraseSpans_usesPauseTable() {
        val json = """
            {
              "version": 2,
              "reciterId": "husary",
              "everyAyahFolder": "Husary_128kbps",
              "ayahCount": 1,
              "meanConfidence": 0.94,
              "ayahs": {
                "2:1": [
                  [100, 500], [600, 1000], [1100, 1500], [1600, 2000],
                  [2400, 2800], [2900, 3300], [3400, 3800], [3900, 4300],
                  [4800, 5200], [5300, 5700]
                ]
              },
              "pauses": {
                "2:1": [3, 7]
              }
            }
        """.trimIndent()

        val parsed = WordTimingParser.parseJson(json)
        assertEquals(2, parsed.version)
        assertEquals(listOf(3, 7), parsed.getAyahPauseIndices(2, 1))

        val words = List(10) { "w$it" }
        val phrases = parsed.getAyahPhraseSpans(2, 1, words)
        assertEquals(3, phrases.size)
        assertEquals(0, phrases[0].startWordIndex)
        assertEquals(3, phrases[0].endWordIndex)
        assertEquals(70L, phrases[0].startMs)
        assertEquals(2375L, phrases[0].endMs)
        assertEquals(4, phrases[1].startWordIndex)
        assertEquals(7, phrases[1].endWordIndex)
        assertEquals(8, phrases[2].startWordIndex)
        assertEquals(9, phrases[2].endWordIndex)
        assertNull(phrases[2].endMs)
    }

    @Test
    fun wordAudioClipWindow_v1MaddSafeAndV2Refined() {
        val v1Json = """
            {"version":1,"reciterId":"alafasy","everyAyahFolder":"Alafasy_128kbps","ayahCount":1,"meanConfidence":0.92,"ayahs":{"2:255":[[100,500],[1041,1201],[2762,3322]]}}
        """.trimIndent()
        val v1 = WordTimingParser.parseJson(v1Json)
        val v1MaddClip = v1.getWordAudioClipWindow(2, 255, 1)
        assertNotNull(v1MaddClip)
        assertEquals(1001L, v1MaddClip!!.startMs)
        assertTrue("v1 Madd clip must not clip at 1201ms", v1MaddClip.endMs!! > 2200L)
        assertNull(v1.getWordAudioClipWindow(2, 255, 2)!!.endMs)

        val v2Json = """
            {"version":2,"reciterId":"husary","everyAyahFolder":"Husary_128kbps","ayahCount":1,"meanConfidence":0.94,"ayahs":{"2:255":[[100,500],[1041,2500],[2762,3322]]}}
        """.trimIndent()
        val v2 = WordTimingParser.parseJson(v2Json)
        val v2Clip = v2.getWordAudioClipWindow(2, 255, 1)
        assertNotNull(v2Clip)
        assertEquals(2545L, v2Clip!!.endMs)
    }

    @Test
    fun whisperWindow_coalescesShortParticlesAndCapsDuration() {
        val json = """
            {"version":2,"reciterId":"husary","everyAyahFolder":"Husary_128kbps","ayahCount":1,"meanConfidence":0.94,"ayahs":{"1:1":[[100,280],[350,900],[1000,5500],[5600,6200]]}}
        """.trimIndent()
        val timings = WordTimingParser.parseJson(json)

        // Short particle (180ms) coalesces with word 1
        val particle = timings.getWhisperWindow(1, 1, 0)
        assertNotNull(particle)
        assertEquals(60L, particle!!.startMs)
        assertEquals(945L, particle.endMs)

        // Long word is capped at startMs + 2800ms
        val capped = timings.getWhisperWindow(1, 1, 2)
        assertNotNull(capped)
        assertEquals(960L, capped!!.startMs)
        assertEquals(3760L, capped.endMs)
    }

    @Test
    fun bundledAlafasy_ayatAlKursiMaddAndPhraseSpans() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AssetWordTimingRepository(context)
        val quran = AssetQuranRepository(context)
        assertTrue(repo.loadReciter("alafasy"))

        val allAyat = quran.getAllAyat()
        val alFatihah1 = allAyat.first { it.surah == 1 && it.ayah == 1 }
        assertTrue(repo.getAyahPhraseSpans("alafasy", 1, 1, alFatihah1.displayWords).isEmpty())

        val kursi = allAyat.first { it.surah == 2 && it.ayah == 255 }
        val maddClip = repo.getWordAudioClipWindow("alafasy", 2, 255, 1)
        assertNotNull(maddClip)
        val duration = maddClip!!.endMs!! - maddClip.startMs
        assertTrue("Expected Ayat al-Kursi word 1 (لَآ) duration > 1000ms, got $duration", duration > 1000L)

        val phrases = repo.getAyahPhraseSpans("alafasy", 2, 255, kursi.displayWords)
        assertTrue("Expected >= 2 phrase spans for Ayat al-Kursi", phrases.size >= 2)
        assertEquals(0, phrases.first().startWordIndex)
        assertEquals(kursi.displayWords.lastIndex, phrases.last().endWordIndex)
        assertNull(phrases.last().endMs)
        for (i in 1 until phrases.size) {
            assertEquals(phrases[i - 1].endWordIndex + 1, phrases[i].startWordIndex)
            assertTrue(phrases[i].startMs >= phrases[i - 1].startMs)
        }
    }
}
