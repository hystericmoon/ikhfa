package com.example.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.align.ArabicNormalizer
import com.example.data.AppLanguage
import com.example.data.Ayah
import com.example.data.AyahTranslation
import com.example.data.HadithDetail
import com.example.data.HadithRepository
import com.example.data.QuranRepository
import com.example.data.SurahInfo
import com.example.data.TranslationRepository
import com.example.memorization.AyahNoteEntity
import com.example.memorization.MemorizationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SearchScope {
    ALL,
    QURAN,
    HADITH,
    NOTES
}

data class QuranSearchHit(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val arabicText: String,
    val translationText: String?
)

data class HadithSearchHit(
    val id: String,
    val title: String,
    val arabicSnippet: String,
    val translationSnippet: String,
    val grade: String
)

data class NoteSearchHit(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val tag: String,
    val noteText: String
)

data class TopicVerseRef(
    val surah: Int,
    val ayah: Int
)

data class CuratedTopicCollection(
    val id: String,
    val titleEn: String,
    val titleId: String,
    val subtitleEn: String,
    val subtitleId: String,
    val verses: List<TopicVerseRef>
) {
    fun localizedTitle(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) titleId else titleEn

    fun localizedSubtitle(language: AppLanguage): String =
        if (language == AppLanguage.INDONESIAN) subtitleId else subtitleEn
}

data class UnifiedSearchUiState(
    val query: String = "",
    val scope: SearchScope = SearchScope.ALL,
    val isIndexing: Boolean = true,
    val isSearching: Boolean = false,
    val quranHits: List<QuranSearchHit> = emptyList(),
    val hadithHits: List<HadithSearchHit> = emptyList(),
    val noteHits: List<NoteSearchHit> = emptyList(),
    val selectedTopicId: String? = null,
    val topicPreviewHits: List<QuranSearchHit> = emptyList(),
    val topics: List<CuratedTopicCollection> = CURATED_TOPICS
)

val CURATED_TOPICS = listOf(
    CuratedTopicCollection(
        id = "protection",
        titleEn = "Protection & Tranquility",
        titleId = "Perlindungan & Ketenangan",
        subtitleEn = "Ayat al-Kursi, Al-Baqarah closing, and Al-Mu'awwidhat",
        subtitleId = "Ayat Kursi, penutup Al-Baqarah, dan Al-Mu'awwidzat",
        verses = listOf(
            TopicVerseRef(2, 255),
            TopicVerseRef(2, 285),
            TopicVerseRef(2, 286),
            TopicVerseRef(112, 1),
            TopicVerseRef(113, 1),
            TopicVerseRef(114, 1)
        )
    ),
    CuratedTopicCollection(
        id = "patience",
        titleEn = "Patience (Sabr) & Ease",
        titleId = "Kesabaran (Sabr) & Kemudahan",
        subtitleEn = "Verses of steadfastness and relief after hardship",
        subtitleId = "Ayat keteguhan hati dan kemudahan setelah kesulitan",
        verses = listOf(
            TopicVerseRef(2, 153),
            TopicVerseRef(2, 155),
            TopicVerseRef(3, 200),
            TopicVerseRef(39, 10),
            TopicVerseRef(94, 5),
            TopicVerseRef(94, 6)
        )
    ),
    CuratedTopicCollection(
        id = "gratitude",
        titleEn = "Gratitude (Shukr)",
        titleId = "Syukur & Nikmat",
        subtitleEn = "Remembering Allah's blessings and increase through thanks",
        subtitleId = "Mengingat nikmat Allah dan tambahan bagi yang bersyukur",
        verses = listOf(
            TopicVerseRef(14, 7),
            TopicVerseRef(2, 152),
            TopicVerseRef(16, 18),
            TopicVerseRef(31, 12),
            TopicVerseRef(27, 40)
        )
    ),
    CuratedTopicCollection(
        id = "prayer",
        titleEn = "Prayer (Salah) & Khushu'",
        titleId = "Shalat & Kekhusyukan",
        subtitleEn = "Establishing prayer with presence of heart",
        subtitleId = "Mendirikan shalat dengan hati yang khusyuk",
        verses = listOf(
            TopicVerseRef(23, 1),
            TopicVerseRef(23, 2),
            TopicVerseRef(29, 45),
            TopicVerseRef(20, 14),
            TopicVerseRef(2, 45)
        )
    ),
    CuratedTopicCollection(
        id = "mercy",
        titleEn = "Mercy & Forgiveness",
        titleId = "Rahmat & Ampunan",
        subtitleEn = "Never despairing of the vast mercy of Allah",
        subtitleId = "Jangan berputus asa dari luasnya rahmat Allah",
        verses = listOf(
            TopicVerseRef(39, 53),
            TopicVerseRef(7, 156),
            TopicVerseRef(4, 110),
            TopicVerseRef(3, 135),
            TopicVerseRef(25, 70)
        )
    ),
    CuratedTopicCollection(
        id = "prophets",
        titleEn = "Supplications of the Prophets",
        titleId = "Doa Para Nabi",
        subtitleEn = "Quranic prayers of Ibrahim, Musa, Ayyub, Yunus & Ya'qub",
        subtitleId = "Doa Nabi Ibrahim, Musa, Ayyub, Yunus & Ya'qub dalam Al-Qur'an",
        verses = listOf(
            TopicVerseRef(21, 87),
            TopicVerseRef(21, 83),
            TopicVerseRef(20, 25),
            TopicVerseRef(12, 86),
            TopicVerseRef(2, 127)
        )
    )
)

