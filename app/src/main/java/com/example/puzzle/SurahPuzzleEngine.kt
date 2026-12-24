package com.example.puzzle

import com.example.align.ArabicNormalizer
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.SurahInfo
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Ordering modes for the Juz 30 Surah Puzzle map.
 */
enum class PuzzleSortOrder {
    SHORTEST_FIRST,
    SURAH_ORDER
}

/**
 * Bite-size playable stage inside a Surah.
 * Short Surahs (<= 7 ayahs) have a single full-Surah stage;
 * longer Surahs are split into 5–6 ayah stages.
 */
data class SurahPuzzleStage(
    val surahNumber: Int,
    val stageIndex: Int, // 0-based
    val totalStages: Int,
    val startAyah: Int,
    val endAyah: Int
) {
    val stageKey: String
        get() = "${surahNumber}_$stageIndex"

    val ayahCount: Int
        get() = (endAyah - startAyah + 1).coerceAtLeast(1)
}

data class PuzzleWordTile(
    val id: String,
    val text: String
)

data class PuzzleTextChoice(
    val id: String,
    val text: String,
    val isCorrect: Boolean
)

sealed interface AyahSequenceSlot {
    data class Shown(val ayah: Ayah) : AyahSequenceSlot
    data class Missing(val ayahNumber: Int) : AyahSequenceSlot
}

sealed interface PuzzleQuestion {
    val id: String
    val surah: Int
    val targetAyahNumber: Int
    val latinHint: String?
    val translationHint: String?

    /**
     * Type 1: Show an ayah with 1–2 blank word slots; kids tap Arabic word tiles
     * from a shuffled bottom tray (including 2–3 distractors) to fill the blanks in order.
     */
    data class FillMissingWords(
        override val id: String,
        override val surah: Int,
        val ayah: Ayah,
        val blankIndices: List<Int>,
        val correctWords: List<String>,
        val wordChoices: List<PuzzleWordTile>,
        override val latinHint: String?,
        override val translationHint: String?
    ) : PuzzleQuestion {
        override val targetAyahNumber: Int get() = ayah.ayah
    }

    /**
     * Type 2: Show the opening words of an ayah and ask kids to tap
     * the matching continuation chunk from 3–4 choices.
     */
    data class ContinueAyah(
        override val id: String,
        override val surah: Int,
        val ayah: Ayah,
        val promptWords: List<String>,
        val choices: List<PuzzleTextChoice>,
        override val latinHint: String?,
        override val translationHint: String?
    ) : PuzzleQuestion {
        override val targetAyahNumber: Int get() = ayah.ayah
    }

    /**
     * Type 3: Show a Surah ayah sequence with one missing ayah slot
     * (e.g., Ayah 1 -> [ ___ ] -> Ayah 3); kids pick the missing full-ayah card from 3–4 choices.
     */
    data class FillMissingAyah(
        override val id: String,
        override val surah: Int,
        val targetAyah: Ayah,
        val sequenceSlots: List<AyahSequenceSlot>,
        val choices: List<PuzzleTextChoice>,
        override val latinHint: String?,
        override val translationHint: String?
    ) : PuzzleQuestion {
        override val targetAyahNumber: Int get() = targetAyah.ayah
    }
}

data class PuzzleRound(
    val surah: SurahInfo,
    val stage: SurahPuzzleStage,
    val questions: List<PuzzleQuestion>
)

/**
 * Pure, deterministic-when-seeded puzzle generator for Juz 30 (Surahs 78–114).
 */
object SurahPuzzleEngine {

    val JUZ_30_SURAH_RANGE: IntRange = 78..114
    const val MAX_SINGLE_STAGE_AYAHS = 7
    const val TARGET_STAGE_SIZE = 6

    private val FALLBACK_JUZ30_WORDS = listOf(
        "ٱللَّهُ", "رَبِّ", "ٱلنَّاسِ", "ٱلۡحَقِّ", "ٱلصَّبۡرِ",
        "خُسۡرٍ", "ٱلۡكَوۡثَرَ", "أَحَدٌ", "ٱلصَّمَدُ", "ٱلۡفَلَقِ",
        "يَوۡمِ", "ٱلدِّينِ", "عَظِيمٍ", "مُبِينٍ", "كَرِيمٍ"
    )

