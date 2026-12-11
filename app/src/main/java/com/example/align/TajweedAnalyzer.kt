package com.example.align

/**
 * Pure Kotlin Tajweed rule analyzer for unmodified Tanzil Uthmani script.
 * Never modifies the underlying text — returns character index spans only.
 */
enum class TajweedRule {
    GHUNNAH,
    QALQALAH,
    MADD,
    IKHFA,
    IDGHAM
}

data class TajweedSpan(
    val start: Int,
    val endExclusive: Int,
    val rule: TajweedRule
)

object TajweedAnalyzer {
    private const val SHADDAH = '\u0651'
    private const val SUKUN = '\u0652'
    private const val UTHMANI_SUKUN = '\u06E1' // Tanzil Uthmani high dotless head of khah
    private const val MADDAH = '\u0653'
    private const val DAGGER_ALEF = '\u0670'
    private const val FATHATAN = '\u064B'
    private const val DAMMATAN = '\u064C'
    private const val KASRATAN = '\u064D'

    private val QALQALAH_LETTERS = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val IKHFA_LETTERS = setOf(
        'ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك'
    )
    private val IDGHAM_LETTERS = setOf('ي', 'ر', 'م', 'ل', 'و', 'ن')
    private val MADD_BASE_LETTERS = setOf('ا', 'و', 'ي', 'ى', 'ٱ', 'آ')

    fun analyze(text: String): List<TajweedSpan> {
        if (text.isEmpty()) return emptyList()
        val spans = mutableListOf<TajweedSpan>()
        val n = text.length
        var i = 0

        while (i < n) {
            val ch = text[i]
            if (ch.isWhitespace() || isCombiningMark(ch)) {
                i++
                continue
            }

            // Capture cluster: base Arabic letter + all following combining diacritics
            var clusterEnd = i + 1
            while (clusterEnd < n && isCombiningMark(text[clusterEnd])) {
                clusterEnd++
            }
            val marks = text.substring(i + 1, clusterEnd)

            val hasShaddah = SHADDAH in marks
            val hasSukun = SUKUN in marks || UTHMANI_SUKUN in marks
            val hasTanween = FATHATAN in marks || DAMMATAN in marks || KASRATAN in marks
            val hasMaddah = MADDAH in marks || DAGGER_ALEF in marks

            val nextLetter = findNextBaseLetter(text, clusterEnd)

            when {
                // 1. Ghunnah: Noon or Meem with Shaddah
                (ch == 'ن' || ch == 'م') && hasShaddah -> {
                    spans.add(TajweedSpan(i, clusterEnd, TajweedRule.GHUNNAH))
                }

                // 2. Noon Sakinah / Tanween rules: Ikhfa or Idgham
                ((ch == 'ن' && (hasSukun || marks.isEmpty())) || hasTanween) && nextLetter != null -> {
                    when (nextLetter) {
                        in IKHFA_LETTERS -> spans.add(TajweedSpan(i, clusterEnd, TajweedRule.IKHFA))
                        in IDGHAM_LETTERS -> spans.add(TajweedSpan(i, clusterEnd, TajweedRule.IDGHAM))
                    }
                }

                // 3. Qalqalah: ق ط ب ج د with sukun
                ch in QALQALAH_LETTERS && hasSukun -> {
                    spans.add(TajweedSpan(i, clusterEnd, TajweedRule.QALQALAH))
                }

                // 4. Madd: Maddah or dagger alef or madd letter with maddah
                hasMaddah || ch == 'آ' || (ch in MADD_BASE_LETTERS && MADDAH in marks) -> {
                    spans.add(TajweedSpan(i, clusterEnd, TajweedRule.MADD))
                }
            }

            i = clusterEnd
        }

        return spans
    }

    fun detectRulesInWord(word: String): List<TajweedRule> {
        return analyze(word).map { it.rule }.distinct()
    }

    private fun isCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06ED)
    }

    private fun findNextBaseLetter(text: String, startIndex: Int): Char? {
        var idx = startIndex
        while (idx < text.length) {
            val c = text[idx]
            if (!c.isWhitespace() && !isCombiningMark(c) && c != '\u0640') {
                return c
            }
            idx++
        }
        return null
    }
}
