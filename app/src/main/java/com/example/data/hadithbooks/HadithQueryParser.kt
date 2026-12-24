package com.example.data.hadithbooks

sealed interface HadithQuery {
    /** Too short to search. */
    data object None : HadithQuery

    /** A citation lookup; [bookKey] is null when only a number was typed. */
    data class Number(val bookKey: String?, val number: String) : HadithQuery

    /** Folded words, all of which must match; the last one as a prefix. */
    data class Text(val words: List<String>) : HadithQuery {
        /** FTS4 MATCH argument. Words are folded letters and digits only, so no operator survives. */
        val match: String get() = words.joinToString(" ") + "*"

        /** The whole words, adjacent and in order. */
        val phrase: String get() = "\"" + words.joinToString(" ") + "\""
    }
}

object HadithQueryParser {
    private const val MAX_WORDS = 12
    private const val MAX_LENGTH = 200

    private val ALIASES: Map<String, String> = buildMap {
        fun add(key: String, vararg names: String) = names.forEach { put(it, key) }
        add(
            "bukhari", "bukhari", "bukhori", "bukhary", "al bukhari", "al bukhori",
            "sahih bukhari", "shahih bukhari", "sahih al bukhari", "shahih al bukhari"
        )
        add("muslim", "muslim", "sahih muslim", "shahih muslim")
        add(
            "abudawud", "abu dawud", "abu daud", "abu dawood", "abudawud", "abudaud",
            "sunan abu dawud", "sunan abu daud", "sunan abi dawud", "sunan abi daud"
        )
        add(
            "tirmidhi", "tirmidhi", "tirmidzi", "tirmizi", "tirmidi", "turmudzi", "turmuzi",
            "at tirmidhi", "at tirmidzi", "at tirmizi", "jami at tirmidhi", "jami at tirmidzi",
            "sunan tirmidzi", "sunan at tirmidzi"
        )
        add("nasai", "nasai", "an nasai", "annasai", "nasaai", "an nasaai", "sunan nasai", "sunan an nasai")
        add(
            "ibnmajah", "ibn majah", "ibnu majah", "ibnmajah", "ibnumajah", "ibn maja",
            "sunan ibn majah", "sunan ibnu majah"
        )
    }

    private val CITATION: Regex = run {
        val names = ALIASES.keys.sortedByDescending { it.length }.joinToString("|")
        Regex(
            "^(?:(?:hr|riwayat|hadits|hadis|hadith) )*(?:($names) ?)?" +
                "(?:(?:hadits|hadis|hadith|no|nomor|number) ?)*(\\d{1,5}(?:\\.\\d{1,2})?(?:[a-z]|aa)?)$"
        )
    }

    private fun citationForm(raw: String): String = buildString {
        for (c in raw.lowercase()) {
            when (c) {
                '\'', '`', '\u2019', '\u2018', '\u02BF', '\u02BE' -> Unit
                '-', '\u2013', '_', ',', '#', ':' -> append(' ')
                in '\u0660'..'\u0669' -> append('0' + (c - '\u0660'))
                else -> append(c)
            }
        }
    }
        .replace(Regex("\\bh\\.? ?r\\b\\.?"), "hr ")
        .replace(Regex("\\b(no|nomor)\\."), "$1 ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .removeSuffix(".")

    fun parse(raw: String): HadithQuery {
        val input = raw.take(MAX_LENGTH)
        // "2:255" is a verse reference, not a hadith number.
        if (!input.contains(':')) {
            CITATION.matchEntire(citationForm(input))?.let { m ->
                return HadithQuery.Number(ALIASES[m.groupValues[1]], m.groupValues[2])
            }
        }
        val words = HadithTextNormalizer.words(input).take(MAX_WORDS)
        if (words.sumOf { it.length } < 2) return HadithQuery.None
        return HadithQuery.Text(words)
    }
}