    private val FALLBACK_JUZ30_CHUNKS = listOf(
        "إِنَّ ٱلۡإِنسَٰنَ لَفِي خُسۡرٍ",
        "قُلۡ هُوَ ٱللَّهُ أَحَدٌ",
        "ٱللَّهُ ٱلصَّمَدُ",
        "لَمۡ يَلِدۡ وَلَمۡ يُولَدۡ",
        "إِنَّآ أَعۡطَيۡنَٰكَ ٱلۡكَوۡثَرَ",
        "فَصَلِّ لِرَبِّكَ وَٱنۡحَرۡ",
        "قُلۡ أَعُوذُ بِرَبِّ ٱلۡفَلَقِ",
        "قُلۡ أَعُوذُ بِرَبِّ ٱلنَّاسِ",
        "مَلِكِ ٱلنَّاسِ",
        "إِلَٰهِ ٱلنَّاسِ"
    )

    fun filterAndSortJuz30Surahs(
        allSurahs: List<SurahInfo>,
        sortOrder: PuzzleSortOrder
    ): List<SurahInfo> {
        val juz30 = allSurahs.filter { it.number in JUZ_30_SURAH_RANGE }
        return when (sortOrder) {
            PuzzleSortOrder.SHORTEST_FIRST -> juz30.sortedWith(
                compareBy<SurahInfo> { it.ayahCount }.thenByDescending { it.number }
            )
            PuzzleSortOrder.SURAH_ORDER -> juz30.sortedBy { it.number }
        }
    }

    /**
     * Splits a Surah into kid-friendly stages:
     * - <= 7 ayahs: 1 full-Surah stage
     * - > 7 ayahs: balanced bite-size stages of ~5–6 ayahs (never leaving a 1–2 ayah orphan stage).
     */
    fun computeStages(surahNumber: Int, ayahCount: Int): List<SurahPuzzleStage> {
        val safeCount = ayahCount.coerceAtLeast(1)
        if (safeCount <= MAX_SINGLE_STAGE_AYAHS) {
            return listOf(
                SurahPuzzleStage(
                    surahNumber = surahNumber,
                    stageIndex = 0,
                    totalStages = 1,
                    startAyah = 1,
                    endAyah = safeCount
                )
            )
        }

        val stageCount = ceil(safeCount.toDouble() / TARGET_STAGE_SIZE.toDouble()).toInt().coerceAtLeast(2)
        val baseSize = safeCount / stageCount
        val extra = safeCount % stageCount

        val stages = mutableListOf<SurahPuzzleStage>()
        var cursor = 1
        for (idx in 0 until stageCount) {
            val size = baseSize + if (idx < extra) 1 else 0
            val end = (cursor + size - 1).coerceAtMost(safeCount)
            stages.add(
                SurahPuzzleStage(
                    surahNumber = surahNumber,
                    stageIndex = idx,
                    totalStages = stageCount,
                    startAyah = cursor,
                    endAyah = end
                )
            )
            cursor = end + 1
        }
        return stages
    }

    /**
     * Computes aggregate 0–3 star rating for a Surah based on its completed stages.
     */
    fun computeSurahStars(
        surahNumber: Int,
        stageCount: Int,
        stageStarsMap: Map<String, Int>
    ): Int {
        if (stageCount <= 0) return 0
        if (stageCount == 1) {
            return (stageStarsMap["${surahNumber}_0"] ?: 0).coerceIn(0, 3)
        }
        var sum = 0
        for (idx in 0 until stageCount) {
            sum += (stageStarsMap["${surahNumber}_$idx"] ?: 0).coerceIn(0, 3)
        }
        if (sum == 0) return 0
        val avg = (sum.toFloat() / stageCount.toFloat()).roundToInt().coerceIn(1, 3)
        // 3 stars means mastered, so it needs every stage done.
        val allDone = countCompletedStages(surahNumber, stageCount, stageStarsMap) == stageCount
        return if (allDone) avg else minOf(avg, 2)
    }

    fun countCompletedStages(
        surahNumber: Int,
        stageCount: Int,
        stageStarsMap: Map<String, Int>
    ): Int {
        var done = 0
        for (idx in 0 until stageCount) {
            if ((stageStarsMap["${surahNumber}_$idx"] ?: 0) > 0) done++
        }
        return done
    }

