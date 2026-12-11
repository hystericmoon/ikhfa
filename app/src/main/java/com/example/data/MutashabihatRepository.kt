package com.example.data

import com.example.align.AyahTextEntry
import com.example.align.MutashabihMatch
import com.example.align.MutashabihatIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lazily builds and caches the whole-Quran [MutashabihatIndex] on a background thread
 * so Reader & Word Inspector can surface similar verses instantaneously offline.
 */
class MutashabihatRepository(
    private val quranRepository: QuranRepository
) {
    private val mutex = Mutex()

    @Volatile
    private var cachedIndex: MutashabihatIndex? = null

    private suspend fun ensureIndex(): MutashabihatIndex {
        cachedIndex?.let { return it }
        return mutex.withLock {
            cachedIndex?.let { return@withLock it }
            val allAyat = quranRepository.getAllAyat()
            val built = withContext(Dispatchers.Default) {
                val entries = allAyat.map { ayah ->
                    AyahTextEntry(
                        surah = ayah.surah,
                        ayah = ayah.ayah,
                        displayWords = ayah.displayWords,
                        matchWords = ayah.matchWords
                    )
                }
                MutashabihatIndex(entries)
            }
            cachedIndex = built
            built
        }
    }

    suspend fun findSimilarForAyah(surah: Int, ayah: Int): List<MutashabihMatch> {
        return withContext(Dispatchers.Default) {
            ensureIndex().findSimilarAyat(surah, ayah)
        }
    }

    suspend fun findSimilarCountsForSurah(surah: Int, ayahNumbers: List<Int>): Map<Int, Int> {
        return withContext(Dispatchers.Default) {
            val idx = ensureIndex()
            val result = HashMap<Int, Int>()
            for (ayahNum in ayahNumbers) {
                val count = idx.findSimilarAyat(surah, ayahNum).size
                if (count > 0) {
                    result[ayahNum] = count
                }
            }
            result
        }
    }
}
