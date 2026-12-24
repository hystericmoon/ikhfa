package com.example.memorization

import com.example.align.AlignedWord
import com.example.align.WordStatus
import com.example.data.Ayah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.TimeZone
import kotlin.math.ceil

/** Calendar day in [zone] as days since 1970-01-01, so streaks and due dates roll at local midnight. */
fun localEpochDay(millis: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): Long =
    Math.floorDiv(millis + zone.getOffset(millis), 86_400_000L)

/** Rows written by older versions stored a UTC day, so the day is always re-derived from the timestamp. */
internal fun List<RecitationSessionEntity>.withLocalDays(
    zone: TimeZone = TimeZone.getDefault()
): List<RecitationSessionEntity> = map { session ->
    val day = localEpochDay(session.completedAtMillis, zone)
    if (session.epochDay == day) session else session.copy(epochDay = day)
}

private const val DAY_POLL_MS = 60_000L

// Polled rather than slept until midnight: delay() does not advance in deep sleep and the zone can change.
private fun observeLocalEpochDay(): Flow<Long> = flow {
    while (true) {
        emit(localEpochDay())
        delay(DAY_POLL_MS)
    }
}.distinctUntilChanged()

/**
 * Per-ayah session accuracy for ayat whose words have all been evaluated and that contain at least
 * one word outside [previouslyRecorded] (global indices already saved by this session).
 */