    /**
     * Celebratory kid-friendly 1–3 star calculation upon completing a round.
     */
    fun calculateStars(totalQuestions: Int, mistakes: Int): Int {
        if (totalQuestions <= 0) return 1
        return when {
            mistakes == 0 -> 3
            mistakes <= 2 || (mistakes.toFloat() / totalQuestions.toFloat()) <= 0.35f -> 2
            else -> 1
        }
    }

    /**
     * Generates a blended round containing all 3 question types
     * (`FillMissingWords`, `ContinueAyah`, `FillMissingAyah`) for the given Surah stage.
     */
    fun generateRound(
        surah: SurahInfo,
        stage: SurahPuzzleStage,
        surahAyat: List<Ayah>,
        juz30AyatPool: List<Ayah>,
        latinByAyah: Map<Int, String> = emptyMap(),
        translationsByAyah: Map<Int, AyahTranslation> = emptyMap(),
        random: Random = Random.Default
    ): PuzzleRound {
        val stageAyat = surahAyat.filter { it.ayah in stage.startAyah..stage.endAyah }
            .ifEmpty { surahAyat }
        require(stageAyat.isNotEmpty()) { "Surah ${surah.number} has no ayat for stage ${stage.stageIndex}" }

        val questions = mutableListOf<PuzzleQuestion>()

        // Pick candidates for each question type so every round blends all 3 types cleanly.
        val multiWordAyat = stageAyat.filter { it.displayWords.size >= 2 }
        val wordFillCandidates = if (multiWordAyat.isNotEmpty()) multiWordAyat else stageAyat
        val continueCandidates = if (multiWordAyat.isNotEmpty()) multiWordAyat else stageAyat

        // Question 1: Fill Missing Words (preferring early/mid ayah with >= 2 words)
        val q1Ayah = wordFillCandidates.first()
        questions.add(
            buildFillMissingWordsQuestion(
                id = "q_${surah.number}_${stage.stageIndex}_0_fill_words",
                ayah = q1Ayah,
                surahAyat = surahAyat,
                juz30Pool = juz30AyatPool,
                latin = latinByAyah[q1Ayah.ayah],
                translation = translationsByAyah[q1Ayah.ayah]?.text,
                random = random
            )
        )

        // Question 2: Continue the Ayah (preferring a different multi-word ayah if available)
        val q2Ayah = continueCandidates.getOrElse(1) { continueCandidates.first() }
        questions.add(
            buildContinueAyahQuestion(
                id = "q_${surah.number}_${stage.stageIndex}_1_continue",
                ayah = q2Ayah,
                stageAyat = stageAyat,
                surahAyat = surahAyat,
                juz30Pool = juz30AyatPool,
                latin = latinByAyah[q2Ayah.ayah],
                translation = translationsByAyah[q2Ayah.ayah]?.text,
                random = random
            )
        )

        // Question 3: Fill the Missing Ayah (classic sequence slot: Ayah N-1 -> [ ___ ] -> Ayah N+1)
        val missingAyahTarget = when {
            stageAyat.size >= 3 -> stageAyat[stageAyat.size / 2]
            stageAyat.size == 2 -> stageAyat[1]
            else -> stageAyat.first()
        }
        questions.add(
            buildFillMissingAyahQuestion(
                id = "q_${surah.number}_${stage.stageIndex}_2_missing_ayah",
                targetAyah = missingAyahTarget,
                stageAyat = stageAyat,
                surahAyat = surahAyat,
                juz30Pool = juz30AyatPool,
                latin = latinByAyah[missingAyahTarget.ayah],
                translation = translationsByAyah[missingAyahTarget.ayah]?.text,
                random = random
            )
        )

        // Question 4: Second Fill Missing Words on another ayah in the stage
        val q4Ayah = wordFillCandidates.lastOrNull { it.ayah != q1Ayah.ayah } ?: wordFillCandidates.first()
        questions.add(
            buildFillMissingWordsQuestion(
                id = "q_${surah.number}_${stage.stageIndex}_3_fill_words",
                ayah = q4Ayah,
                surahAyat = surahAyat,
                juz30Pool = juz30AyatPool,
                latin = latinByAyah[q4Ayah.ayah],
                translation = translationsByAyah[q4Ayah.ayah]?.text,
                random = random
            )
        )

        // Question 5 (for stages with >= 4 ayahs): Extra Continue or Missing Ayah for richness
        if (stageAyat.size >= 4) {
            val q5ContinueCandidate = continueCandidates.firstOrNull {
                it.ayah != q2Ayah.ayah && it.ayah != q1Ayah.ayah
            } ?: continueCandidates.last()
            questions.add(
                buildContinueAyahQuestion(
                    id = "q_${surah.number}_${stage.stageIndex}_4_continue",
                    ayah = q5ContinueCandidate,
                    stageAyat = stageAyat,
                    surahAyat = surahAyat,
                    juz30Pool = juz30AyatPool,
                    latin = latinByAyah[q5ContinueCandidate.ayah],
                    translation = translationsByAyah[q5ContinueCandidate.ayah]?.text,
                    random = random
                )
            )
        }

        // Question 6 (for 5–6+ ayah stages): Second Fill Missing Ayah on a different position
        if (stageAyat.size >= 5) {
            val secondMissing = stageAyat.lastOrNull { it.ayah != missingAyahTarget.ayah }
            if (secondMissing != null) {
                questions.add(
                    buildFillMissingAyahQuestion(
                        id = "q_${surah.number}_${stage.stageIndex}_5_missing_ayah",
                        targetAyah = secondMissing,
                        stageAyat = stageAyat,
                        surahAyat = surahAyat,
                        juz30Pool = juz30AyatPool,
                        latin = latinByAyah[secondMissing.ayah],
                        translation = translationsByAyah[secondMissing.ayah]?.text,
                        random = random
                    )
                )
            }
        }

        return PuzzleRound(
            surah = surah,
            stage = stage,
            questions = questions
        )
    }

