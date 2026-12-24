package com.example.data.hadithbooks

import java.math.BigDecimal

data class HadithGrade(val grader: String, val grade: String) {
    /** The source writes "-" where a grader gave nothing. */
    val isGiven: Boolean get() = grade.isNotBlank() && grade.trim() != "-"

    val isWeak: Boolean
        get() {
            val g = HadithTextNormalizer.fold(grade)
            return WEAK_MARKERS.any { it in g }
        }

    private companion object {
        val WEAK_MARKERS = listOf("daif", "daeef", "dhaif", "maudu", "mawdu", "munkar", "batil", "shadh")
    }
}

/** The grade shown on list cards: Al-Albani's, else the first one actually given. */
fun List<HadithGrade>.shownGrade(): HadithGrade? =
    firstOrNull { it.isGiven && it.grader.contains("Albani", ignoreCase = true) }
        ?: firstOrNull { it.isGiven }

/** One hadith exactly as the source has it; a null text is missing in the source. */
data class HadithEntry(
    val bookKey: String,
    val id: Int,
    val hadithNumber: String,
    val citation: String?,
    val section: Int,
    val sectionTitle: String,
    val arabic: String?,
    val english: String?,
    val indonesian: String?,
    val grades: List<HadithGrade>
) {
    val ref: String get() = "$bookKey:$id"
}

data class HadithSection(val number: Int, val title: String, val count: Int)

data class HadithSearchRequest(
    val query: String,
    /** Null means every installed book. */
    val bookKeys: Set<String>? = null,
    val hideWeak: Boolean = false,
    /** Folded word the shown grade must contain, e.g. "sahih". */
    val gradeWord: String? = null
)

data class HadithSearchPage(
    val total: Int,
    val entries: List<HadithEntry>,
    /** Folded query words for highlighting; empty for a number lookup. */
    val words: List<String>
)

object HadithCitations {
    /** "402.2" stays, "52" and "52.0" become "52". */
    fun number(raw: String): String =
        raw.trim().toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: raw.trim()

    /**
     * Muslim is cited by the Abdul-Baqi number: "1599.01" is 1599a, ".02" b, ".27" aa.
     * A value that does not fit that scheme is shown as the source has it.
     */
    fun muslim(arabicNumber: String): String {
        val value = arabicNumber.trim().toBigDecimalOrNull() ?: return arabicNumber.trim()
        val base = value.toBigInteger()
        val hundredths = value.subtract(BigDecimal(base)).movePointRight(2)
        if (hundredths.signum() == 0) return base.toString()
        val n = runCatching { hundredths.intValueExact() }.getOrNull() ?: return number(arabicNumber)
        val suffix = when {
            n in 1..26 -> ('a' + n - 1).toString()
            n in 27..52 -> "a" + ('a' + n - 27)
            else -> return number(arabicNumber)
        }
        return "$base$suffix"
    }

    /** Leading integer of a citation, for "muslim 1599" to find 1599a, b, c. */
    fun integerPart(citation: String): Int? = citation.takeWhile { it.isDigit() }.toIntOrNull()
}
