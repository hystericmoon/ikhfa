package com.example.align

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecitationAlignerTest {

    private fun buildFatihahAyah1And2(): List<ExpectedWord> {
        val pairs = listOf(
            "بِسْمِ" to "بسم",
            "ٱللَّهِ" to "الله",
            "ٱلرَّحْمَٰنِ" to "الرحمن",
            "ٱلرَّحِيمِ" to "الرحيم",
            "ٱلْحَمْدُ" to "الحمد",
            "لِلَّهِ" to "لله",
            "رَبِّ" to "رب",
            "ٱلْعَٰلَمِينَ" to "العالمين"
        )
        return pairs.mapIndexed { idx, (disp, match) ->
            ExpectedWord(
                surah = 1,
                ayah = if (idx < 4) 1 else 2,
                wordIndexInAyah = if (idx < 4) idx else idx - 4,
                globalIndex = idx,
                displayWord = disp,
                matchWord = match
            )
        }
    }

    @Test
    fun `normalizer strips tashkeel tatweel and normalizes Arabic letter forms`() {
        assertEquals("بسم الله الرحمن الرحيم", ArabicNormalizer.normalize("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"))
        assertEquals("اياك", ArabicNormalizer.normalize("إِيَّاكَ"))
        assertEquals("اهدي", ArabicNormalizer.normalize("أَهْدَىٰ"))
        assertEquals("الصلاه", ArabicNormalizer.normalize("ٱلصَّلَاةَ")) // ٱ -> ا, ة -> ه
        assertEquals("هدايه", ArabicNormalizer.normalize("هِدَايَةٌ"))
        assertEquals("مومن", ArabicNormalizer.normalize("مُؤْمِنٌ"))
        assertEquals("ملئكه".replace("ئ", "ي"), ArabicNormalizer.normalize("مَلَـٰٓئِكَةٌ"))
    }

    @Test
    fun `exact recitation marks all words correct and completes`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        val snap = aligner.processSpokenText("بسم الله الرحمن الرحيم الحمد لله رب العالمين")
        assertTrue(snap.isComplete)
        assertEquals(8, snap.correctCount)
        assertEquals(0, snap.skippedCount)
        assertEquals(0, snap.wrongCount)
        assertEquals(100, snap.accuracyPercent)
    }

    @Test
    fun `skip marks omitted words in between as SKIPPED and advances cursor`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.processWord("بسم")
        // Skip "الله" and "الرحمن", jump straight to "الرحيم" (within 6-word window)
        val snap = aligner.processWord("الرحيم")

        assertEquals(WordStatus.CORRECT, snap.words[0].status)
        assertEquals(WordStatus.SKIPPED, snap.words[1].status)
        assertEquals(WordStatus.SKIPPED, snap.words[2].status)
        assertEquals(WordStatus.CORRECT, snap.words[3].status)
        assertEquals(4, snap.cursor)
    }

    @Test
    fun `swap does not move cursor backward automatically`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.processWord("بسم")
        // User swaps "الرحمن" before "الله"
        val afterSecond = aligner.processWord("الرحمن")
        assertEquals(3, afterSecond.cursor)
        assertEquals(WordStatus.SKIPPED, afterSecond.words[1].status)
        assertEquals(WordStatus.CORRECT, afterSecond.words[2].status)

        // Now user says the swapped word "الله" — cursor must NOT move backward
        val afterSwappedBack = aligner.processWord("الله")
        assertTrue("Cursor must never move backward", afterSwappedBack.cursor >= 3)
        assertEquals(WordStatus.SKIPPED, afterSwappedBack.words[1].status)
    }

    @Test
    fun `repeat of immediately recited word is ignored without moving backward or marking wrong`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.processWord("بسم")
        aligner.processWord("الله")
        // User repeats "الله" twice (e.g. taking breath or tajweed restart)
        aligner.processWord("الله")
        val snapAfterRepeat = aligner.processWord("الله")

        assertEquals(2, snapAfterRepeat.cursor)
        assertEquals(0, snapAfterRepeat.wrongCount)

        // Continues cleanly
        val snapNext = aligner.processWord("الرحمن")
        assertEquals(WordStatus.CORRECT, snapNext.words[2].status)
        assertEquals(3, snapNext.cursor)
    }

    @Test
    fun `merge matches 1 spoken word against 2 consecutive expected words`() {
        val words = listOf(
            ExpectedWord(2, 21, 0, 0, "يَا", "يا"),
            ExpectedWord(2, 21, 1, 1, "أَيُّهَا", "أيها"),
            ExpectedWord(2, 21, 2, 2, "ٱلنَّاسُ", "الناس")
        )
        val aligner = RecitationAligner(words)
        // Transcription merged "يا" + "أيها" into "ياأيها"
        val snap = aligner.processWord("ياأيها")

        assertEquals(WordStatus.CORRECT, snap.words[0].status)
        assertEquals(WordStatus.CORRECT, snap.words[1].status)
        assertEquals(2, snap.cursor)

        val finalSnap = aligner.processWord("الناس")
        assertTrue(finalSnap.isComplete)
        assertEquals(3, finalSnap.correctCount)
    }

    @Test
    fun `split matches 2 consecutive spoken chunks against 1 expected word`() {
        val words = listOf(
            ExpectedWord(2, 21, 0, 0, "يَٰٓأَيُّهَا", "يا أيها"),
            ExpectedWord(2, 21, 1, 1, "ٱلنَّاسُ", "الناس")
        )
        val aligner = RecitationAligner(words)
        // Transcription emitted "يا" then "أيها" separately for 1 expected word
        aligner.processWord("يا")
        val snap = aligner.processWord("أيها")

        assertEquals(WordStatus.CORRECT, snap.words[0].status)
        assertEquals(1, snap.cursor)
        assertEquals(0, snap.wrongCount)
    }

    @Test
    fun `two consecutive non-matching words mark expected word WRONG and advance cursor`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.processWord("بسم")
        // Two completely unrelated words (< 0.5 similarity)
        val afterOneMiss = aligner.processWord("قمر")
        assertEquals(1, afterOneMiss.cursor)
        assertEquals(0, afterOneMiss.wrongCount)

        val afterTwoMisses = aligner.processWord("شمس")
        assertEquals(WordStatus.WRONG, afterTwoMisses.words[1].status)
        assertEquals(2, afterTwoMisses.cursor)
        assertEquals(1, afterTwoMisses.wrongCount)
    }

    @Test
    fun `peek counts as a hint once per word`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.peekWord(0)
        val snap = aligner.peekWord(0)
        assertEquals(1, snap.hintsUsed)
        assertTrue(snap.words[0].peeked)
    }

    @Test
    fun `repeating end of first ayah before second ayah does not mark second ayah wrong`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.processSpokenText("بسم الله الرحمن الرحيم")
        // User repeats the last 3 words of ayah 1 before continuing to ayah 2
        val afterRepeat = aligner.processSpokenText("الله الرحمن الرحيم")
        assertEquals(4, afterRepeat.cursor)
        assertEquals(0, afterRepeat.wrongCount)

        val afterAyah2 = aligner.processSpokenText("الحمد لله رب العالمين")
        assertTrue(afterAyah2.isComplete)
        assertEquals(8, afterAyah2.correctCount)
        assertEquals(0, afterAyah2.wrongCount)
    }

    @Test
    fun `opening bismillah before surah 2+ ayah 1 does not penalize ayah 1`() {
        val ikhlasAyah1 = listOf(
            ExpectedWord(112, 1, 0, 0, "قُلْ", "قل"),
            ExpectedWord(112, 1, 1, 1, "هُوَ", "هو"),
            ExpectedWord(112, 1, 2, 2, "ٱللَّهُ", "الله"),
            ExpectedWord(112, 1, 3, 3, "أَحَدٌ", "أحد")
        )
        val aligner = RecitationAligner(ikhlasAyah1)
        val afterBismillah = aligner.processSpokenText("اعوذ بالله من الشيطان الرجيم بسم الله الرحمن الرحيم")
        assertEquals(0, afterBismillah.cursor)
        assertEquals(0, afterBismillah.wrongCount)

        val afterAyah1 = aligner.processSpokenText("قل هو الله احد")
        assertTrue(afterAyah1.isComplete)
        assertEquals(4, afterAyah1.correctCount)
        assertEquals(0, afterAyah1.wrongCount)
    }

    @Test
    fun `re-reciting a wrong word directly clears the error and resumes after it`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.processWord("بسم")
        // Two unrelated words mark "الله" (index 1) WRONG and advance cursor to index 2.
        aligner.processWord("غلط")
        val afterWrong = aligner.processWord("خطأ")
        assertEquals(WordStatus.WRONG, afterWrong.words[1].status)
        assertEquals(1, afterWrong.wrongCount)
        assertEquals(2, afterWrong.cursor)

        // User self-corrects by reciting "الله" again.
        val afterFix = aligner.processWord("الله")
        assertEquals(WordStatus.CORRECT, afterFix.words[1].status)
        assertEquals(0, afterFix.wrongCount)
        assertEquals(2, afterFix.cursor)

        // Continuing forward finishes cleanly.
        val done = aligner.processSpokenText("الرحمن الرحيم الحمد لله رب العالمين")
        assertTrue(done.isComplete)
        assertEquals(8, done.correctCount)
        assertEquals(0, done.wrongCount)
    }

    @Test
    fun `restarting one word before a wrong word clears the error and continues`() {
        val aligner = RecitationAligner(buildFatihahAyah1And2())
        aligner.processWord("بسم")
        aligner.processWord("غلط")
        val afterWrong = aligner.processWord("خطأ")
        assertEquals(WordStatus.WRONG, afterWrong.words[1].status)

        // Restart from "بسم" then read "الله الرحمن"
        val afterRestart = aligner.processSpokenText("بسم الله الرحمن")
        assertEquals(WordStatus.CORRECT, afterRestart.words[0].status)
        assertEquals(WordStatus.CORRECT, afterRestart.words[1].status)
        assertEquals(WordStatus.CORRECT, afterRestart.words[2].status)
        assertEquals(0, afterRestart.wrongCount)
        assertEquals(3, afterRestart.cursor)
    }
}
