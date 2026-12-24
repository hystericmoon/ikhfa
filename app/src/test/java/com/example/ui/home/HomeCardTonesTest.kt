package com.example.ui.home

import com.example.data.AppColorPalette
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeCardTonesTest {

    @Test
    fun everyCardReadsInEveryPaletteLightAndDark() {
        val failures = mutableListOf<String>()
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = resolveColorScheme(palette, dark = dark)
                HomeCard.entries.forEach { card ->
                    val tone = homeCardTone(card, scheme, dark)
                    val tag = "${palette.key} ${if (dark) "dark" else "light"} $card"
                    val text = contrastOf(tone.ink, tone.card)
                    val art = contrastOf(tone.main, tone.card)
                    if (text < 4.5f) failures += "$tag ink $text"
                    if (art < 3f) failures += "$tag art $art"
                }
            }
        }
        assertEquals(emptyList<String>(), failures)
    }
}
