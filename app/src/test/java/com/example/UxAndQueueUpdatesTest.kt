package com.example

import com.example.data.AudioLoopMode
import com.example.data.AudioPlaybackState
import com.example.data.Ayah
import com.example.data.EveryAyahAudioPlayer
import com.example.data.QuranScriptFormatter
import com.example.data.SurahQueueItem
import com.example.ui.components.formatTranslationAttributionLines
import com.example.ui.reader.MushafRenderCluster
import com.example.ui.reader.groupMushafLineTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UxAndQueueUpdatesTest {

    @Test
    fun `multi-surah queue advances from last ayah of surah to ayah 1 of next surah`() {
        val queue = listOf(
            SurahQueueItem(surah = 1, ayahCount = 7),
            SurahQueueItem(surah = 112, ayahCount = 4),
            SurahQueueItem(surah = 114, ayahCount = 6)
        )
        val state = AudioPlaybackState(
            surah = 1,
            currentAyah = 7,
            rangeStartAyah = 1,
            rangeEndAyah = 7,
            surahQueue = queue,
            surahQueueIndex = 0,
            loopMode = AudioLoopMode.OFF
        )

        val next = EveryAyahAudioPlayer.computeNextStep(state)
        assertNotNull(next)
        assertEquals(112, next!!.surah)
        assertEquals(1, next.ayah)
        assertEquals(1, next.queueIndex)
        assertEquals(1, next.rangeStartAyah)
        assertEquals(4, next.rangeEndAyah)
    }

    @Test
    fun `multi-surah queue with LOOP_ALL_QUEUE wraps to first surah ayah 1`() {
        val queue = listOf(
            SurahQueueItem(surah = 112, ayahCount = 4),
            SurahQueueItem(surah = 113, ayahCount = 5)
        )
        val atEndOfQueue = AudioPlaybackState(
            surah = 113,
            currentAyah = 5,
            rangeStartAyah = 1,
            rangeEndAyah = 5,
            surahQueue = queue,
            surahQueueIndex = 1,
            loopMode = AudioLoopMode.LOOP_ALL_QUEUE
        )

        val next = EveryAyahAudioPlayer.computeNextStep(atEndOfQueue)
        assertNotNull(next)
        assertEquals(112, next!!.surah)
        assertEquals(1, next.ayah)
        assertEquals(0, next.queueIndex)
        assertEquals(4, next.rangeEndAyah)
    }

    @Test
    fun `multi-surah queue with LOOP_CURRENT_SURAH repeats current surah instead of advancing`() {
        val queue = listOf(
            SurahQueueItem(surah = 1, ayahCount = 7),
            SurahQueueItem(surah = 112, ayahCount = 4)
        )
        val state = AudioPlaybackState(
            surah = 1,
            currentAyah = 7,
            rangeStartAyah = 1,
            rangeEndAyah = 7,
            surahQueue = queue,
            surahQueueIndex = 0,
            loopMode = AudioLoopMode.LOOP_CURRENT_SURAH,
            loopRange = true
        )

        val next = EveryAyahAudioPlayer.computeNextStep(state)
        assertNotNull(next)
        assertEquals(1, next!!.surah)
        assertEquals(1, next.ayah)
        assertEquals(0, next.queueIndex)
    }

    @Test
    fun `multi-surah queue with loop OFF stops cleanly after final ayah of last surah`() {
        val queue = listOf(
            SurahQueueItem(surah = 112, ayahCount = 4),
            SurahQueueItem(surah = 113, ayahCount = 5)
        )
        val atEnd = AudioPlaybackState(
            surah = 113,
            currentAyah = 5,
            rangeStartAyah = 1,
            rangeEndAyah = 5,
            surahQueue = queue,
            surahQueueIndex = 1,
            loopMode = AudioLoopMode.OFF
        )

        assertNull(EveryAyahAudioPlayer.computeNextStep(atEnd))
    }

    @Test
    fun `translation attribution deduplicates publisher when already present in title`() {
        val (titleLine, captionLine) = formatTranslationAttributionLines(
            title = "Indonesian Translation - Sabiq Company",
            publisher = "Sabiq Company",
            source = "QuranEnc.com",
            version = "1.1.3",
            sourcePrefix = "Source"
        )

        assertEquals("Indonesian Translation - Sabiq Company", titleLine)
        assertEquals("Source: QuranEnc.com · v1.1.3", captionLine)
    }

    @Test
    fun `translation attribution includes publisher when distinct from title`() {
        val (titleLine, captionLine) = formatTranslationAttributionLines(
            title = "Saheeh International",
            publisher = "Al-Muntada Al-Islami",
            source = "QuranEnc.com",
            version = "v2.0",
            sourcePrefix = "Source"
        )

        assertEquals("Saheeh International", titleLine)
        assertEquals("Al-Muntada Al-Islami · Source: QuranEnc.com · v2.0", captionLine)
    }

    @Test
    fun `mushaf 15-line token clustering attaches ayah markers to preceding word so markers never orphan`() {
        val sampleAyah = Ayah(
            surah = 1,
            ayah = 6,
            juz = 1,
            displayWords = listOf("ٱهْدِنَا", "ٱلصِّرَٰطَ", "ٱلْمُسْتَقِيمَ"),
            matchWords = listOf("اهدنا", "الصراط", "المستقيم")
        )
        val tokens = listOf(
            QuranScriptFormatter.MushafLineToken.Word(sampleAyah, 0, "ٱهْدِنَا"),
            QuranScriptFormatter.MushafLineToken.Word(sampleAyah, 1, "ٱلصِّرَٰطَ"),
            QuranScriptFormatter.MushafLineToken.Word(sampleAyah, 2, "ٱلْمُسْتَقِيمَ"),
            QuranScriptFormatter.MushafLineToken.AyahMarker(sampleAyah, isSajdah = false)
        )

        val clusters = groupMushafLineTokens(tokens)
        assertEquals(3, clusters.size)
        val lastCluster = clusters.last() as MushafRenderCluster.WordWithOptionalMarker
        assertEquals("ٱلْمُسْتَقِيمَ", lastCluster.word.displayText)
        assertNotNull(lastCluster.marker)
        assertEquals(6, lastCluster.marker!!.ayah.ayah)
        assertTrue(clusters.none { it is MushafRenderCluster.StandaloneMarker })
    }

    @Test
    fun `updater cache file naming isolates re-uploaded assets and validates archive version`() {
        assertEquals(
            "ikhfa-b108-a991122.apk",
            com.example.update.AppUpdateController.cachedApkFileName(108, 991122L)
        )
        assertEquals(
            "ikhfa-b108.apk",
            com.example.update.AppUpdateController.cachedApkFileName(108, 0L)
        )
        assertTrue(
            com.example.update.AppUpdateController.isArchiveVersionValid(
                installedVersionCode = 107L,
                archiveVersionCode = 108L,
                expectedVersionCode = 108
            )
        )
        assertTrue(
            !com.example.update.AppUpdateController.isArchiveVersionValid(
                installedVersionCode = 108L,
                archiveVersionCode = 108L,
                expectedVersionCode = 108
            )
        )
        assertTrue(
            !com.example.update.AppUpdateController.isArchiveVersionValid(
                installedVersionCode = 107L,
                archiveVersionCode = 108L,
                expectedVersionCode = 109
            )
        )
    }
}
