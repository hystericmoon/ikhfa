package com.example.memorization

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "ayah_memorization",
    primaryKeys = ["surah", "ayah"]
)
data class AyahMemorizationEntity(
    val surah: Int,
    val ayah: Int,
    val juz: Int,
    val status: String, // MemorizationStatus.name
    val lastAccuracy: Int = 0,
    val reviewCount: Int = 0,
    val intervalDays: Int = 0,
    val nextReviewEpochDay: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "recitation_sessions")
data class RecitationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surah: Int,
    val startAyah: Int,
    val endAyah: Int,
    val hideMode: String,
    val accuracyPercent: Int,
    val correctCount: Int,
    val skippedCount: Int,
    val wrongCount: Int,
    val hintsUsed: Int,
    val durationSeconds: Long,
    val completedAtMillis: Long,
    val epochDay: Long
)

/**
 * Word-level mistake, peek, and hesitation heatmap for Smart Fade and "Fix My Weak Spots" drills.
 */
@Entity(
    tableName = "word_heatmap",
    primaryKeys = ["surah", "ayah", "wordIndex"]
)
data class WordHeatmapEntity(
    val surah: Int,
    val ayah: Int,
    val wordIndex: Int,
    val displayWord: String,
    val wrongCount: Int = 0,
    val skipCount: Int = 0,
    val peekCount: Int = 0,
    val hesitationCount: Int = 0,
    val cleanStreak: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val frictionScore: Int
        get() = (wrongCount * 3) + (skipCount * 2) + (peekCount * 2) + hesitationCount - cleanStreak
}

/**
 * Adaptive Hifz / Khatam Pace Plan (no-guilt daily quota recalculation).
 */
@Entity(tableName = "hifz_plans")
data class HifzPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val planType: String, // "MEMORIZE_JUZ", "MEMORIZE_SURAH", "REVIEW_ALL"
    val targetJuz: Int? = null,
    val targetSurah: Int? = null,
    val totalAyat: Int,
    val startEpochDay: Long,
    val targetDays: Int
)

/**
 * Prayer (Salah) rehearsal preset storing a pair of Rak'ah passages.
 */
@Entity(tableName = "salah_presets")
data class SalahPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val rakah1Surah: Int,
    val rakah1StartAyah: Int,
    val rakah1EndAyah: Int,
    val rakah2Surah: Int,
    val rakah2StartAyah: Int,
    val rakah2EndAyah: Int,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Personal Hifz mnemonic or Tadabbur reflection note pinned to a specific ayah.
 */
