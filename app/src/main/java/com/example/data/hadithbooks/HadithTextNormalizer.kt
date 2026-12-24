package com.example.data.hadithbooks

import java.text.Normalizer

/**
 * Folds text for the search index, for queries and for highlighting. The result is only ever
 * matched against, never displayed: stored hadith text is not changed by anything here.
 */
object HadithTextNormalizer {

    enum class Column { ARABIC, ENGLISH, INDONESIAN }

    /** [text] is the folded form; [source] maps each of its chars to an index in the input. */
    class Folded(val text: String, val source: IntArray)

    data class Token(val word: String, val start: Int, val end: Int)

    private const val APOSTROPHES = "'`\u2018\u2019\u201B\u02BC\u02BE\u02BF\u00B4\u2032"

    /** Spelling variants and transliterations of one Arabic word. Never meaning-based synonyms. */
    val VARIANT_GROUPS: List<List<String>> = listOf(
        "shalat sholat solat salat salah",
        "puasa shaum saum sawm",
        "sedekah shadaqah sadaqah sodaqoh",
        "zakat zakah",
        "wudhu wudu wudlu",
        "quran alquran koran",
        "rasulullah rosulullah",
        "ramadhan ramadan romadhon",
        "adzan azan adhan",
        "dzikir zikir dhikr",
        "doa dua",
        "jumat jumuah jumah",
        "aisyah aisha aisah",
        "umar omar",
        "utsman uthman usman",
        "hadits hadis hadith",
        "surga syurga",
        "jamaah jemaah",
        "idul eid ied",
        "umrah umroh",
        "haji hajj",
        "niat niyyah niyat"
    ).map { it.split(' ') }

    private val groupByWord: Map<String, List<String>> =
        VARIANT_GROUPS.flatMap { group -> group.map { it to group } }.toMap()

    /**
     * Ordinary Indonesian words that only look like a variant ("salah" = wrong / "salah satu" =
     * one of, "dua" = two). In the Indonesian column they neither trigger nor receive expansion.
     */
    private val INDONESIAN_HOMOGRAPHS = setOf("salah", "dua")

    /** Indonesian particles and possessives that attach to a noun. */
    internal val PARTICLES = listOf("nya", "lah", "kah", "ku", "mu")

    /** 0 means "drop this char", ' ' means a word boundary. */
    private fun foldChar(c: Char): Char {
        if (c.code < 128) {
            return when {
                c in 'a'..'z' || c in '0'..'9' -> c
                c in 'A'..'Z' -> c + 32
                c == '\'' || c == '`' || c == '[' || c == ']' -> NONE
                else -> ' '
            }
        }
        when (c) {
            '\u0623', '\u0625', '\u0622', '\u0671' -> return '\u0627'
            '\u0649' -> return '\u064A'
            '\u0629' -> return '\u0647'
            '\u0624' -> return '\u0648'
            '\u0626' -> return '\u064A'
            '\u0640' -> return NONE
            in '\u06D6'..'\u06ED' -> return NONE
            in '\u0660'..'\u0669' -> return '0' + (c - '\u0660')
            in '\u06F0'..'\u06F9' -> return '0' + (c - '\u06F0')
        }
        if (c in APOSTROPHES) return NONE
        val type = Character.getType(c).toByte()
        if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK || type == Character.FORMAT) {
            return NONE
        }
        if (!Character.isLetterOrDigit(c)) return ' '
        val lower = Character.toLowerCase(c)
        return if (lower.code in 0x00C0..0x024F || lower.code in 0x1E00..0x1EFF) {
            Normalizer.normalize(lower.toString(), Normalizer.Form.NFD)[0]
        } else {
            lower
        }
    }

    private const val NONE = '\u0000'

    fun foldWithOffsets(input: String): Folded {
        val out = StringBuilder(input.length)
        val source = IntArray(input.length)
        for (i in input.indices) {
            val f = foldChar(input[i])
            if (f == NONE) continue
            source[out.length] = i
            out.append(f)
        }
        return Folded(out.toString(), source)
    }

    /** Folded words joined by single spaces. */
    fun fold(input: String): String = words(input).joinToString(" ")

    fun words(input: String): List<String> {
        val out = ArrayList<String>()
        val word = StringBuilder()
        for (c in input) {
            val f = foldChar(c)
            if (f == NONE) continue
            if (f == ' ') {
                if (word.isNotEmpty()) {
                    out += word.toString()
                    word.setLength(0)
                }
            } else {
                word.append(f)
            }
        }
        if (word.isNotEmpty()) out += word.toString()
        return out
    }

    /** Folded words of [input] with their [start, end) range in the original string. */
    fun tokens(input: String): List<Token> {
        val folded = foldWithOffsets(input)
        val out = ArrayList<Token>()
        var start = -1
        for (i in 0..folded.text.length) {
            val boundary = i == folded.text.length || folded.text[i] == ' '
            if (boundary && start >= 0) {
                var end = folded.source[i - 1] + 1
                // Keep trailing tashkeel inside the highlighted range.
                while (end < input.length && foldChar(input[end]) == NONE && input[end] !in "[]$APOSTROPHES") end++
                out += Token(folded.text.substring(start, i), folded.source[start], end)
                start = -1
            } else if (!boundary && start < 0) {
                start = i
            }
        }
        return out
    }

    /** "بالنيات" -> "النيات": the word without an attached و ف ب ك ل before the article. */
    fun withoutProclitic(word: String): String? {
        var i = 0
        if (i < word.length && (word[i] == 'و' || word[i] == 'ف')) i++
        if (i < word.length && (word[i] == 'ب' || word[i] == 'ك')) i++
        if (i > 0 && word.startsWith("ال", i) && word.length - i >= 4) return word.substring(i)
        val j = if (word.startsWith("و") || word.startsWith("ف")) 1 else 0
        if (word.startsWith("لل", j) && word.length - j >= 4) return "ال" + word.substring(j + 2)
        return null
    }

    /** Other spellings under which [word] of [column] should also be found. */
    fun alternatives(word: String, column: Column): List<String> {
        if (column == Column.ARABIC) return listOfNotNull(withoutProclitic(word))
        val indonesian = column == Column.INDONESIAN
        // "shalatnya" is also "sholatnya": the same word with a particle attached.
        val suffix = if (word in groupByWord) "" else {
            PARTICLES.firstOrNull { word.endsWith(it) && word.dropLast(it.length) in groupByWord }.orEmpty()
        }
        val stem = word.dropLast(suffix.length)
        if (indonesian && stem in INDONESIAN_HOMOGRAPHS) return emptyList()
        val group = groupByWord[stem] ?: return emptyList()
        return group.filter { it != stem && !(indonesian && it in INDONESIAN_HOMOGRAPHS) }.map { it + suffix }
    }

    /**
     * The words, then the other spellings of each occurrence, so that every spelling of a word
     * also has the same term frequency and so ranks the same.
     */
    fun indexText(input: String, column: Column): String {
        val words = words(input)
        return (words + words.flatMap { alternatives(it, column) }).joinToString(" ")
    }
}
