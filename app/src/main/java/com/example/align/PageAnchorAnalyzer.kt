package com.example.align

/**
 * Pure Kotlin spatial Memory Palace analyzer for 604-page Madani Mushaf pages.
 * Identifies the 3 traditional Huffaz visual landmarks on any page:
 * - TOP anchor: opening [anchorWidth] words of the page
 * - MIDDLE anchor: [anchorWidth] words centered at the 50% midpoint of the page
 * - BOTTOM anchor: closing [anchorWidth] words of the page (page-turn bridge)
 */
enum class PageAnchorZone {
    TOP,
    MIDDLE,
    BOTTOM
}

data class PageAnchors(
    val topIndices: Set<Int>,
    val middleIndices: Set<Int>,
    val bottomIndices: Set<Int>
) {
    val allAnchorIndices: Set<Int> = topIndices + middleIndices + bottomIndices

    fun zoneOf(wordIndexOnPage: Int): PageAnchorZone? = when (wordIndexOnPage) {
        in topIndices -> PageAnchorZone.TOP
        in middleIndices -> PageAnchorZone.MIDDLE
        in bottomIndices -> PageAnchorZone.BOTTOM
        else -> null
    }
}

object PageAnchorAnalyzer {

    fun computeAnchors(totalWordsOnPage: Int, anchorWidth: Int = 3): PageAnchors {
        if (totalWordsOnPage <= 0 || anchorWidth <= 0) {
            return PageAnchors(emptySet(), emptySet(), emptySet())
        }
        val width = anchorWidth.coerceAtMost(totalWordsOnPage)
        val top = (0 until width).toSet()
        val bottomStart = (totalWordsOnPage - width).coerceAtLeast(0)
        val bottom = (bottomStart until totalWordsOnPage).toSet()

        val middle = if (totalWordsOnPage >= width * 3) {
            val midStart = ((totalWordsOnPage - width) / 2).coerceIn(width, bottomStart - width)
            (midStart until (midStart + width)).toSet()
        } else {
            emptySet()
        }

        return PageAnchors(
            topIndices = top,
            middleIndices = middle,
            bottomIndices = bottom
        )
    }

    /**
     * In Anchor Recall drill mode, only anchor words (and peeked words) remain visible
     * so the reciter reconstructs the entire Mushaf page between its 3 visual landmarks.
     */
    fun isWordVisibleInAnchorDrill(
        wordIndexOnPage: Int,
        anchors: PageAnchors,
        peekedIndices: Set<Int>
    ): Boolean {
        return wordIndexOnPage in anchors.allAnchorIndices || wordIndexOnPage in peekedIndices
    }
}