    private fun buildFillMissingWordsQuestion(
        id: String,
        ayah: Ayah,
        surahAyat: List<Ayah>,
        juz30Pool: List<Ayah>,
        latin: String?,
        translation: String?,
        random: Random
    ): PuzzleQuestion.FillMissingWords {
        val words = ayah.displayWords.filter { it.isNotBlank() }
        val blankCount = if (words.size >= 4) 2 else 1

        // Prefer non-first words when possible so kids have an opening cue
        val selectableIndices = if (words.size >= 3) {
            (1 until words.size).toList()
        } else {
            words.indices.toList()
        }
        val blankIndices = selectableIndices
            .shuffled(random)
            .take(blankCount)
            .sorted()

        val correctWords = blankIndices.map { words[it] }
        val correctNormalized = correctWords.map { normalizeForDedupe(it) }.toSet()

        val distractors = collectDistractorWords(
            needed = 3,
            excludeNormalized = correctNormalized,
            surahAyat = surahAyat,
            juz30Pool = juz30Pool,
            random = random
        )

        val tiles = buildList {
            correctWords.forEachIndexed { idx, w ->
                add(PuzzleWordTile(id = "${id}_c_$idx", text = w))
            }
            distractors.forEachIndexed { idx, w ->
                add(PuzzleWordTile(id = "${id}_d_$idx", text = w))
            }
        }.shuffled(random)

        return PuzzleQuestion.FillMissingWords(
            id = id,
            surah = ayah.surah,
            ayah = ayah,
            blankIndices = blankIndices,
            correctWords = correctWords,
            wordChoices = tiles,
            latinHint = latin,
            translationHint = translation
        )
    }