@Entity(
    tableName = "ayah_notes",
    primaryKeys = ["surah", "ayah"]
)
data class AyahNoteEntity(
    val surah: Int,
    val ayah: Int,
    val noteText: String,
    val tag: String = "MNEMONIC", // "MNEMONIC" or "TADABBUR"
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface MemorizationDao {
    @Query("SELECT * FROM ayah_memorization ORDER BY surah ASC, ayah ASC")
    fun observeAllMemorization(): Flow<List<AyahMemorizationEntity>>

    @Query("SELECT * FROM ayah_memorization ORDER BY surah ASC, ayah ASC")
    suspend fun getAllMemorizationOnce(): List<AyahMemorizationEntity>

    @Query("SELECT * FROM ayah_memorization WHERE surah = :surah ORDER BY ayah ASC")
    fun observeSurahMemorization(surah: Int): Flow<List<AyahMemorizationEntity>>

    @Query("SELECT * FROM ayah_memorization WHERE surah = :surah AND ayah BETWEEN :startAyah AND :endAyah")
    suspend fun getRangeMemorization(surah: Int, startAyah: Int, endAyah: Int): List<AyahMemorizationEntity>

    @Query(
        "SELECT * FROM ayah_memorization " +
            "WHERE status != 'NOT_STARTED' AND nextReviewEpochDay <= :todayEpochDay " +
            "ORDER BY nextReviewEpochDay ASC, surah ASC, ayah ASC"
    )
    fun observeDueReviews(todayEpochDay: Long): Flow<List<AyahMemorizationEntity>>

    @Query(
        "SELECT COUNT(*) FROM ayah_memorization " +
            "WHERE status != 'NOT_STARTED' AND nextReviewEpochDay <= :todayEpochDay"
    )
    suspend fun countDueReviewsOnce(todayEpochDay: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<AyahMemorizationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AyahMemorizationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: RecitationSessionEntity): Long

    @Query("SELECT * FROM recitation_sessions ORDER BY completedAtMillis DESC LIMIT 30")
    fun observeRecentSessions(): Flow<List<RecitationSessionEntity>>

    @Query("SELECT * FROM recitation_sessions ORDER BY completedAtMillis DESC")
    fun observeAllSessions(): Flow<List<RecitationSessionEntity>>

    @Query("SELECT * FROM recitation_sessions ORDER BY completedAtMillis DESC")
    suspend fun getAllSessionsOnce(): List<RecitationSessionEntity>

    @Query("SELECT DISTINCT epochDay FROM recitation_sessions")
    fun observeActiveSessionDays(): Flow<List<Long>>

    @Query("SELECT DISTINCT epochDay FROM recitation_sessions")
    suspend fun getActiveSessionDaysOnce(): List<Long>

    // Word Heatmap
    @Query("SELECT * FROM word_heatmap ORDER BY (wrongCount * 3 + skipCount * 2 + peekCount * 2 + hesitationCount - cleanStreak) DESC")
    fun observeAllWordHeatmaps(): Flow<List<WordHeatmapEntity>>

    @Query("SELECT * FROM word_heatmap")
    suspend fun getAllWordHeatmapsOnce(): List<WordHeatmapEntity>

    @Query("SELECT * FROM word_heatmap WHERE surah = :surah AND ayah BETWEEN :startAyah AND :endAyah")
    suspend fun getWordHeatmapsInRange(surah: Int, startAyah: Int, endAyah: Int): List<WordHeatmapEntity>

    @Query("SELECT * FROM word_heatmap WHERE surah = :surah")
    fun observeWordHeatmapsForSurah(surah: Int): Flow<List<WordHeatmapEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWordHeatmaps(entries: List<WordHeatmapEntity>)

    // Hifz / Khatam Pace Plans
    @Query("SELECT * FROM hifz_plans ORDER BY id DESC")
    fun observeHifzPlans(): Flow<List<HifzPlanEntity>>

    @Query("SELECT * FROM hifz_plans ORDER BY id DESC")
    suspend fun getAllHifzPlansOnce(): List<HifzPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHifzPlan(plan: HifzPlanEntity): Long

    @Query("DELETE FROM hifz_plans WHERE id = :planId")
    suspend fun deleteHifzPlan(planId: Long)

    // Salah Rehearsal Presets
    @Query("SELECT * FROM salah_presets ORDER BY createdAtMillis DESC")
    fun observeSalahPresets(): Flow<List<SalahPresetEntity>>

    @Query("SELECT * FROM salah_presets ORDER BY createdAtMillis DESC")
    suspend fun getAllSalahPresetsOnce(): List<SalahPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalahPreset(preset: SalahPresetEntity): Long

    @Query("DELETE FROM salah_presets WHERE id = :presetId")
    suspend fun deleteSalahPreset(presetId: Long)

    // Personal Ayah Mnemonic & Tadabbur Notes
    @Query("SELECT * FROM ayah_notes ORDER BY updatedAtMillis DESC")
    fun observeAllNotes(): Flow<List<AyahNoteEntity>>

    @Query("SELECT * FROM ayah_notes WHERE surah = :surah ORDER BY ayah ASC")
    fun observeNotesForSurah(surah: Int): Flow<List<AyahNoteEntity>>

    @Query("SELECT * FROM ayah_notes ORDER BY updatedAtMillis DESC")
    suspend fun getAllNotesOnce(): List<AyahNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: AyahNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<AyahNoteEntity>)

    @Query("DELETE FROM ayah_notes WHERE surah = :surah AND ayah = :ayah")
    suspend fun deleteNote(surah: Int, ayah: Int)

    @Transaction
    suspend fun writeSession(
        session: RecitationSessionEntity,
        memorization: List<AyahMemorizationEntity>,
        heatmaps: List<WordHeatmapEntity>
    ) {
        insertSession(session)
        if (memorization.isNotEmpty()) upsertAll(memorization)
        if (heatmaps.isNotEmpty()) upsertWordHeatmaps(heatmaps)
    }

    /** All-or-nothing restore; sessions, plans and presets already present are not inserted again. */
    @Transaction
    suspend fun importBackup(
        memorization: List<AyahMemorizationEntity>,
        sessions: List<RecitationSessionEntity>,
        heatmaps: List<WordHeatmapEntity>,
        plans: List<HifzPlanEntity>,
        presets: List<SalahPresetEntity>,
        notes: List<AyahNoteEntity>
    ): BackupImportResult {
        val newSessions = newByKey(getAllSessionsOnce(), sessions) {
            listOf(it.surah, it.startAyah, it.endAyah, it.completedAtMillis)
        }
        val newPlans = newByKey(getAllHifzPlansOnce(), plans) { it.copy(id = 0) }
        val newPresets = newByKey(getAllSalahPresetsOnce(), presets) { it.copy(id = 0) }

        if (memorization.isNotEmpty()) upsertAll(memorization)
        newSessions.forEach { insertSession(it) }
        if (heatmaps.isNotEmpty()) upsertWordHeatmaps(heatmaps)
        newPlans.forEach { insertHifzPlan(it) }
        newPresets.forEach { insertSalahPreset(it) }
        if (notes.isNotEmpty()) upsertNotes(notes)

        return BackupImportResult(
            memorizationCount = memorization.size,
            sessionCount = newSessions.size,
            heatmapCount = heatmaps.size,
            planCount = newPlans.size,
            presetCount = newPresets.size
        )
    }
}

