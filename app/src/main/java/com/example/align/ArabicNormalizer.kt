package com.example.align

/**
 * Pure Kotlin Arabic Quranic normalizer for recitation matching.
 * Zero Android dependencies.
 *
 * Strips tashkeel (U+064B–U+0652, U+0670, U+06D6–U+06ED), tatweel (U+0640),
 * and Quranic marks, then normalizes letter forms:
 * أ إ آ ٱ → ا, ى → ي, ة → ه, ؤ → و, ئ → ي.
 */
object ArabicNormalizer {

    private val WHITESPACE_REGEX = Regex("\\s+")

    fun normalize(input: String): String = normalizeCore(input, unifyHamzaSeats = false)

    /**
     * Canonical Uthmani/Imla'i form for tolerant recitation matching
     * (unifies hamza carriers ؤ/ئ/ء -> ء and standardizes common dagger-alef / waw-alef spellings).
     */
    fun canonicalUthmani(input: String): String {
        var result = normalizeCore(input, unifyHamzaSeats = true)
        if (result.isEmpty()) return ""
        for ((uthmani, standard) in UTHMANI_VARIANT_PAIRS) {
            result = result.replace(uthmani, standard)
        }
        return result
    }

    private fun normalizeCore(input: String, unifyHamzaSeats: Boolean): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val code = ch.code
            // Strip tashkeel U+064B–U+0652, superscript alef U+0670, Quranic annotation marks U+06D6–U+06ED, tatweel U+0640
            if (code in 0x064B..0x0652 ||
                code == 0x0670 ||
                code in 0x06D6..0x06ED ||
                code == 0x0640 ||
                code in 0x0653..0x065F ||
                code in 0x0610..0x061A
            ) {
                continue
            }
            val mapped = when (ch) {
                '\u0623', '\u0625', '\u0622', '\u0671' -> '\u0627' // أ إ آ ٱ → ا
                '\u0649' -> '\u064A'                               // ى → ي
                '\u0629' -> '\u0647'                               // ة → ه
                '\u0624' -> if (unifyHamzaSeats) '\u0621' else '\u0648' // ؤ → و (or ء)
                '\u0626' -> if (unifyHamzaSeats) '\u0621' else '\u064A' // ئ → ي (or ء)
                else -> ch
            }
            // Keep Arabic letters and spaces only
            if (mapped.code in 0x0621..0x064A || mapped == ' ') {
                sb.append(mapped)
            }
        }
        val trimmed = sb.toString().trim()
        // Only ' ' survives the filter above, so only a double space can need collapsing.
        return if (trimmed.contains("  ")) trimmed.replace(WHITESPACE_REGEX, " ") else trimmed
    }

    private val UTHMANI_VARIANT_PAIRS = listOf(
        "سموات" to "سماوات",
        "رحمان" to "رحمن",
        "الاه" to "اله",
        "الصلوه" to "الصلاه",
        "الزكوه" to "الزكاه",
        "الحيوه" to "الحياه",
        "ملءكه" to "ملاءكه"
    )

    /**
     * Extracts the first visible Arabic base letter of a display word for "First letter only" hide mode.
     */
    fun firstBaseLetter(displayWord: String): String {
        for (ch in displayWord) {
            val code = ch.code
            if (code in 0x0621..0x063A || code in 0x0641..0x064A || code == 0x0671) {
                return ch.toString()
            }
        }
        return displayWord.firstOrNull()?.toString().orEmpty()
    }

    /**
     * Computes Levenshtein edit distance between two strings.
     */
    fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val cost = if (ca == b[j - 1]) 0 else 1
                val deletion = prev[j] + 1
                val insertion = curr[j - 1] + 1
                val substitution = prev[j - 1] + cost
                curr[j] = minOf(deletion, insertion, substitution)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    /**
     * Normalized Levenshtein similarity in [0.0, 1.0].
     */
    fun normalizedSimilarity(rawA: String, rawB: String): Double {
        val a = normalize(rawA).replace(" ", "")
        val b = normalize(rawB).replace(" ", "")
        if (a.isEmpty() && b.isEmpty()) return 1.0
        val maxLen = maxOf(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshteinDistance(a, b)
        return (1.0 - dist.toDouble() / maxLen.toDouble()).coerceIn(0.0, 1.0)
    }
}