    private fun buildContinueAyahQuestion(
        id: String,
        ayah: Ayah,
        stageAyat: List<Ayah>,
        surahAyat: List<Ayah>,
        juz30Pool: List<Ayah>,
        latin: String?,
        translation: String?,
        random: Random
    ): PuzzleQuestion.ContinueAyah {
        val words = ayah.displayWords.filter { it.isNotBlank() }

        val (promptWords, correctContinuation) = if (words.size >= 2) {
            val splitAt = when {
                words.size <= 3 -> 1
                words.size <= 6 -> 2
                else -> 3
            }.coerceIn(1, words.size - 1)
            val tailWords = words.subList(splitAt, minOf(words.size, splitAt + 5))
            words.subList(0, splitAt) to tailWords.joinToString(" ")
        } else {
            // Single-word ayah edge case: prompt is the ayah, continuation is the next ayah in stage
            val nextAyah = stageAyat.firstOrNull { it.ayah == ayah.ayah + 1 }
                ?: surahAyat.firstOrNull { it.ayah != ayah.ayah }
                ?: ayah
            words to nextAyah.displayText
        }

        val targetWordLen = correctContinuation.split(" ").size.coerceAtLeast(1)
        val distractorChunks = collectDistractorChunks(
            needed = 3,
            correctText = correctContinuation,
            preferredWordLen = targetWordLen,
            excludeAyahNumber = ayah.ayah,
            surahAyat = surahAyat,
            juz30Pool = juz30Pool,
            random = random
        )

        val choices = buildList {
            add(PuzzleTextChoice(id = "${id}_correct", text = correctContinuation, isCorrect = true))
            distractorChunks.forEachIndexed { idx, chunk ->
                add(PuzzleTextChoice(id = "${id}_dist_$idx", text = chunk, isCorrect = false))
            }
        }.shuffled(random)

        return PuzzleQuestion.ContinueAyah(
            id = id,
            surah = ayah.surah,
            ayah = ayah,
            promptWords = promptWords,
            choices = choices,
            latinHint = latin,
            translationHint = translation
        )
    }

    private fun buildFillMissingAyahQuestion(
        id: String,
        targetAyah: Ayah,
        stageAyat: List<Ayah>,
        surahAyat: List<Ayah>,
        juz30Pool: List<Ayah>,
        latin: String?,
        translation: String?,
        random: Random
    ): PuzzleQuestion.FillMissingAyah {
        val targetIdx = stageAyat.indexOfFirst { it.ayah == targetAyah.ayah }.coerceAtLeast(0)
        val windowStart = when {
            stageAyat.size <= 3 -> 0
            targetIdx == 0 -> 0
            targetIdx == stageAyat.lastIndex -> (stageAyat.size - 3).coerceAtLeast(0)
            else -> targetIdx - 1
        }
        val windowEnd = minOf(stageAyat.size, windowStart + 3)
        val windowAyat = stageAyat.subList(windowStart, windowEnd)

        val slots = windowAyat.map { a ->
            if (a.ayah == targetAyah.ayah) {
                AyahSequenceSlot.Missing(a.ayah)
            } else {
                AyahSequenceSlot.Shown(a)
            }
        }

        val shownNormalized = windowAyat.map { normalizeForDedupe(it.displayText) }.toSet()
        val shownAyahNumsInSurah = windowAyat.map { it.ayah }.toSet()
        val distractorAyatTexts = collectDistractorFullAyat(
            needed = 3,
            targetAyah = targetAyah,
            excludeNormalized = shownNormalized,
            excludeSurahAyahNumbers = shownAyahNumsInSurah,
            surahAyat = surahAyat,
            juz30Pool = juz30Pool,
            random = random
        )

        val choices = buildList {
            add(PuzzleTextChoice(id = "${id}_correct", text = targetAyah.displayText, isCorrect = true))
            distractorAyatTexts.forEachIndexed { idx, text ->
                add(PuzzleTextChoice(id = "${id}_dist_$idx", text = text, isCorrect = false))
            }
        }.shuffled(random)

        return PuzzleQuestion.FillMissingAyah(
            id = id,
            surah = targetAyah.surah,
            targetAyah = targetAyah,
            sequenceSlots = slots,
            choices = choices,
            latinHint = latin,
            translationHint = translation
        )
    }

    private fun collectDistractorWords(
        needed: Int,
        excludeNormalized: Set<String>,
        surahAyat: List<Ayah>,
        juz30Pool: List<Ayah>,
        random: Random
    ): List<String> {
        val seen = excludeNormalized.toMutableSet()
        val picked = mutableListOf<String>()

        fun tryAddFrom(words: List<String>) {
            for (word in words.shuffled(random)) {
                if (picked.size >= needed) return
                val trimmed = word.trim()
                if (trimmed.isBlank()) continue
                val norm = normalizeForDedupe(trimmed)
                if (norm.isNotEmpty() && seen.add(norm)) {
                    picked.add(trimmed)
                }
            }
        }

        tryAddFrom(surahAyat.flatMap { it.displayWords })
        if (picked.size < needed) {
            tryAddFrom(juz30Pool.flatMap { it.displayWords }.shuffled(random).take(120))
        }
        if (picked.size < needed) {
            tryAddFrom(FALLBACK_JUZ30_WORDS)
        }
        return picked
    }

