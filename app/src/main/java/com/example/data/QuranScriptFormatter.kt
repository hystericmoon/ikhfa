package com.example.data

import kotlin.math.ceil

/**
 * Pure-Kotlin script display adapter, Sajdah index, Study Profile resolver,
 * and 15-line Madinah Mushaf page line partitioner.
 *
 * IMPORTANT: Only display words are adapted for [ScriptStyle]. Underlying [Ayah.matchWords]
 * and [com.example.align.RecitationAligner] remain 100% untouched and unified across all scripts.
 */
object QuranScriptFormatter {

    /**
     * All 15 authentic Quranic Sajdah (prostration) verses (surah to ayah).
     */
    val SAJDAH_AYAHS: Set<Pair<Int, Int>> = setOf(
        7 to 206,
        13 to 15,
        16 to 50,
        17 to 109,
        19 to 58,
        22 to 18,
        22 to 77,
        25 to 60,
        27 to 26,
        32 to 15,
        38 to 24,
        41 to 38,
        53 to 62,
        84 to 21,
        96 to 19
    )

    fun isSajdahAyah(surah: Int, ayah: Int): Boolean = (surah to ayah) in SAJDAH_AYAHS

    fun pageHasSajdah(page: MushafPageContent): Boolean =
        page.ayat.any { isSajdahAyah(it.surah, it.ayah) }

    /**
     * Formats a single Quran display word according to [style] while strictly guaranteeing
     * a non-empty 1:1 token mapping with the original Uthmani word list.
     */
    fun formatWord(uthmaniWord: String, style: ScriptStyle): String {
        if (uthmaniWord.isEmpty() || style == ScriptStyle.UTHMANI || style == ScriptStyle.TAJWEED) {
            return uthmaniWord
        }
        return when (style) {
            ScriptStyle.UTHMANI, ScriptStyle.TAJWEED -> uthmaniWord
            ScriptStyle.UTHMANI_REGULAR -> toUthmaniRegularDisplay(uthmaniWord)
            ScriptStyle.INDO_PAK -> toIndoPakDisplay(uthmaniWord)
            ScriptStyle.LPMQ -> toLpmqDisplay(uthmaniWord)
        }.ifBlank { uthmaniWord }
    }

    /**
     * Formats an Arabic phrase or single word according to [style] cleanly.
     */
    fun format(text: String, style: ScriptStyle): String {
        if (text.isBlank() || style == ScriptStyle.UTHMANI || style == ScriptStyle.TAJWEED) return text
        return text.split(" ").joinToString(" ") { token ->
            if (token.isBlank()) token else formatWord(token, style)
        }
    }

    /**
     * Formats all display words of an [Ayah] while preserving exact 1:1 indices
     * with [Ayah.displayWords] and [Ayah.matchWords].
     */
    fun formatDisplayWords(ayah: Ayah, style: ScriptStyle): List<String> {
        if (style == ScriptStyle.UTHMANI || style == ScriptStyle.TAJWEED) return ayah.displayWords
        return ayah.displayWords.map { formatWord(it, style) }
    }

    /**
     * Adapts Tanzil Uthmani display text into Usmani Regular:
     * preserves classic Uthmani word spelling & dagger alif while converting
     * Madinah-specific small high sukun/wasla marks to standard regular Arabic diacritics
     * and trimming marginal pause dots for clean, uncluttered reading.
     */
    private fun toUthmaniRegularDisplay(word: String): String {
        val sb = StringBuilder(word.length)
        for (ch in word) {
            when (ch) {
                '\u0671' -> sb.append('\u0627') // Alif Wasla -> standard Alif
                '\u06E1', '\u06DF' -> sb.append('\u0652') // Uthmani sukun/zero -> standard sukun
                in '\u06D6'..'\u06ED' -> Unit // Omit small-high Uthmani marginalia annotations
                '\u0640' -> Unit // Omit tatweel elongation
                else -> sb.append(ch)
            }
        }
        val cleaned = sb.toString().trim()
        return cleaned.ifEmpty { word }
    }

