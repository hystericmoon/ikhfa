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
     * Words where Indonesian / Iqro' / Kemenag Rasm Imla'i traditionally preserves the dagger alif
     * (fathah berdiri U+0670) rather than expanding to an explicit Alif.
     */
    private val IMLAEI_KEEP_DAGGER_ALIF_ROOTS = setOf(
        "الله", "لله", "بالله", "تالله", "والله", "فالله",
        "الرحمن", "رحمن",
        "هذا", "هذه", "هذان", "هذين", "هؤلاء", "ههنا",
        "ذلك", "ذلكم", "ذلكما", "ذلكن", "كذلك", "فذلك", "ولذلك",
        "لكن", "ولكن", "لكنهم", "لكنه", "لكني",
        "اله", "الها", "الهكم", "الهنا", "الهك", "الهه", "الهين", "الاله",
        "طه", "يس", "اولئك", "فاولئك", "واولئك", "السموات"
    )

    /**
     * Formats a single Quran display word according to [style] while strictly guaranteeing
     * a non-empty 1:1 token mapping with the original Uthmani word list.
     */
    fun formatWord(uthmaniWord: String, style: ScriptStyle): String {
        if (uthmaniWord.isEmpty() ||
            style == ScriptStyle.UTHMANI ||
            style == ScriptStyle.SHEMERLY ||
            style == ScriptStyle.TAJWEED
        ) {
            return uthmaniWord
        }
        return when (style) {
            ScriptStyle.UTHMANI, ScriptStyle.SHEMERLY, ScriptStyle.TAJWEED -> uthmaniWord
            ScriptStyle.UTHMANI_REGULAR -> toUthmaniRegularDisplay(uthmaniWord)
            ScriptStyle.INDO_PAK -> toIndoPakDisplay(uthmaniWord)
            ScriptStyle.LPMQ -> toImlaeiIqroDisplay(uthmaniWord)
        }.ifBlank { uthmaniWord }
    }

    /**
     * Formats an Arabic phrase or single word according to [style] cleanly.
     */
    fun format(text: String, style: ScriptStyle): String {
        if (text.isBlank() ||
            style == ScriptStyle.UTHMANI ||
            style == ScriptStyle.SHEMERLY ||
            style == ScriptStyle.TAJWEED
        ) {
            return text
        }
        return text.split(" ").joinToString(" ") { token ->
            if (token.isBlank()) token else formatWord(token, style)
        }
    }

    /**
     * Formats all display words of an [Ayah] while preserving exact 1:1 indices
     * with [Ayah.displayWords] and [Ayah.matchWords].
     * When [lineMap] carries exact 1:1 word-aligned Imla'i or Indo-Pak forms (from bundled
     * `assets/quran_imlaei.json` or cached Quran.com v4 words), those exact words are preferred.
     */
    fun formatDisplayWords(
        ayah: Ayah,
        style: ScriptStyle,
        lineMap: MadinahPageLineMap? = null
    ): List<String> {
        if (style == ScriptStyle.UTHMANI || style == ScriptStyle.SHEMERLY || style == ScriptStyle.TAJWEED) {
            return ayah.displayWords
        }
        return ayah.displayWords.mapIndexed { idx, uthmaniWord ->
            val coord = Triple(ayah.surah, ayah.ayah, idx)
            val exactOverride = when (style) {
                ScriptStyle.LPMQ -> lineMap?.imlaeiWords?.get(coord)
                ScriptStyle.INDO_PAK -> lineMap?.indopakWords?.get(coord)
                else -> null
            }
            if (!exactOverride.isNullOrBlank()) {
                exactOverride
            } else {
                formatWord(uthmaniWord, style)
            }
        }
    }

    /**
     * Adapts Tanzil Uthmani display text into Classic Madani (1405) / Usmani Regular:
     * preserves classic Uthmani word spelling & dagger alif while converting
     * Madinah-specific small high sukun/wasla marks to standard regular Arabic diacritics
     * and trimming marginal pause dots for crisp classic print legibility.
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
     * Adapts Tanzil Uthmani orthographic marks to Indo-Pak (Subcontinent / Nastaliq)
     * conventions: standard jazm sukun (U+0652), ulta pesh / khadi zer (U+0657 / U+0656),
     * Alif-Maddah normalization (ءَا -> آ), traditional waqf stop marks, and standard Alif.
     */
    private fun toIndoPakDisplay(word: String): String {
        val sb = StringBuilder(word.length + 4)
        var i = 0
        while (i < word.length) {
            val ch = word[i]
            // Uthmani separate hamza + fathah + alif (ءَا) -> Indo-Pak Alif Maddah (آ)
            if (ch == '\u0621' && i + 2 < word.length && word[i + 1] == '\u064E' && word[i + 2] == '\u0627') {
                sb.append('\u0622')
                i += 3
                continue
            }
            when (ch) {
                '\u06E1' -> sb.append('\u0652') // Small high dotless head of khah -> Jazm sukun
                '\u06DF' -> sb.append('\u0652') // Small high rounded zero -> Jazm sukun
                '\u0671' -> sb.append('\u0627') // Alif Wasla -> standard Alif for Indo-Pak legibility
                '\u06E5' -> sb.append('\u0657') // Small Waw -> inverted damma (ulta pesh)
                '\u06E6' -> sb.append('\u0656') // Small Yeh -> subscript alef (khadi zer)
                '\u06D6' -> sb.append(" \u06D6") // Waqf Sila (صلى)
                '\u06D7' -> sb.append(" \u06D7") // Waqf Qila (قلى)
                '\u06D8' -> sb.append(" \u06D8") // Waqf Lazim (م)
                '\u06D9' -> sb.append(" \u06D9") // Waqf La (لا)
                '\u06DA' -> sb.append(" \u06DA") // Waqf Jaiz (ج)
                '\u06DB' -> sb.append(" \u06DB") // Mu'anaqah (ۛ)
                '\u06E9' -> sb.append(" \u06E9") // Sajdah mark (۩)
                '\u06E0', '\u06EC', '\u06ED', '\u06EA', '\u06EB' -> Unit // Strip Madinah-specific small dots
                else -> sb.append(ch)
            }
            i++
        }
        return sb.toString().trim().ifEmpty { word }
    }

    /**
     * Adapts Tanzil Uthmani display text to Rasm Imla'i (Iqro' / Indonesian Kemenag LPMQ) conventions,
     * clearly separated from Rasm Uthmani:
     * - Standard round sukun (U+0652) & plain Alif (U+0627) instead of Uthmani sukun/Alif Wasla
     * - Converts Uthmani ءَا -> آ (Alif Maddah) and strips Uthmani silent circle (U+06DF) after plural waw
     * - Expands Uthmani وٰ (e.g. ٱلصَّلَوٰةَ -> الصَّلَاةَ) and medial dagger alif (ٱلْكِتَٰبُ -> الْكِتَابُ)
     *   into explicit Alif per Iqro' / Imla'i spelling while preserving fathah berdiri on Allah/Ar-Rahman/demonstratives
     * - Converts small waw/yeh to dammah terbalik (U+0657) & kasrah berdiri (U+0656)
     */
    private fun toImlaeiIqroDisplay(word: String): String {
        val skeleton = buildString {
            for (c in word) {
                when (c) {
                    '\u0671', '\u0623', '\u0625', '\u0622' -> append('\u0627')
                    in '\u0621'..'\u064A' -> if (c != '\u0640') append(c)
                }
            }
        }
        val preserveDaggerAlif = skeleton in IMLAEI_KEEP_DAGGER_ALIF_ROOTS

        val sb = StringBuilder(word.length + 4)
        var i = 0
        while (i < word.length) {
            val ch = word[i]
            // 1. Uthmani ءَا -> Imla'i آ
            if (ch == '\u0621' && i + 2 < word.length && word[i + 1] == '\u064E' && word[i + 2] == '\u0627') {
                sb.append('\u0622')
                i += 3
                continue
            }
            // 2. Uthmani وٰ (waw + dagger alif, e.g., الصَّلَوٰةَ / الزَّكَوٰةَ / الْحَيَوٰةَ) -> ا (explicit Alif)
            if (ch == '\u0648' && i + 1 < word.length && word[i + 1] == '\u0670') {
                sb.append('\u0627')
                i += 2
                continue
            }
            // 3. Medial Uthmani dagger alif on standard words (e.g., الْكِتَٰبُ -> الْكِتَابُ)
            if (ch == '\u0670' && !preserveDaggerAlif) {
                val prev = if (sb.isNotEmpty()) sb[sb.length - 1] else '\u0000'
                val isAfterAlifOrMaksura = prev == '\u0627' || prev == '\u0649' || prev == '\u064A'
                if (!isAfterAlifOrMaksura) {
                    sb.append('\u0627')
                    i++
                    continue
                }
            }
            // 4. Silent Uthmani zero circle (U+06DF) after Alif/Waw (e.g. آمَنُوا۟ -> آمَنُوا)
            if (ch == '\u06DF') {
                val prev = if (sb.isNotEmpty()) sb[sb.length - 1] else '\u0000'
                if (prev == '\u0627' || prev == '\u0648' || prev == '\u064A') {
                    i++
                    continue
                }
                sb.append('\u0652')
                i++
                continue
            }

            when (ch) {
                '\u0671' -> sb.append('\u0627') // Alif Wasla -> clear Alif
                '\u06E1' -> sb.append('\u0652') // Standard round sukun (tanda sukun Iqro'/LPMQ)
                '\u06E5' -> sb.append('\u0657') // Small Waw -> dammah terbalik
                '\u06E6' -> sb.append('\u0656') // Small Yeh -> kasrah berdiri
                '\u06E0', '\u06EA', '\u06EB', '\u06EC', '\u06ED' -> Unit // Strip Madinah-only dots
                '\u0640' -> Unit // Clean join without forced tatweel
                else -> sb.append(ch)
            }
            i++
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
     * Builds exact printed Madinah 15-line [MushafLineItem] rows from a verified [MadinahPageLineMap]
     * (loaded from `assets/madinah_15line_map.json` or cached Quran.com API v4 page-line data).
     * Automatically falls back to [partitionIntoMadinahLines] if [lineMap] is null or incomplete.
     */
    fun buildLinesFromExactMap(
        page: MushafPageContent,
        surahMap: Map<Int, SurahInfo>,
        scriptStyle: ScriptStyle,
        lineMap: MadinahPageLineMap?
    ): List<MushafLineItem> {
        if (page.ayat.isEmpty()) return emptyList()
        if (lineMap == null || lineMap.wordLineNumbers.isEmpty()) {
            return partitionIntoMadinahLines(page, surahMap, scriptStyle, lineMap)
        }

        // Verify at least 85% of words on this page match exact coordinates; otherwise gracefully fall back
        var totalWords = 0
        var matchedWords = 0
        for (ayah in page.ayat) {
            totalWords += ayah.displayWords.size
            for (wIdx in ayah.displayWords.indices) {
                if (lineMap.wordLineNumbers.containsKey(Triple(ayah.surah, ayah.ayah, wIdx))) {
                    matchedWords++
                }
            }
        }
        if (totalWords == 0 || matchedWords < (totalWords * 0.85)) {
            return partitionIntoMadinahLines(page, surahMap, scriptStyle, lineMap)
        }

        // Bucket tokens into their exact 1..15 printed lines while preserving surah-start headers
        val lineBuckets = LinkedHashMap<Int, MutableList<MushafLineToken>>()
        val surahStartLine = LinkedHashMap<Int, Int>() // first text line of each Surah starting at Ayah 1

        var lastAssignedLine = 1
        for (ayah in page.ayat) {
            val formattedWords = formatDisplayWords(ayah, scriptStyle, lineMap)
            var ayahFirstLine: Int? = null
            var ayahLastLine = lastAssignedLine

            formattedWords.forEachIndexed { wIdx, wordText ->
                val exactLine = lineMap.wordLineNumbers[Triple(ayah.surah, ayah.ayah, wIdx)] ?: ayahLastLine
                val clampedLine = exactLine.coerceIn(1, 15)
                if (ayahFirstLine == null) ayahFirstLine = clampedLine
                ayahLastLine = clampedLine
                lastAssignedLine = clampedLine
                lineBuckets.getOrPut(clampedLine) { mutableListOf() }.add(
                    MushafLineToken.Word(
                        ayah = ayah,
                        wordIndex = wIdx,
                        displayText = wordText
                    )
                )
            }

            if (ayah.ayah == 1 && ayahFirstLine != null) {
                surahStartLine[ayah.surah] = ayahFirstLine!!
            }

            val markerLine = (lineMap.ayahMarkerLines[ayah.surah to ayah.ayah] ?: ayahLastLine).coerceIn(1, 15)
            lineBuckets.getOrPut(markerLine) { mutableListOf() }.add(
                MushafLineToken.AyahMarker(
                    ayah = ayah,
                    isSajdah = isSajdahAyah(ayah.surah, ayah.ayah)
                )
            )
        }

        // Emit Surah banners & Bismillah lines right before the first text line of each starting surah
        val surahsStartingBeforeLine = LinkedHashMap<Int, MutableList<Int>>()
        surahStartLine.forEach { (surahNum, firstLine) ->
            surahsStartingBeforeLine.getOrPut(firstLine) { mutableListOf() }.add(surahNum)
        }

        val result = mutableListOf<MushafLineItem>()
        val sortedLineNumbers = lineBuckets.keys.sorted()
        for (lineNum in sortedLineNumbers) {
            surahsStartingBeforeLine[lineNum]?.forEach { surahNum ->
                val surahInfo = surahMap[surahNum]
                result.add(MushafLineItem.SurahBanner(surahNum, surahInfo))
                if (!surahInfo?.bismillah.isNullOrBlank()) {
                    val formattedBismillah = format(surahInfo!!.bismillah!!, scriptStyle)
                    result.add(MushafLineItem.BismillahLine(surahNum, formattedBismillah))
                }
            }
            val tokens = lineBuckets[lineNum].orEmpty()
            if (tokens.isNotEmpty()) {
                result.add(MushafLineItem.TextLine(lineNumber = lineNum, tokens = tokens))
            }
        }
        return result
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
        scriptStyle: ScriptStyle,
        lineMap: MadinahPageLineMap? = null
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
                    val formatted = formatDisplayWords(ayah, scriptStyle, lineMap)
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
                val formattedBismillah = format(surahInfo!!.bismillah!!, scriptStyle)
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