    private fun collectDistractorChunks(
        needed: Int,
        correctText: String,
        preferredWordLen: Int,
        excludeAyahNumber: Int,
        surahAyat: List<Ayah>,
        juz30Pool: List<Ayah>,
        random: Random
    ): List<String> {
        val seen = mutableSetOf(normalizeForDedupe(correctText))
        val picked = mutableListOf<String>()

        fun extractChunk(ayah: Ayah): String? {
            val words = ayah.displayWords.filter { it.isNotBlank() }
            if (words.isEmpty()) return null
            return if (words.size <= preferredWordLen) {
                words.joinToString(" ")
            } else {
                val start = (words.size - preferredWordLen).coerceAtLeast(1)
                words.subList(start, words.size).joinToString(" ")
            }
        }

        val sameSurahCandidates = surahAyat.filter { it.ayah != excludeAyahNumber }.shuffled(random)
        for (a in sameSurahCandidates) {
            if (picked.size >= needed) break
            val chunk = extractChunk(a) ?: continue
            val norm = normalizeForDedupe(chunk)
            if (norm.isNotEmpty() && seen.add(norm)) {
                picked.add(chunk)
            }
        }

        if (picked.size < needed) {
            val juzCandidates = juz30Pool.filter { it.surah != surahAyat.firstOrNull()?.surah }
                .shuffled(random)
                .take(80)
            for (a in juzCandidates) {
                if (picked.size >= needed) break
                val chunk = extractChunk(a) ?: continue
                val norm = normalizeForDedupe(chunk)
                if (norm.isNotEmpty() && seen.add(norm)) {
                    picked.add(chunk)
                }
            }
        }

        if (picked.size < needed) {
            for (fallback in FALLBACK_JUZ30_CHUNKS.shuffled(random)) {
                if (picked.size >= needed) break
                val norm = normalizeForDedupe(fallback)
                if (norm.isNotEmpty() && seen.add(norm)) {
                    picked.add(fallback)
                }
            }
        }

        return picked
    }

    private fun collectDistractorFullAyat(
        needed: Int,
        targetAyah: Ayah,
        excludeNormalized: Set<String>,
        excludeSurahAyahNumbers: Set<Int>,
        surahAyat: List<Ayah>,
        juz30Pool: List<Ayah>,
        random: Random
    ): List<String> {
        val seen = excludeNormalized.toMutableSet()
        val picked = mutableListOf<String>()
        val targetWordCount = targetAyah.displayWords.size.coerceAtLeast(1)

        // 1. Prefer unshown ayahs from the same Surah
        val sameSurahOthers = surahAyat.filter { it.ayah !in excludeSurahAyahNumbers }.shuffled(random)
        for (a in sameSurahOthers) {
            if (picked.size >= needed) break
            val txt = a.displayText.trim()
            val norm = normalizeForDedupe(txt)
            if (txt.isNotEmpty() && norm.isNotEmpty() && seen.add(norm)) {
                picked.add(txt)
            }
        }

        // 2. Fill remaining distractors from Juz 30 ayahs of comparable length (so choice cards feel balanced)
        if (picked.size < needed) {
            val similarLengthJuz = juz30Pool
                .filter { it.surah != targetAyah.surah }
                .sortedBy { kotlin.math.abs(it.displayWords.size - targetWordCount) }
                .take(60)
                .shuffled(random)
            for (a in similarLengthJuz) {
                if (picked.size >= needed) break
                val txt = a.displayText.trim()
                val norm = normalizeForDedupe(txt)
                if (txt.isNotEmpty() && norm.isNotEmpty() && seen.add(norm)) {
                    picked.add(txt)
                }
            }
        }

        // 3. Final hardcoded Juz 30 safety fallback
        if (picked.size < needed) {
            for (fallback in FALLBACK_JUZ30_CHUNKS.shuffled(random)) {
                if (picked.size >= needed) break
                val norm = normalizeForDedupe(fallback)
                if (norm.isNotEmpty() && seen.add(norm)) {
                    picked.add(fallback)
                }
            }
        }

        return picked
    }

    private fun normalizeForDedupe(text: String): String {
        val normalized = ArabicNormalizer.normalize(text).trim()
        return normalized.ifEmpty { text.trim() }
    }
}