    /**
     * Adapts Tanzil Uthmani orthographic marks to Indo-Pak (Subcontinent / Naskh-Nastaliq)
     * conventions: standard jazm sukun (U+0652), inverted damma / khada zabar preservation,
     * traditional waqf stop marks (ط ج م قلى صلى لا), and standard Alif Wasla rendering.
     */
    private fun toIndoPakDisplay(word: String): String {
        val sb = StringBuilder(word.length + 4)
        for (ch in word) {
            when (ch) {
                '\u06E1' -> sb.append('\u0652') // Small high dotless head of khah -> standard Jazm sukun
                '\u06DF' -> sb.append('\u0652') // Small high rounded zero -> standard Jazm sukun
                '\u0671' -> sb.append('\u0627') // Alif Wasla -> standard Alif for Indo-Pak legibility
                '\u06E5' -> sb.append('\u0657') // Small Waw -> inverted damma (ulta pesh)
                '\u06E6' -> sb.append('\u0656') // Small Yeh -> subscript alef (khadi zer)
                '\u06D6' -> sb.append(" \u06D6") // Waqf Sila (صلى) with clean spacing
                '\u06D7' -> sb.append(" \u06D7") // Waqf Qila (قلى)
                '\u06D8' -> sb.append(" \u06D8") // Waqf Lazim (م)
                '\u06D9' -> sb.append(" \u06D9") // Waqf La (لا)
                '\u06DA' -> sb.append(" \u06DA") // Waqf Jaiz (ج)
                '\u06DB' -> sb.append(" \u06DB") // Mu'anaqah (ۛ)
                '\u06E9' -> sb.append(" \u06E9") // Sajdah mark (۩)
                '\u06E0', '\u06EC', '\u06ED', '\u06EA', '\u06EB' -> Unit // Strip Madinah-specific small dots
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    /**
     * Adapts Tanzil Uthmani display text to Indonesian Standard Mushaf (Kemenag LPMQ) conventions:
     * standard round sukun (U+0652), clear Alif, fathah berdiri (dagger alif U+0670),
     * kasrah berdiri (U+0656), dammah terbalik (U+0657), and Indonesian waqf markers
     * while removing Madinah-specific small high circle/dot annotations.
     */
    private fun toLpmqDisplay(word: String): String {
        val sb = StringBuilder(word.length + 2)
        for (ch in word) {
            when (ch) {
                '\u0671' -> sb.append('\u0627') // Alif Wasla -> clear Alif
                '\u06E1', '\u06DF' -> sb.append('\u0652') // Standard round sukun (tanda sukun LPMQ)
                '\u06E5' -> sb.append('\u0657') // Small Waw -> dammah terbalik
                '\u06E6' -> sb.append('\u0656') // Small Yeh -> kasrah berdiri
                '\u06E0', '\u06EA', '\u06EB', '\u06EC', '\u06ED' -> Unit // Strip Madinah-only dots
                '\u0640' -> Unit // Clean join without forced tatweel
                else -> sb.append(ch)
            }
        }
        val cleaned = sb.toString().trim()
        return cleaned.ifEmpty { word }
    }

    /**
     * Represents a single visual row in a true 15-line Madinah Mushaf page.
     */
    sealed interface MushafLineItem {
        data class SurahBanner(val surahNumber: Int, val surahInfo: SurahInfo?) : MushafLineItem
        data class BismillahLine(val surahNumber: Int, val text: String) : MushafLineItem
        data class TextLine(val lineNumber: Int, val tokens: List<MushafLineToken>) : MushafLineItem
    }

    sealed interface MushafLineToken {
        data class Word(
            val ayah: Ayah,
            val wordIndex: Int,
            val displayText: String
        ) : MushafLineToken

        data class AyahMarker(
            val ayah: Ayah,
            val isSajdah: Boolean
        ) : MushafLineToken
    }

    /**
     * Partitions a [MushafPageContent] into authentic Madinah Mushaf lines:
     * - Pages 1 & 2 (Al-Fatihah & opening of Al-Baqarah) use the classic 8-line framed layout.
     * - Pages 3..604 target 15 balanced visual lines, with Surah banners and Bismillah rows
     *   reserving lines just like the King Fahd Madinah Mushaf.
     */
    fun partitionIntoMadinahLines(
        page: MushafPageContent,
        surahMap: Map<Int, SurahInfo>,
        scriptStyle: ScriptStyle
    ): List<MushafLineItem> {
        if (page.ayat.isEmpty()) return emptyList()
        val targetTotalLines = if (page.pageNumber <= 2) 8 else 15

        // Group contiguous ayat by surah while preserving order on the page
        val blocks = mutableListOf<Pair<Int, MutableList<Ayah>>>()
        for (ayah in page.ayat) {
            if (blocks.isEmpty() || blocks.last().first != ayah.surah) {
                blocks.add(ayah.surah to mutableListOf(ayah))
            } else {
                blocks.last().second.add(ayah)
            }
        }

        // Count lines consumed by headers & bismillah lines
        var headerLines = 0
        val blockHasHeader = blocks.map { (surahNum, ayat) ->
            val startsHere = ayat.firstOrNull()?.ayah == 1
            val hasBismillah = startsHere && !surahMap[surahNum]?.bismillah.isNullOrBlank()
            if (startsHere) headerLines += 1
            if (hasBismillah) headerLines += 1
            startsHere to hasBismillah
        }

        val availableTextLines = (targetTotalLines - headerLines).coerceAtLeast(blocks.size)

        // Precompute token list and character weight per block
        val blockTokens = blocks.map { (_, ayat) ->
            buildList {
                for (ayah in ayat) {
                    val formatted = formatDisplayWords(ayah, scriptStyle)
                    formatted.forEachIndexed { idx, w ->
                        add(MushafLineToken.Word(ayah = ayah, wordIndex = idx, displayText = w))
                    }
                    add(MushafLineToken.AyahMarker(ayah = ayah, isSajdah = isSajdahAyah(ayah.surah, ayah.ayah)))
                }
            }
        }
        val blockWeights = blockTokens.map { tokens ->
            tokens.sumOf { tokenWeight(it) }.coerceAtLeast(1)
        }
        val totalWeight = blockWeights.sum().coerceAtLeast(1)

        // Distribute available text lines proportionally across surah blocks on the page
        val allocatedLines = IntArray(blocks.size) { 1 }
        var remaining = (availableTextLines - blocks.size).coerceAtLeast(0)
        if (remaining > 0) {
            val remainders = DoubleArray(blocks.size)
            for (i in blocks.indices) {
                val exact = remaining.toDouble() * blockWeights[i] / totalWeight
                val whole = exact.toInt()
                allocatedLines[i] += whole
                remainders[i] = exact - whole
            }
            var leftover = availableTextLines - allocatedLines.sum()
            val order = blocks.indices.sortedByDescending { remainders[it] }
            var idx = 0
            while (leftover > 0 && order.isNotEmpty()) {
                allocatedLines[order[idx % order.size]]++
                leftover--
                idx++
            }
        }

        val result = mutableListOf<MushafLineItem>()
        var lineCounter = 1
        blocks.forEachIndexed { bIdx, (surahNum, _) ->
            val (startsHere, hasBismillah) = blockHasHeader[bIdx]
            val surahInfo = surahMap[surahNum]
            if (startsHere) {
                result.add(MushafLineItem.SurahBanner(surahNum, surahInfo))
            }
            if (hasBismillah && !surahInfo?.bismillah.isNullOrBlank()) {
                val formattedBismillah = surahInfo!!.bismillah!!
                    .split(" ")
                    .joinToString(" ") { formatWord(it, scriptStyle) }
                result.add(MushafLineItem.BismillahLine(surahNum, formattedBismillah))
            }
            val linesForBlock = splitTokensIntoBalancedLines(
                tokens = blockTokens[bIdx],
                desiredLines = allocatedLines[bIdx]
            )
            for (lineTokens in linesForBlock) {
                result.add(MushafLineItem.TextLine(lineNumber = lineCounter++, tokens = lineTokens))
            }
        }
        return result
    }

    private fun tokenWeight(token: MushafLineToken): Int = when (token) {
        is MushafLineToken.Word -> token.displayText.count { it !in '\u064B'..'\u065F' && it != '\u0670' }.coerceAtLeast(2) + 1
        is MushafLineToken.AyahMarker -> 3
    }

    private fun splitTokensIntoBalancedLines(
        tokens: List<MushafLineToken>,
        desiredLines: Int
    ): List<List<MushafLineToken>> {
        if (tokens.isEmpty()) return emptyList()
        val lineCount = desiredLines.coerceIn(1, tokens.size)
        if (lineCount == 1) return listOf(tokens)

        val totalWeight = tokens.sumOf { tokenWeight(it) }.toDouble()
        val targetPerLine = totalWeight / lineCount

        val lines = mutableListOf<List<MushafLineToken>>()
        var current = mutableListOf<MushafLineToken>()
        var currentWeight = 0

        for (i in tokens.indices) {
            val token = tokens[i]
            val w = tokenWeight(token)
            val remainingTokens = tokens.size - i
            val remainingLines = lineCount - lines.size

            // Keep ayah marker attached to its preceding word whenever possible
            val isMarker = token is MushafLineToken.AyahMarker
            if (current.isNotEmpty() && remainingLines > 1 && !isMarker) {
                val mustBreakForRemainingLines = remainingTokens <= remainingLines - 1
                val exceedsTarget = currentWeight + (w * 0.5) >= targetPerLine
                if (mustBreakForRemainingLines || exceedsTarget) {
                    lines.add(current)
                    current = mutableListOf()
                    currentWeight = 0
                }
            }
            current.add(token)
            currentWeight += w
        }
        if (current.isNotEmpty()) {
            lines.add(current)
        }
        return lines
    }

    data class StudyProfileSpec(
        val profile: StudyProfile,
        val reciter: ReciterOption,
        val fontOption: ArabicFontOption,
        val hideMode: HideMode,
        val strictness: AlignerStrictness,
        val themeMode: AppThemeMode,
        val readingSurface: ReadingSurfacePreset,
        val readerLayoutMode: ReaderLayoutMode,
        val mushafDisplayStyle: MushafDisplayStyle,
        val tajweedColorsEnabled: Boolean,
        val handsFreeWhisperEnabled: Boolean,
        val pauseToRepeatFactor: Float,
        val playbackSpeed: Float,
        val mistakeFeedbackStyle: MistakeFeedbackStyle
    )

    fun resolveStudyProfile(profile: StudyProfile): StudyProfileSpec = when (profile) {
        StudyProfile.COMMUTE_MODE -> StudyProfileSpec(
            profile = StudyProfile.COMMUTE_MODE,
            reciter = ReciterOption.HUSARY_MUALLIM,
            fontOption = ArabicFontOption.NOTO_NASKH_ARABIC,
            hideMode = HideMode.HIDE_UPCOMING,
            strictness = AlignerStrictness.LENIENT,
            themeMode = AppThemeMode.SYSTEM,
            readingSurface = ReadingSurfacePreset.APP_THEME,
            readerLayoutMode = ReaderLayoutMode.AYAH_BY_AYAH,
            mushafDisplayStyle = MushafDisplayStyle.FLOW,
            tajweedColorsEnabled = false,
            handsFreeWhisperEnabled = true,
            pauseToRepeatFactor = 1.0f,
            playbackSpeed = 1.0f,
            mistakeFeedbackStyle = MistakeFeedbackStyle.SOFT_TONE
        )

        StudyProfile.DEEP_HIFZ -> StudyProfileSpec(
            profile = StudyProfile.DEEP_HIFZ,
            reciter = ReciterOption.HUSARY,
            fontOption = ArabicFontOption.KFGQPC_HAFS,
            hideMode = HideMode.SMART_FADE,
            strictness = AlignerStrictness.STRICT,
            themeMode = AppThemeMode.LIGHT,
            readingSurface = ReadingSurfacePreset.APP_THEME,
            readerLayoutMode = ReaderLayoutMode.MUSHAF_PAGE,
            mushafDisplayStyle = MushafDisplayStyle.FIXED_15_LINE,
            tajweedColorsEnabled = true,
            handsFreeWhisperEnabled = false,
            pauseToRepeatFactor = 0.5f,
            playbackSpeed = 0.9f,
            mistakeFeedbackStyle = MistakeFeedbackStyle.VIBRATION_ONLY
        )

        StudyProfile.NIGHT_READ -> StudyProfileSpec(
            profile = StudyProfile.NIGHT_READ,
            reciter = ReciterOption.ALAFASY,
            fontOption = ArabicFontOption.SCHEHERAZADE_NEW,
            hideMode = HideMode.SHOW_ALL,
            strictness = AlignerStrictness.BALANCED,
            themeMode = AppThemeMode.DARK,
            readingSurface = ReadingSurfacePreset.TRUE_BLACK_OLED,
            readerLayoutMode = ReaderLayoutMode.MUSHAF_PAGE,
            mushafDisplayStyle = MushafDisplayStyle.FIXED_15_LINE,
            tajweedColorsEnabled = false,
            handsFreeWhisperEnabled = false,
            pauseToRepeatFactor = 0f,
            playbackSpeed = 1.0f,
            mistakeFeedbackStyle = MistakeFeedbackStyle.SILENT_HIGHLIGHT
        )
    }

    /**
     * Computes today's goal progress based on completed sessions today.
     * Pages are approximated cleanly as ceil(ayat / 15.0) matching the standard Madinah Mushaf (~15 ayat/page average).
     */
    fun computeDailyGoalProgress(
        goalType: DailyGoalType,
        goalTarget: Int,
        todayAyatCount: Int,
        todayDurationSeconds: Long
    ): Pair<Int, Float> {
        val safeTarget = goalTarget.coerceAtLeast(1)
        val achieved = when (goalType) {
            DailyGoalType.AYAT -> todayAyatCount.coerceAtLeast(0)
            DailyGoalType.PAGES -> if (todayAyatCount <= 0) 0 else ceil(todayAyatCount / 15.0).toInt()
            DailyGoalType.MINUTES -> (todayDurationSeconds / 60L).toInt().coerceAtLeast(0)
        }
        val fraction = (achieved.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        return achieved to fraction
    }
}