class UnifiedSearchViewModel(
    private val quranRepository: QuranRepository,
    private val translationRepository: TranslationRepository,
    private val hadithRepository: HadithRepository,
    private val memorizationRepository: MemorizationRepository,
    private val activeTranslationKey: String,
    private val language: AppLanguage
) : ViewModel() {

    private val _uiState = MutableStateFlow(UnifiedSearchUiState())
    val uiState: StateFlow<UnifiedSearchUiState> = _uiState.asStateFlow()

    private var surahMap: Map<Int, SurahInfo> = emptyMap()
    private var allAyat: List<Ayah> = emptyList()
    private var ayatByKey: Map<Pair<Int, Int>, Ayah> = emptyMap()
    private var normalizedArabicByKey: Map<Pair<Int, Int>, String> = emptyMap()
    private var translationsByKey: Map<Pair<Int, Int>, AyahTranslation> = emptyMap()
    private var localHadiths: List<HadithDetail> = emptyList()
    private var allNotes: List<AyahNoteEntity> = emptyList()

    private var searchJob: Job? = null

    init {
        loadSearchCorpus()
    }

    private fun loadSearchCorpus() {
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                surahMap = quranRepository.getSurahs().associateBy { it.number }
                allAyat = quranRepository.getAllAyat()
                ayatByKey = allAyat.associateBy { it.surah to it.ayah }
                normalizedArabicByKey = allAyat.associate { a ->
                    (a.surah to a.ayah) to ArabicNormalizer.normalize(a.matchWords.joinToString(" "))
                }
                val effKey = activeTranslationKey.ifBlank {
                    if (language == AppLanguage.INDONESIAN) "indonesian_complex" else "english_rwwad"
                }
                translationsByKey = translationRepository.getAllTranslationsFlat(effKey)
                    .associateBy { it.surah to it.ayah }
                localHadiths = hadithRepository.getAllLocalHadiths(language)
                allNotes = memorizationRepository.allNotes.first()
            }
            _uiState.update { it.copy(isIndexing = false) }
            if (_uiState.value.query.isNotBlank()) {
                runSearch(_uiState.value.query, _uiState.value.scope)
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.update {
                it.copy(
                    isSearching = false,
                    quranHits = emptyList(),
                    hadithHits = emptyList(),
                    noteHits = emptyList()
                )
            }
            return
        }
        searchJob = viewModelScope.launch {
            delay(150L)
            runSearch(newQuery, _uiState.value.scope)
        }
    }

    fun onScopeSelected(scope: SearchScope) {
        _uiState.update { it.copy(scope = scope) }
        val q = _uiState.value.query
        if (q.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                runSearch(q, scope)
            }
        }
    }

    fun selectTopic(topicId: String?) {
        if (topicId == null || _uiState.value.selectedTopicId == topicId) {
            _uiState.update { it.copy(selectedTopicId = null, topicPreviewHits = emptyList()) }
            return
        }
        val topic = CURATED_TOPICS.firstOrNull { it.id == topicId } ?: return
        val hits = topic.verses.mapNotNull { ref ->
            val ayah = ayatByKey[ref.surah to ref.ayah] ?: return@mapNotNull null
            QuranSearchHit(
                surah = ayah.surah,
                ayah = ayah.ayah,
                surahName = surahMap[ayah.surah]?.transliteration ?: "Surah ${ayah.surah}",
                arabicText = ayah.displayText,
                translationText = translationsByKey[ayah.surah to ayah.ayah]?.text
            )
        }
        _uiState.update { it.copy(selectedTopicId = topicId, topicPreviewHits = hits) }
    }

    private suspend fun runSearch(rawQuery: String, scope: SearchScope) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(isSearching = true) }

        val (qHits, hHits, nHits) = withContext(Dispatchers.Default) {
            val lower = trimmed.lowercase()
            val normalizedArabicQuery = ArabicNormalizer.normalize(trimmed)
            val isArabicQuery = normalizedArabicQuery.isNotEmpty()

            // Refresh latest notes snapshot
            val notesSnapshot = runCatching { memorizationRepository.allNotes.first() }.getOrDefault(allNotes)
            allNotes = notesSnapshot

            // 1. Quran search (coordinate surah:ayah, Arabic normalized, or EN/ID translation)
            val quranResults = mutableListOf<QuranSearchHit>()
            if (scope == SearchScope.ALL || scope == SearchScope.QURAN) {
                val coordMatch = Regex("^(\\d{1,3})[:\\s](\\d{1,3})$").matchEntire(trimmed)
                if (coordMatch != null) {
                    val s = coordMatch.groupValues[1].toIntOrNull()
                    val a = coordMatch.groupValues[2].toIntOrNull()
                    if (s != null && a != null) {
                        ayatByKey[s to a]?.let { ayah ->
                            quranResults.add(
                                QuranSearchHit(
                                    surah = ayah.surah,
                                    ayah = ayah.ayah,
                                    surahName = surahMap[ayah.surah]?.transliteration ?: "Surah ${ayah.surah}",
                                    arabicText = ayah.displayText,
                                    translationText = translationsByKey[ayah.surah to ayah.ayah]?.text
                                )
                            )
                        }
                    }
                }

                if (quranResults.size < 40) {
                    for (ayah in allAyat) {
                        if (quranResults.size >= 40) break
                        val key = ayah.surah to ayah.ayah
                        val arabicMatch = isArabicQuery &&
                            normalizedArabicByKey[key]?.contains(normalizedArabicQuery) == true
                        val trans = translationsByKey[key]
                        val transMatch = !isArabicQuery && trans?.text?.lowercase()?.contains(lower) == true
                        val surahNameMatch = !isArabicQuery && trimmed.length >= 3 &&
                            surahMap[ayah.surah]?.transliteration?.lowercase()?.contains(lower) == true &&
                            ayah.ayah == 1

                        if (arabicMatch || transMatch || surahNameMatch) {
                            if (quranResults.none { it.surah == ayah.surah && it.ayah == ayah.ayah }) {
                                quranResults.add(
                                    QuranSearchHit(
                                        surah = ayah.surah,
                                        ayah = ayah.ayah,
                                        surahName = surahMap[ayah.surah]?.transliteration ?: "Surah ${ayah.surah}",
                                        arabicText = ayah.displayText,
                                        translationText = trans?.text
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. Hadith search (local starter + cached HadeethEnc details)
            val hadithResults = mutableListOf<HadithSearchHit>()
            if (scope == SearchScope.ALL || scope == SearchScope.HADITH) {
                for (h in localHadiths) {
                    if (hadithResults.size >= 20) break
                    val matchAr = isArabicQuery &&
                        ArabicNormalizer.normalize(h.arabicText).contains(normalizedArabicQuery)
                    val matchText = !isArabicQuery && (
                        h.title.lowercase().contains(lower) ||
                            h.translationText.lowercase().contains(lower) ||
                            h.explanation.lowercase().contains(lower)
                        )
                    if (matchAr || matchText) {
                        hadithResults.add(
                            HadithSearchHit(
                                id = h.id,
                                title = h.title,
                                arabicSnippet = h.arabicText.take(140),
                                translationSnippet = h.translationText.take(180),
                                grade = h.grade
                            )
                        )
                    }
                }
            }

            // 3. Personal Mnemonic & Tadabbur Notes search
            val noteResults = mutableListOf<NoteSearchHit>()
            if (scope == SearchScope.ALL || scope == SearchScope.NOTES) {
                for (n in notesSnapshot) {
                    if (noteResults.size >= 20) break
                    if (n.noteText.lowercase().contains(lower) || n.tag.lowercase().contains(lower)) {
                        noteResults.add(
                            NoteSearchHit(
                                surah = n.surah,
                                ayah = n.ayah,
                                surahName = surahMap[n.surah]?.transliteration ?: "Surah ${n.surah}",
                                tag = n.tag,
                                noteText = n.noteText
                            )
                        )
                    }
                }
            }

            Triple(quranResults, hadithResults, noteResults)
        }

        _uiState.update {
            it.copy(
                isSearching = false,
                quranHits = qHits,
                hadithHits = hHits,
                noteHits = nHits
            )
        }
    }

    class Factory(
        private val quranRepository: QuranRepository,
        private val translationRepository: TranslationRepository,
        private val hadithRepository: HadithRepository,
        private val memorizationRepository: MemorizationRepository,
        private val activeTranslationKey: String,
        private val language: AppLanguage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return UnifiedSearchViewModel(
                quranRepository = quranRepository,
                translationRepository = translationRepository,
                hadithRepository = hadithRepository,
                memorizationRepository = memorizationRepository,
                activeTranslationKey = activeTranslationKey,
                language = language
            ) as T
        }
    }
}
