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
}
