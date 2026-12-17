package com.example.puzzle

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ikhfaPuzzleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ikhfa_surah_puzzle_progress"
)

/**
 * Local snapshot of earned Juz 30 Surah Puzzle stars keyed by "${surahNumber}_${stageIndex}".
 */
data class PuzzleProgressSnapshot(
    val stageStars: Map<String, Int> = emptyMap()
) {
    fun starsForStage(surahNumber: Int, stageIndex: Int): Int =
        (stageStars["${surahNumber}_$stageIndex"] ?: 0).coerceIn(0, 3)

    fun starsForSurah(surahNumber: Int, stageCount: Int): Int =
        SurahPuzzleEngine.computeSurahStars(surahNumber, stageCount, stageStars)

    fun completedStagesForSurah(surahNumber: Int, stageCount: Int): Int =
        SurahPuzzleEngine.countCompletedStages(surahNumber, stageCount, stageStars)
}

interface PuzzleProgressRepository {
    val progress: Flow<PuzzleProgressSnapshot>
    suspend fun recordStageStars(surahNumber: Int, stageIndex: Int, stars: Int)
}

class DataStorePuzzleProgressRepository(
    private val context: Context
) : PuzzleProgressRepository {

    override val progress: Flow<PuzzleProgressSnapshot> =
        context.ikhfaPuzzleDataStore.data.map { prefs ->
            val result = LinkedHashMap<String, Int>()
            prefs.asMap().forEach { (key, value) ->
                val name = key.name
                if (name.startsWith(PREFIX_STAGE_STARS) && value is Int) {
                    val stageKey = name.removePrefix(PREFIX_STAGE_STARS)
                    result[stageKey] = value.coerceIn(0, 3)
                }
            }
            PuzzleProgressSnapshot(stageStars = result)
        }

    override suspend fun recordStageStars(surahNumber: Int, stageIndex: Int, stars: Int) {
        val clamped = stars.coerceIn(1, 3)
        val prefKey = intPreferencesKey("${PREFIX_STAGE_STARS}${surahNumber}_$stageIndex")
        context.ikhfaPuzzleDataStore.edit { prefs ->
            val existing = prefs[prefKey] ?: 0
            if (clamped > existing) {
                prefs[prefKey] = clamped
            }
        }
    }

    private companion object {
        const val PREFIX_STAGE_STARS = "stage_stars_"
    }
}
