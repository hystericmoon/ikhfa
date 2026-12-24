package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.AppColorPalette
import com.example.data.PaletteCategory
import com.example.data.ReaderPreferences
import com.example.update.AppUpdateController
import com.example.update.AppUpdateUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class Palettes603010AndUpdateTest {

    private fun linearChannel(c: Float): Double =
        if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun relativeLuminance(color: Color): Double =
        0.2126 * linearChannel(color.red) +
            0.7152 * linearChannel(color.green) +
            0.0722 * linearChannel(color.blue)

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun paletteCategoriesContainSixDeepAndFiveSoft() {
        assertEquals(6, AppColorPalette.byCategory(PaletteCategory.DEEP).size)
        assertEquals(5, AppColorPalette.byCategory(PaletteCategory.SOFT).size)
        assertEquals(11, AppColorPalette.entries.size)
        assertEquals(AppColorPalette.IKHFA_INDIGO, AppColorPalette.byCategory(PaletteCategory.DEEP).first())
    }

    @Test
    fun allPalettesRoundTripByKey() {
        AppColorPalette.entries.forEach { palette ->
            assertEquals(palette, AppColorPalette.fromKey(palette.key))
        }
        assertEquals(AppColorPalette.IKHFA_INDIGO, AppColorPalette.fromKey("unknown_key"))
        // Nothing stored means the brand default; a stored choice is kept.
        assertEquals(AppColorPalette.IKHFA_INDIGO, AppColorPalette.fromKey(null))
        assertEquals(AppColorPalette.IKHFA_INDIGO, ReaderPreferences().colorPalette)
        assertEquals(AppColorPalette.CEDAR_FOREST, AppColorPalette.fromKey("cedar_forest"))
    }

    @Test
    fun all603010ThemesPassWcagAaPlusInBothLightAndDark() {
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { isDark ->
                val scheme = resolveColorScheme(palette, dark = isDark)
                val label = "${palette.key} (${if (isDark) "dark" else "light"})"

                // Dominant 60% surface polarity check
                val bgLum = relativeLuminance(scheme.background)
                if (isDark) {
                    assertTrue("$label dark bg should be low luminance ($bgLum)", bgLum < 0.05)
                } else {
                    assertTrue("$label light bg should be high luminance ($bgLum)", bgLum > 0.80)
                }

                // WCAG AAA/AA+ contrast checks
                assertTrue(
                    "$label onBackground/background contrast too low",
                    contrastRatio(scheme.onBackground, scheme.background) >= 7.0
                )
                assertTrue(
                    "$label onSurfaceVariant/surface contrast too low",
                    contrastRatio(scheme.onSurfaceVariant, scheme.surface) >= 4.5
                )
                assertTrue(
                    "$label onPrimary/primary contrast too low",
                    contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5
                )
                assertTrue(
                    "$label onPrimaryContainer/primaryContainer contrast too low",
                    contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5
                )
                assertTrue(
                    "$label onSecondary/secondary contrast too low",
                    contrastRatio(scheme.onSecondary, scheme.secondary) >= 4.5
                )
                assertTrue(
                    "$label onSecondaryContainer/secondaryContainer contrast too low",
                    contrastRatio(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5
                )

                // Distinct 60:30:10 swatch colors
                val swatch = palette.swatch603010(isDark)
                assertNotEquals("$label 60% and 30% must differ", swatch.dominant60, swatch.secondary30)
                assertNotEquals("$label 30% and 10% must differ", swatch.secondary30, swatch.accent10)
                assertNotEquals("$label 60% and 10% must differ", swatch.dominant60, swatch.accent10)
            }
        }
    }

    @Test
    fun appUpdateCooldownAndDownloadProgressCalculateCorrectly() {
        val now = 1_000_000_000L
        assertTrue(AppUpdateController.isAutoCheckDue(0L, now))
        assertFalse(AppUpdateController.isAutoCheckDue(now - 60_000L, now))
        assertTrue(
            AppUpdateController.isAutoCheckDue(
                now - AppUpdateController.AUTO_CHECK_INTERVAL_MILLIS,
                now
            )
        )

        assertEquals(0f, AppUpdateUiState.Downloading(0L, 0L).progressFraction, 0.001f)
        assertEquals(0.5f, AppUpdateUiState.Downloading(500L, 1000L).progressFraction, 0.001f)
        assertEquals(1f, AppUpdateUiState.Downloading(1200L, 1000L).progressFraction, 0.001f)

        assertFalse(AppUpdateController.isSelfUpdateEligible(isDebugBuild = true))
        assertTrue(AppUpdateController.isSelfUpdateEligible(isDebugBuild = false))

        assertTrue(
            AppUpdateController.haveMatchingSignatureDigests(
                installedDigests = setOf("abc123"),
                archiveDigests = setOf("abc123")
            )
        )
        assertFalse(
            AppUpdateController.haveMatchingSignatureDigests(
                installedDigests = setOf("debug_cert"),
                archiveDigests = setOf("release_cert")
            )
        )
        assertFalse(
            AppUpdateController.haveMatchingSignatureDigests(
                installedDigests = emptySet(),
                archiveDigests = setOf("release_cert")
            )
        )
    }
}