internal fun fullyRecitedAyahAccuracy(
    words: List<AlignedWord>,
    previouslyRecorded: Set<Int> = emptySet()
): Map<Int, Int> = words
    .groupBy { it.expected.ayah }
    .filterValues { ayahWords ->
        ayahWords.none { it.status == WordStatus.PENDING } &&
            ayahWords.any { it.expected.globalIndex !in previouslyRecorded }
    }
    .mapValues { (_, ayahWords) ->
        val correct = ayahWords.count { it.status == WordStatus.CORRECT }
        ((correct.toDouble() / ayahWords.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

/** Items of [incoming] whose natural key is in neither [existing] nor earlier in [incoming]. */
internal fun <T, K> newByKey(existing: List<T>, incoming: List<T>, key: (T) -> K): List<T> {
    val seen = existing.mapTo(HashSet()) { key(it) }
    return incoming.filter { seen.add(key(it)) }
}

data class ReviewQueueItem(
    val surah: Int,
    val startAyah: Int,
    val endAyah: Int,
    val juz: Int,
    val averageAccuracy: Int,
    val dueSinceEpochDay: Long
)

data class JuzProgress(
    val juzNumber: Int,
    val totalAyat: Int,
    val memorizedAyat: Int,
    val memorizingAyat: Int
) {
    val progressFraction: Float
        get() = if (totalAyat > 0) memorizedAyat.toFloat() / totalAyat.toFloat() else 0f
}

data class WeakSpotAyah(
    val surah: Int,
    val ayah: Int,
    val totalFriction: Int,
    val weakWords: List<WordHeatmapEntity>
)

data class AdaptivePlanProgress(
    val plan: HifzPlanEntity,
    val completedAyat: Int,
    val remainingAyat: Int,
    val remainingDays: Int,
    val todayQuotaAyat: Int,
    val progressFraction: Float
)

data class BackupImportResult(
    val memorizationCount: Int,
    val sessionCount: Int,
    val heatmapCount: Int,
    val planCount: Int,
    val presetCount: Int
)

class MemorizationRepository(
    private val dao: MemorizationDao
) {
    fun currentEpochDay(): Long = localEpochDay()

    val allMemorization: Flow<Map<Pair<Int, Int>, MemorizationStatus>> =
        dao.observeAllMemorization().map { list ->
            list.associate { (it.surah to it.ayah) to parseStatus(it.status) }
        }

    val allEntities: Flow<List<AyahMemorizationEntity>> = dao.observeAllMemorization()

    val recentSessions: Flow<List<RecitationSessionEntity>> =
        dao.observeRecentSessions().map { it.withLocalDays() }

    val allSessions: Flow<List<RecitationSessionEntity>> =
        dao.observeAllSessions().map { it.withLocalDays() }

    val streakDays: Flow<Int> =
        combine(dao.observeSessionTimes(), observeLocalEpochDay()) { times, today ->
            SpacedRepetition.calculateStreakDays(times.mapTo(HashSet()) { localEpochDay(it) }, today)
        }

    val hifzPlans: Flow<List<HifzPlanEntity>> = dao.observeHifzPlans()

    val salahPresets: Flow<List<SalahPresetEntity>> = dao.observeSalahPresets()

    val allNotes: Flow<List<AyahNoteEntity>> = dao.observeAllNotes()

    fun observeNotesForSurah(surah: Int): Flow<Map<Int, AyahNoteEntity>> =
        dao.observeNotesForSurah(surah).map { list -> list.associateBy { it.ayah } }

    suspend fun saveAyahNote(surah: Int, ayah: Int, noteText: String, tag: String = "MNEMONIC") {
        val trimmed = noteText.trim()
        if (trimmed.isEmpty()) {
            dao.deleteNote(surah, ayah)
        } else {
            dao.upsertNote(
                AyahNoteEntity(
                    surah = surah,
                    ayah = ayah,
                    noteText = trimmed,
                    tag = tag,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteAyahNote(surah: Int, ayah: Int) {
        dao.deleteNote(surah, ayah)
    }

    val weakSpotAyat: Flow<List<WeakSpotAyah>> = dao.observeAllWordHeatmaps().map { words ->
        words
            .filter { it.frictionScore > 0 }
            .groupBy { it.surah to it.ayah }
            .map { (key, list) ->
                WeakSpotAyah(
                    surah = key.first,
                    ayah = key.second,
                    totalFriction = list.sumOf { it.frictionScore },
                    weakWords = list.sortedByDescending { it.frictionScore }
                )
            }
            .sortedByDescending { it.totalFriction }
    }

    fun observeWordHeatmapsForSurah(surah: Int): Flow<Map<Pair<Int, Int>, WordHeatmapEntity>> =
        dao.observeWordHeatmapsForSurah(surah).map { list ->
            list.associateBy { it.ayah to it.wordIndex }
        }

    suspend fun getFragileWordKeysInRange(
        surah: Int,
        startAyah: Int,
        endAyah: Int
    ): Set<Pair<Int, Int>> {
        return dao.getWordHeatmapsInRange(surah, startAyah, endAyah)
            .filter { it.frictionScore > 0 && it.cleanStreak < 2 }
            .map { it.ayah to it.wordIndex }
            .toSet()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeDueReviewQueue(): Flow<List<ReviewQueueItem>> =
        observeLocalEpochDay()
            .flatMapLatest { today -> dao.observeDueReviews(today) }
            .map { dueList -> groupContiguousReviewRanges(dueList) }

    fun observeSurahStatuses(surah: Int): Flow<Map<Int, MemorizationStatus>> =
        dao.observeSurahMemorization(surah).map { list ->
            list.associate { it.ayah to parseStatus(it.status) }
        }

    suspend fun setAyahStatus(surah: Int, ayah: Int, juz: Int, status: MemorizationStatus) {
        val today = currentEpochDay()
        val existing = dao.getRangeMemorization(surah, ayah, ayah).firstOrNull()
        val entry = AyahMemorizationEntity(
            surah = surah,
            ayah = ayah,
            juz = juz,
            status = status.name,
            lastAccuracy = existing?.lastAccuracy ?: 0,
            reviewCount = existing?.reviewCount ?: 0,
            intervalDays = if (status == MemorizationStatus.MEMORIZED) maxOf(existing?.intervalDays ?: 1, 1) else 0,
            nextReviewEpochDay = when (status) {
                MemorizationStatus.NOT_STARTED -> 0L
                MemorizationStatus.MEMORIZING -> today
                MemorizationStatus.MEMORIZED -> today + 1
            },
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsert(entry)
    }

    suspend fun setSurahStatus(ayat: List<Ayah>, status: MemorizationStatus) {
        if (ayat.isEmpty()) return
        val today = currentEpochDay()
        val now = System.currentTimeMillis()
        val entries = ayat.map { ayah ->
            AyahMemorizationEntity(
                surah = ayah.surah,
                ayah = ayah.ayah,
                juz = ayah.juz,
                status = status.name,
                lastAccuracy = if (status == MemorizationStatus.MEMORIZED) 100 else 0,
                reviewCount = if (status == MemorizationStatus.MEMORIZED) 1 else 0,
                intervalDays = if (status == MemorizationStatus.MEMORIZED) 1 else 0,
                nextReviewEpochDay = when (status) {
                    MemorizationStatus.NOT_STARTED -> 0L
                    MemorizationStatus.MEMORIZING -> today
                    MemorizationStatus.MEMORIZED -> today + 1
                },
                updatedAtMillis = now
            )
        }
        dao.upsertAll(entries)
    }

    /**
     * Saves a recitation session. With [alignedWords], only fully recited ayat are scheduled (each on
     * its own accuracy) and the session row spans the evaluated ayat; without, the whole range is
     * scheduled on [accuracyPercent]. [previouslyRecorded] holds global word indices this recitation
     * has already saved, so a resumed session is not counted twice.
     */
    suspend fun recordSessionAndScheduleReview(
        surah: Int,
        startAyah: Int,
        endAyah: Int,
        juzByAyah: Map<Int, Int>,
        hideMode: String,
        accuracyPercent: Int,
        correctCount: Int,
        skippedCount: Int,
        wrongCount: Int,
        hintsUsed: Int,
        durationSeconds: Long,
        alignedWords: List<AlignedWord> = emptyList(),
        hesitatedWordGlobalIndices: Set<Int> = emptySet(),
        previouslyRecorded: Set<Int> = emptySet()
    ) {
        val now = System.currentTimeMillis()
        val today = currentEpochDay()
        val newWords = alignedWords.filter { it.expected.globalIndex !in previouslyRecorded }
        val evaluatedAyat = newWords
            .filter { it.status != WordStatus.PENDING }
            .map { it.expected.ayah }
        if (alignedWords.isNotEmpty() && evaluatedAyat.isEmpty()) return

        val session = RecitationSessionEntity(
            surah = surah,
            startAyah = evaluatedAyat.minOrNull() ?: startAyah,
            endAyah = evaluatedAyat.maxOrNull() ?: endAyah,
            hideMode = hideMode,
            accuracyPercent = accuracyPercent,
            correctCount = correctCount,
            skippedCount = skippedCount,
            wrongCount = wrongCount,
            hintsUsed = hintsUsed,
            durationSeconds = durationSeconds,
            completedAtMillis = now,
            epochDay = today
        )

        val accuracyByAyah = if (alignedWords.isEmpty()) {
            (startAyah..endAyah).associateWith { accuracyPercent }
        } else {
            fullyRecitedAyahAccuracy(alignedWords, previouslyRecorded)
        }

        val existingMap = dao.getRangeMemorization(surah, startAyah, endAyah)
            .associateBy { it.ayah }

        val updated = accuracyByAyah.map { (ayahNum, ayahAccuracy) ->
            val prev = existingMap[ayahNum]
            val prevStatus = parseStatus(prev?.status)
            val schedule = SpacedRepetition.computeNextReview(
                currentIntervalDays = prev?.intervalDays ?: 0,
                reviewCount = prev?.reviewCount ?: 0,
                accuracyPercent = ayahAccuracy,
                todayEpochDay = today,
                currentStatus = prevStatus
            )
            AyahMemorizationEntity(
                surah = surah,
                ayah = ayahNum,
                juz = prev?.juz ?: (juzByAyah[ayahNum] ?: 1),
                status = schedule.suggestedStatus.name,
                lastAccuracy = ayahAccuracy,
                reviewCount = (prev?.reviewCount ?: 0) + 1,
                intervalDays = schedule.nextIntervalDays,
                nextReviewEpochDay = schedule.nextReviewEpochDay,
                updatedAtMillis = now
            )
        }

        // Update word-level mistake, peek, and hesitation heatmap
        val heatmapUpdates = mutableListOf<WordHeatmapEntity>()
        if (newWords.isNotEmpty()) {
            val existingHeatmaps = dao.getWordHeatmapsInRange(surah, startAyah, endAyah)
                .associateBy { it.ayah to it.wordIndex }

            for (word in newWords) {
                val exp = word.expected
                val hesitated = exp.globalIndex in hesitatedWordGlobalIndices
                val prev = existingHeatmaps[exp.ayah to exp.wordIndexInAyah]
                val hadIssue = word.status == WordStatus.WRONG ||
                    word.status == WordStatus.SKIPPED ||
                    word.peeked ||
                    hesitated

                if (hadIssue || (prev != null && word.status == WordStatus.CORRECT)) {
                    heatmapUpdates.add(
                        WordHeatmapEntity(
                            surah = exp.surah,
                            ayah = exp.ayah,
                            wordIndex = exp.wordIndexInAyah,
                            displayWord = exp.displayWord,
                            wrongCount = (prev?.wrongCount ?: 0) + if (word.status == WordStatus.WRONG) 1 else 0,
                            skipCount = (prev?.skipCount ?: 0) + if (word.status == WordStatus.SKIPPED) 1 else 0,
                            peekCount = (prev?.peekCount ?: 0) + if (word.peeked) 1 else 0,
                            hesitationCount = (prev?.hesitationCount ?: 0) + if (hesitated) 1 else 0,
                            cleanStreak = if (!hadIssue && word.status == WordStatus.CORRECT) {
                                (prev?.cleanStreak ?: 0) + 1
                            } else {
                                0
                            },
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }

        dao.writeSession(session, updated, heatmapUpdates)
    }

    suspend fun createHifzPlan(
        title: String,
        planType: String,
        targetJuz: Int?,
        targetSurah: Int?,
        totalAyat: Int,
        targetDays: Int
    ) {
        dao.insertHifzPlan(
            HifzPlanEntity(
                title = title,
                planType = planType,
                targetJuz = targetJuz,
                targetSurah = targetSurah,
                totalAyat = totalAyat.coerceAtLeast(1),
                startEpochDay = currentEpochDay(),
                targetDays = targetDays.coerceAtLeast(1)
            )
        )
    }

    suspend fun deleteHifzPlan(planId: Long) {
        dao.deleteHifzPlan(planId)
    }

    suspend fun saveSalahPreset(
        title: String,
        rakah1Surah: Int,
        rakah1StartAyah: Int,
        rakah1EndAyah: Int,
        rakah2Surah: Int,
        rakah2StartAyah: Int,
        rakah2EndAyah: Int
    ) {
        dao.insertSalahPreset(
            SalahPresetEntity(
                title = title,
                rakah1Surah = rakah1Surah,
                rakah1StartAyah = rakah1StartAyah,
                rakah1EndAyah = rakah1EndAyah,
                rakah2Surah = rakah2Surah,
                rakah2StartAyah = rakah2StartAyah,
                rakah2EndAyah = rakah2EndAyah
            )
        )
    }

    suspend fun deleteSalahPreset(presetId: Long) {
        dao.deleteSalahPreset(presetId)
    }

    suspend fun getWidgetSummaryOnce(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val today = currentEpochDay()
        val due = dao.countDueReviewsOnce(today)
        val days = dao.getSessionTimesOnce().mapTo(HashSet()) { localEpochDay(it) }
        val streak = SpacedRepetition.calculateStreakDays(days, today)
        due to streak
    }

    /**
     * Exports all local memorization progress, sessions, word heatmaps, plans, and Salah presets to JSON.
     */
    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("schemaVersion", 3)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val memArr = JSONArray()
        dao.getAllMemorizationOnce().forEach { e ->
            memArr.put(
                JSONObject().apply {
                    put("surah", e.surah)
                    put("ayah", e.ayah)
                    put("juz", e.juz)
                    put("status", e.status)
                    put("lastAccuracy", e.lastAccuracy)
                    put("reviewCount", e.reviewCount)
                    put("intervalDays", e.intervalDays)
                    put("nextReviewEpochDay", e.nextReviewEpochDay)
                    put("updatedAtMillis", e.updatedAtMillis)
                }
            )
        }
        root.put("memorization", memArr)

        val sessArr = JSONArray()
        dao.getAllSessionsOnce().forEach { s ->
            sessArr.put(
                JSONObject().apply {
                    put("surah", s.surah)
                    put("startAyah", s.startAyah)
                    put("endAyah", s.endAyah)
                    put("hideMode", s.hideMode)
                    put("accuracyPercent", s.accuracyPercent)
                    put("correctCount", s.correctCount)
                    put("skippedCount", s.skippedCount)
                    put("wrongCount", s.wrongCount)
                    put("hintsUsed", s.hintsUsed)
                    put("durationSeconds", s.durationSeconds)
                    put("completedAtMillis", s.completedAtMillis)
                    put("epochDay", s.epochDay)
                }
            )
        }
        root.put("sessions", sessArr)

        val heatArr = JSONArray()
        dao.getAllWordHeatmapsOnce().forEach { h ->
            heatArr.put(
                JSONObject().apply {
                    put("surah", h.surah)
                    put("ayah", h.ayah)
                    put("wordIndex", h.wordIndex)
                    put("displayWord", h.displayWord)
                    put("wrongCount", h.wrongCount)
                    put("skipCount", h.skipCount)
                    put("peekCount", h.peekCount)
                    put("hesitationCount", h.hesitationCount)
                    put("cleanStreak", h.cleanStreak)
                    put("updatedAtMillis", h.updatedAtMillis)
                }
            )
        }
        root.put("wordHeatmaps", heatArr)

        val plansArr = JSONArray()
        dao.getAllHifzPlansOnce().forEach { p ->
            plansArr.put(
                JSONObject().apply {
                    put("title", p.title)
                    put("planType", p.planType)
                    put("targetJuz", p.targetJuz ?: JSONObject.NULL)
                    put("targetSurah", p.targetSurah ?: JSONObject.NULL)
                    put("totalAyat", p.totalAyat)
                    put("startEpochDay", p.startEpochDay)
                    put("targetDays", p.targetDays)
                }
            )
        }
        root.put("hifzPlans", plansArr)

        val presetsArr = JSONArray()
        dao.getAllSalahPresetsOnce().forEach { sp ->
            presetsArr.put(
                JSONObject().apply {
                    put("title", sp.title)
                    put("rakah1Surah", sp.rakah1Surah)
                    put("rakah1StartAyah", sp.rakah1StartAyah)
                    put("rakah1EndAyah", sp.rakah1EndAyah)
                    put("rakah2Surah", sp.rakah2Surah)
                    put("rakah2StartAyah", sp.rakah2StartAyah)
                    put("rakah2EndAyah", sp.rakah2EndAyah)
                    put("createdAtMillis", sp.createdAtMillis)
                }
            )
        }
        root.put("salahPresets", presetsArr)

        val notesArr = JSONArray()
        dao.getAllNotesOnce().forEach { n ->
            notesArr.put(
                JSONObject().apply {
                    put("surah", n.surah)
                    put("ayah", n.ayah)
                    put("noteText", n.noteText)
                    put("tag", n.tag)
                    put("updatedAtMillis", n.updatedAtMillis)
                }
            )
        }
        root.put("ayahNotes", notesArr)

        root.toString(2)
    }

    /**
     * Imports a previously exported Ikhfa JSON backup into local Room storage
     * with strict bounds validation on every record.
     */
    suspend fun importBackupJson(json: String): BackupImportResult = withContext(Dispatchers.IO) {
        val root = JSONObject(json)
        val now = System.currentTimeMillis()
        val today = currentEpochDay()

        val memEntries = mutableListOf<AyahMemorizationEntity>()
        root.optJSONArray("memorization")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val surah = o.optInt("surah", -1)
                val ayah = o.optInt("ayah", -1)
                if (surah !in 1..114 || ayah !in 1..286) continue
                val validStatus = parseStatus(o.optString("status")).name
                memEntries.add(
                    AyahMemorizationEntity(
                        surah = surah,
                        ayah = ayah,
                        juz = o.optInt("juz", 1).coerceIn(1, 30),
                        status = validStatus,
                        lastAccuracy = o.optInt("lastAccuracy", 0).coerceIn(0, 100),
                        reviewCount = o.optInt("reviewCount", 0).coerceAtLeast(0),
                        intervalDays = o.optInt("intervalDays", 0).coerceAtLeast(0),
                        nextReviewEpochDay = o.optLong("nextReviewEpochDay", 0L).coerceAtLeast(0L),
                        updatedAtMillis = o.optLong("updatedAtMillis", now).coerceAtLeast(0L)
                    )
                )
            }
        }

        val sessions = mutableListOf<RecitationSessionEntity>()
        root.optJSONArray("sessions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val surah = o.optInt("surah", -1)
                val startAyah = o.optInt("startAyah", -1)
                val endAyah = o.optInt("endAyah", -1)
                if (surah !in 1..114 || startAyah !in 1..286 || endAyah !in startAyah..286) continue
                sessions.add(
                    RecitationSessionEntity(
                        surah = surah,
                        startAyah = startAyah,
                        endAyah = endAyah,
                        hideMode = o.optString("hideMode", "hide_upcoming").trim().take(32).ifBlank { "hide_upcoming" },
                        accuracyPercent = o.optInt("accuracyPercent", 0).coerceIn(0, 100),
                        correctCount = o.optInt("correctCount", 0).coerceAtLeast(0),
                        skippedCount = o.optInt("skippedCount", 0).coerceAtLeast(0),
                        wrongCount = o.optInt("wrongCount", 0).coerceAtLeast(0),
                        hintsUsed = o.optInt("hintsUsed", 0).coerceAtLeast(0),
                        durationSeconds = o.optLong("durationSeconds", 0L).coerceAtLeast(0L),
                        completedAtMillis = o.optLong("completedAtMillis", now).coerceAtLeast(0L),
                        epochDay = o.optLong("epochDay", today).coerceAtLeast(0L)
                    )
                )
            }
        }

        val heatEntries = mutableListOf<WordHeatmapEntity>()
        root.optJSONArray("wordHeatmaps")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val surah = o.optInt("surah", -1)
                val ayah = o.optInt("ayah", -1)
                val wordIndex = o.optInt("wordIndex", -1)
                if (surah !in 1..114 || ayah !in 1..286 || wordIndex < 0) continue
                heatEntries.add(
                    WordHeatmapEntity(
                        surah = surah,
                        ayah = ayah,
                        wordIndex = wordIndex,
                        displayWord = o.optString("displayWord", "").take(64),
                        wrongCount = o.optInt("wrongCount", 0).coerceAtLeast(0),
                        skipCount = o.optInt("skipCount", 0).coerceAtLeast(0),
                        peekCount = o.optInt("peekCount", 0).coerceAtLeast(0),
                        hesitationCount = o.optInt("hesitationCount", 0).coerceAtLeast(0),
                        cleanStreak = o.optInt("cleanStreak", 0).coerceAtLeast(0),
                        updatedAtMillis = o.optLong("updatedAtMillis", now).coerceAtLeast(0L)
                    )
                )
            }
        }

        val plans = mutableListOf<HifzPlanEntity>()
        root.optJSONArray("hifzPlans")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim().take(60)
                if (title.isBlank()) continue
                val rawJuz = if (o.isNull("targetJuz")) null else o.optInt("targetJuz", -1).takeIf { it in 1..30 }
                val rawSurah = if (o.isNull("targetSurah")) null else o.optInt("targetSurah", -1).takeIf { it in 1..114 }
                plans.add(
                    HifzPlanEntity(
                        title = title,
                        planType = o.optString("planType", "MEMORIZE_JUZ").trim().take(32).ifBlank { "MEMORIZE_JUZ" },
                        targetJuz = rawJuz,
                        targetSurah = rawSurah,
                        totalAyat = o.optInt("totalAyat", 1).coerceIn(1, 6236),
                        startEpochDay = o.optLong("startEpochDay", today).coerceAtLeast(0L),
                        targetDays = o.optInt("targetDays", 30).coerceIn(1, 3650)
                    )
                )
            }
        }

        val presets = mutableListOf<SalahPresetEntity>()
        root.optJSONArray("salahPresets")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").trim().take(60)
                val r1S = o.optInt("rakah1Surah", -1)
                val r1Start = o.optInt("rakah1StartAyah", -1)
                val r1End = o.optInt("rakah1EndAyah", -1)
                val r2S = o.optInt("rakah2Surah", -1)
                val r2Start = o.optInt("rakah2StartAyah", -1)
                val r2End = o.optInt("rakah2EndAyah", -1)
                if (title.isBlank() ||
                    r1S !in 1..114 || r1Start !in 1..286 || r1End !in r1Start..286 ||
                    r2S !in 1..114 || r2Start !in 1..286 || r2End !in r2Start..286
                ) continue
                presets.add(
                    SalahPresetEntity(
                        title = title,
                        rakah1Surah = r1S,
                        rakah1StartAyah = r1Start,
                        rakah1EndAyah = r1End,
                        rakah2Surah = r2S,
                        rakah2StartAyah = r2Start,
                        rakah2EndAyah = r2End,
                        createdAtMillis = o.optLong("createdAtMillis", now).coerceAtLeast(0L)
                    )
                )
            }
        }

        val noteEntries = mutableListOf<AyahNoteEntity>()
        root.optJSONArray("ayahNotes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val surah = o.optInt("surah", -1)
                val ayah = o.optInt("ayah", -1)
                val noteText = o.optString("noteText", "").trim().take(2000)
                if (surah !in 1..114 || ayah !in 1..286 || noteText.isBlank()) continue
                noteEntries.add(
                    AyahNoteEntity(
                        surah = surah,
                        ayah = ayah,
                        noteText = noteText,
                        tag = o.optString("tag", "MNEMONIC").trim().take(32).ifBlank { "MNEMONIC" },
                        updatedAtMillis = o.optLong("updatedAtMillis", now).coerceAtLeast(0L)
                    )
                )
            }
        }
        dao.importBackup(memEntries, sessions, heatEntries, plans, presets, noteEntries)
    }

    private fun parseStatus(raw: String?): MemorizationStatus =
        MemorizationStatus.entries.firstOrNull { it.name == raw } ?: MemorizationStatus.NOT_STARTED

    private fun groupContiguousReviewRanges(
        entities: List<AyahMemorizationEntity>
    ): List<ReviewQueueItem> {
        if (entities.isEmpty()) return emptyList()
        val sorted = entities.sortedWith(compareBy({ it.surah }, { it.ayah }))
        val result = mutableListOf<ReviewQueueItem>()

        var runSurah = sorted[0].surah
        var runStart = sorted[0].ayah
        var runEnd = sorted[0].ayah
        var runJuz = sorted[0].juz
        var accSum = sorted[0].lastAccuracy
        var accCount = 1
        var minDue = sorted[0].nextReviewEpochDay

        for (i in 1 until sorted.size) {
            val item = sorted[i]
            if (item.surah == runSurah && item.ayah == runEnd + 1 && (runEnd - runStart) < 14) {
                runEnd = item.ayah
                accSum += item.lastAccuracy
                accCount++
                minDue = minOf(minDue, item.nextReviewEpochDay)
            } else {
                result.add(
                    ReviewQueueItem(
                        surah = runSurah,
                        startAyah = runStart,
                        endAyah = runEnd,
                        juz = runJuz,
                        averageAccuracy = accSum / accCount,
                        dueSinceEpochDay = minDue
                    )
                )
                runSurah = item.surah
                runStart = item.ayah
                runEnd = item.ayah
                runJuz = item.juz
                accSum = item.lastAccuracy
                accCount = 1
                minDue = item.nextReviewEpochDay
            }
        }
        result.add(
            ReviewQueueItem(
                surah = runSurah,
                startAyah = runStart,
                endAyah = runEnd,
                juz = runJuz,
                averageAccuracy = accSum / accCount,
                dueSinceEpochDay = minDue
            )
        )
        return result.sortedBy { it.dueSinceEpochDay }
    }

    companion object {
        // Authentic Tanzil ayah counts per Juz (1..30) totaling 6,236
        val JUZ_AYAH_COUNTS = intArrayOf(
            148, 111, 126, 131, 124, 110, 149, 142, 159, 127,
            151, 170, 154, 227, 185, 269, 190, 202, 339, 171,
            178, 169, 357, 175, 246, 195, 399, 137, 431, 564
        )

        /**
         * Adaptive no-guilt daily quota calculation: distributes remaining ayat smoothly
         * across remaining days (always >= 1 day so missed days gently rebalance without guilt).
         */
        fun computeAdaptivePlanProgress(
            plan: HifzPlanEntity,
            completedAyat: Int,
            todayEpochDay: Long
        ): AdaptivePlanProgress {
            val safeCompleted = completedAyat.coerceIn(0, plan.totalAyat)
            val remaining = (plan.totalAyat - safeCompleted).coerceAtLeast(0)
            val elapsedDays = (todayEpochDay - plan.startEpochDay).coerceAtLeast(0L).toInt()
            val remainingDays = (plan.targetDays - elapsedDays).coerceAtLeast(1)
            val dailyQuota = if (remaining == 0) {
                0
            } else {
                ceil(remaining.toDouble() / remainingDays.toDouble()).toInt().coerceAtLeast(1)
            }
            val fraction = if (plan.totalAyat > 0) {
                safeCompleted.toFloat() / plan.totalAyat.toFloat()
            } else {
                0f
            }
            return AdaptivePlanProgress(
                plan = plan,
                completedAyat = safeCompleted,
                remainingAyat = remaining,
                remainingDays = remainingDays,
                todayQuotaAyat = dailyQuota,
                progressFraction = fraction
            )
        }
    }
}
