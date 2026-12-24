package com.example.ui

import androidx.compose.ui.graphics.Color
import com.example.data.AppColorPalette
import com.example.data.Ayah
import com.example.data.RevelationType
import com.example.data.SurahInfo
import com.example.memorization.MemorizationStatus
import com.example.ui.hadith.HadithCollectionFilter
import com.example.ui.hadith.HadithGradeFilter
import com.example.ui.navigation.ActiveHub
import com.example.ui.navigation.ContextualDockCatalog
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.search.SearchMemorizationFilter
import com.example.ui.search.UnifiedSearchFilters
import com.example.ui.search.UnifiedSearchViewModel
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class BentoNavigationAndSearchTest {

    private fun linearChannel(c: Float): Double =
        if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun relativeLuminance(color: Color): Double =
        0.2126 * linearChannel(color.red) +
            0.7152 * linearChannel(color.green) +
            0.0722 * linearChannel(color.blue)

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun routes_buildExpectedDestinationsIncludingHomePracticeAndHadithDeepLink() {
        assertEquals("home", IkhfaRoutes.ROUTE_HOME)
        assertEquals("practice", IkhfaRoutes.ROUTE_PRACTICE)
        assertEquals("hadith", IkhfaRoutes.hadithRoute(null))
        assertEquals("hadith", IkhfaRoutes.hadithRoute("   "))
        assertEquals("hadith?hadithId=3412", IkhfaRoutes.hadithRoute("3412"))
        assertEquals("reader/2?initialAyah=255", IkhfaRoutes.readerRoute(2, 255))
        assertEquals("recite/67?startAyah=1&endAyah=10", IkhfaRoutes.reciteRoute(67, 1, 10))
        assertEquals("commute/112?startAyah=1&endAyah=4", IkhfaRoutes.commuteRoute(112, 1, 4))
    }

    @Test
    fun contextualDock_hidesOnHomeAndFullScreenExperiencesAndAdaptsPerHub() {
        // Hidden on Bento Home (uses floating search pill instead of nav tabs)
        assertNull(ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_HOME, false))
        // Hidden on full-screen focused screens
        assertNull(ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_READER, false))
        assertNull(ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_RECITE, false))
        assertNull(ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_COMMUTE, false))
        assertNull(ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_SEARCH, false))
        assertNull(ContextualDockCatalog.resolveActiveHub(null, false))

        // Active hubs & tab counts match DESIGN.md
        assertEquals(
            ActiveHub.QURAN,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_SURAH_LIST, false)
        )
        assertEquals(4, ContextualDockCatalog.destinationsFor(ActiveHub.QURAN).size)

        assertEquals(
            ActiveHub.MEMORIZATION,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_REVIEW, false)
        )
        assertEquals(4, ContextualDockCatalog.destinationsFor(ActiveHub.MEMORIZATION).size)

        assertEquals(
            ActiveHub.PRACTICE,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_PRACTICE, false)
        )
        assertEquals(3, ContextualDockCatalog.destinationsFor(ActiveHub.PRACTICE).size)

        // Games hub shows 2 tabs on puzzle map / imam test, hides during active puzzle gameplay
        assertEquals(
            ActiveHub.GAMES,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_SURAH_PUZZLE, false)
        )
        assertNull(
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_SURAH_PUZZLE, true)
        )
        assertEquals(
            ActiveHub.GAMES,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_IMAM_TEST, false)
        )
        assertEquals(2, ContextualDockCatalog.destinationsFor(ActiveHub.GAMES).size)

        // Hadith hub matches both base route and query-parameterized deep link
        assertEquals(
            ActiveHub.HADITH,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_HADITH_BASE, false)
        )
        assertEquals(
            ActiveHub.HADITH,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_HADITH, false)
        )
        assertEquals(
            ActiveHub.HADITH,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.hadithRoute("7521"), false)
        )
        assertEquals(4, ContextualDockCatalog.destinationsFor(ActiveHub.HADITH).size)

        assertEquals(
            ActiveHub.SETTINGS,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_SETTINGS, false)
        )
        assertEquals(
            ActiveHub.SETTINGS,
            ContextualDockCatalog.resolveActiveHub(IkhfaRoutes.ROUTE_READER_SETTINGS, false)
        )
        assertEquals(4, ContextualDockCatalog.destinationsFor(ActiveHub.SETTINGS).size)

        // Every hub destination has unique ids and testTags
        ActiveHub.entries.forEach { hub ->
            val items = ContextualDockCatalog.destinationsFor(hub)
            assertEquals(items.size, items.map { it.id }.toSet().size)
            assertEquals(items.size, items.map { it.testTag }.toSet().size)
        }
    }

    @Test
    fun unifiedSearchFacets_filterQuranByJuzRevelationAndMemorizationStatus() {
        val sampleAyah = Ayah(
            surah = 67,
            ayah = 1,
            juz = 29,
            displayWords = listOf("تَبَٰرَكَ"),
            matchWords = listOf("تبارك")
        )
        val surahMulk = SurahInfo(
            number = 67,
            arabicName = "الملك",
            transliteration = "Al-Mulk",
            englishName = "The Sovereignty",
            indonesianName = "Kerajaan",
            revelationType = RevelationType.MECCAN,
            ayahCount = 30,
            juzNumbers = listOf(29),
            juzStartAyahs = mapOf(29 to 1),
            bismillah = "بِسْمِ ٱللَّهِ"
        )

        val defaultFilters = UnifiedSearchFilters()
        assertEquals(0, defaultFilters.activeCount)
        assertFalse(defaultFilters.hasAnyFilter)
        assertTrue(
            UnifiedSearchViewModel.matchesQuranFacets(
                ayah = sampleAyah,
                surahInfo = surahMulk,
                status = null,
                isWeakSpot = false,
                filters = defaultFilters
            )
        )

        val matchingFacets = UnifiedSearchFilters(
            selectedJuz = 29,
            revelationFilter = RevelationType.MECCAN,
            memorizationFilter = SearchMemorizationFilter.MEMORIZED
        )
        assertEquals(3, matchingFacets.activeCount)
        assertTrue(matchingFacets.hasQuranFilters)
        assertTrue(
            UnifiedSearchViewModel.matchesQuranFacets(
                ayah = sampleAyah,
                surahInfo = surahMulk,
                status = MemorizationStatus.MEMORIZED,
                isWeakSpot = false,
                filters = matchingFacets
            )
        )
        assertFalse(
            UnifiedSearchViewModel.matchesQuranFacets(
                ayah = sampleAyah,
                surahInfo = surahMulk,
                status = MemorizationStatus.MEMORIZING,
                isWeakSpot = false,
                filters = matchingFacets
            )
        )
        assertFalse(
            UnifiedSearchViewModel.matchesQuranFacets(
                ayah = sampleAyah,
                surahInfo = surahMulk,
                status = MemorizationStatus.MEMORIZED,
                isWeakSpot = false,
                filters = matchingFacets.copy(selectedJuz = 30)
            )
        )
        assertFalse(
            UnifiedSearchViewModel.matchesQuranFacets(
                ayah = sampleAyah,
                surahInfo = surahMulk,
                status = MemorizationStatus.MEMORIZED,
                isWeakSpot = false,
                filters = matchingFacets.copy(revelationFilter = RevelationType.MEDINAN)
            )
        )

        val weakFilter = UnifiedSearchFilters(memorizationFilter = SearchMemorizationFilter.WEAK_SPOTS)
        assertTrue(
            UnifiedSearchViewModel.matchesQuranFacets(
                ayah = sampleAyah,
                surahInfo = surahMulk,
                status = MemorizationStatus.MEMORIZING,
                isWeakSpot = true,
                filters = weakFilter
            )
        )
        assertFalse(
            UnifiedSearchViewModel.matchesQuranFacets(
                ayah = sampleAyah,
                surahInfo = surahMulk,
                status = MemorizationStatus.MEMORIZED,
                isWeakSpot = false,
                filters = weakFilter
            )
        )
    }

    @Test
    fun unifiedSearchFacets_filterHadithByCollectionGradeAndOfflineCache() {
        val bukhariSahihOffline = UnifiedSearchFilters(
            hadithCollectionFilter = HadithCollectionFilter.BUKHARI,
            hadithGradeFilter = HadithGradeFilter.SAHIH,
            hadithOfflineOnly = true
        )
        assertEquals(3, bukhariSahihOffline.activeCount)
        assertTrue(bukhariSahihOffline.hasHadithFilters)

        assertTrue(
            UnifiedSearchViewModel.matchesHadithFacets(
                attribution = "Narrated by Al-Bukhari (1)",
                grade = "Sahih",
                isOfflineCached = true,
                filters = bukhariSahihOffline
            )
        )
        assertFalse(
            UnifiedSearchViewModel.matchesHadithFacets(
                attribution = "Narrated by Al-Bukhari (1)",
                grade = "Sahih",
                isOfflineCached = false,
                filters = bukhariSahihOffline
            )
        )
        assertFalse(
            UnifiedSearchViewModel.matchesHadithFacets(
                attribution = "Narrated by Muslim (45)",
                grade = "Sahih",
                isOfflineCached = true,
                filters = bukhariSahihOffline
            )
        )
        assertFalse(
            UnifiedSearchViewModel.matchesHadithFacets(
                attribution = "Narrated by Al-Bukhari (1)",
                grade = "Hasan",
                isOfflineCached = true,
                filters = bukhariSahihOffline
            )
        )
    }

    @Test
    fun bentoCardSurfacePairings_passWcagAaContrastAcrossAllTenPalettesLightAndDark() {
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { isDark ->
                val scheme = resolveColorScheme(palette, dark = isDark)
                val tag = "${palette.key} (${if (isDark) "dark" else "light"})"

                // Hero Quran card: primaryContainer / onPrimaryContainer + primary / onPrimary
                assertTrue(
                    "$tag primaryContainer/onPrimaryContainer < 4.5",
                    contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5
                )
                assertTrue(
                    "$tag primary/onPrimary < 4.5",
                    contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5
                )

                // Memorization card: secondaryContainer / onSecondaryContainer
                assertTrue(
                    "$tag secondaryContainer/onSecondaryContainer < 4.5",
                    contrastRatio(scheme.onSecondaryContainer, scheme.secondaryContainer) >= 4.5
                )

                // Games & Test 10% accent card: tertiaryContainer / onTertiaryContainer + tertiary / onTertiary
                assertTrue(
                    "$tag tertiaryContainer/onTertiaryContainer < 4.5",
                    contrastRatio(scheme.onTertiaryContainer, scheme.tertiaryContainer) >= 4.5
                )
                assertTrue(
                    "$tag tertiary/onTertiary < 4.5",
                    contrastRatio(scheme.onTertiary, scheme.tertiary) >= 4.5
                )

                // Practice & Hadith cards: surfaceContainerLow / onSurface + live pill surfaceContainerLowest / onSurface
                assertTrue(
                    "$tag surfaceContainerLow/onSurface < 4.5",
                    contrastRatio(scheme.onSurface, scheme.surfaceContainerLow) >= 4.5
                )
                assertTrue(
                    "$tag surfaceContainerLowest/onSurface < 4.5",
                    contrastRatio(scheme.onSurface, scheme.surfaceContainerLowest) >= 4.5
                )
            }
        }
    }

    @Test
    fun contextualDockLabels_areConciseInBothEnglishAndIndonesian() {
        val resourceFiles = listOf(
            "EN" to listOf(
                File("src/main/res/values/strings.xml"),
                File("app/src/main/res/values/strings.xml")
            ).firstOrNull { it.exists() },
            "ID" to listOf(
                File("src/main/res/values-in/strings.xml"),
                File("app/src/main/res/values-in/strings.xml")
            ).firstOrNull { it.exists() }
        )

        val dockEntryRegex = Regex("""<string\s+name="(dock_[^"]+)">([^<]+)</string>""")
        resourceFiles.forEach { (locale, file) ->
            if (file == null) return@forEach
            val matches = dockEntryRegex.findAll(file.readText()).toList()
            assertTrue("Expected contextual dock labels in $locale", matches.size >= 15)
            matches.forEach { m ->
                val key = m.groupValues[1]
                val value = m.groupValues[2].trim()
                assertTrue(
                    "$locale dock label $key='$value' exceeds 12 chars and risks clipping on 360dp",
                    value.length <= 12
                )
            }
        }
    }
}