@Database(
    entities = [
        AyahMemorizationEntity::class,
        RecitationSessionEntity::class,
        WordHeatmapEntity::class,
        HifzPlanEntity::class,
        SalahPresetEntity::class,
        AyahNoteEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MemorizationDatabase : RoomDatabase() {
    abstract fun memorizationDao(): MemorizationDao

    companion object {
        @Volatile
        private var instance: MemorizationDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS word_heatmap (
                        surah INTEGER NOT NULL,
                        ayah INTEGER NOT NULL,
                        wordIndex INTEGER NOT NULL,
                        displayWord TEXT NOT NULL,
                        wrongCount INTEGER NOT NULL,
                        skipCount INTEGER NOT NULL,
                        peekCount INTEGER NOT NULL,
                        hesitationCount INTEGER NOT NULL,
                        cleanStreak INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(surah, ayah, wordIndex)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS hifz_plans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        planType TEXT NOT NULL,
                        targetJuz INTEGER,
                        targetSurah INTEGER,
                        totalAyat INTEGER NOT NULL,
                        startEpochDay INTEGER NOT NULL,
                        targetDays INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS salah_presets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        rakah1Surah INTEGER NOT NULL,
                        rakah1StartAyah INTEGER NOT NULL,
                        rakah1EndAyah INTEGER NOT NULL,
                        rakah2Surah INTEGER NOT NULL,
                        rakah2StartAyah INTEGER NOT NULL,
                        rakah2EndAyah INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ayah_notes (
                        surah INTEGER NOT NULL,
                        ayah INTEGER NOT NULL,
                        noteText TEXT NOT NULL,
                        tag TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(surah, ayah)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): MemorizationDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MemorizationDatabase::class.java,
                    "ikhfa_memorization.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
