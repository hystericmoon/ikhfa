package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import com.example.R
import com.example.ui.components.DockDestination
import com.example.ui.components.HadithHubTab
import com.example.ui.components.MemorizationHubTab
import com.example.ui.components.PracticeHubTab
import com.example.ui.components.SettingsHubTab

enum class ActiveHub {
    QURAN,
    MEMORIZATION,
    PRACTICE,
    GAMES,
    HADITH,
    SETTINGS
}

object ContextualDockCatalog {

    const val QURAN_SURAHS = "quran_surahs"
    const val QURAN_READER = "quran_reader"
    const val QURAN_QUEUE = "quran_queue"
    const val QURAN_STYLE = "quran_style"

    const val GAMES_PUZZLE = "games_puzzle"
    const val GAMES_IMAM_TEST = "games_imam_test"

    val quranDock: List<DockDestination> = listOf(
        DockDestination(
            id = QURAN_SURAHS,
            labelRes = R.string.dock_quran_surahs,
            selectedIcon = Icons.Filled.FormatListBulleted,
            unselectedIcon = Icons.Outlined.FormatListBulleted,
            testTag = "dock_quran_surahs"
        ),
        DockDestination(
            id = QURAN_READER,
            labelRes = R.string.dock_quran_reader,
            selectedIcon = Icons.Filled.MenuBook,
            unselectedIcon = Icons.Outlined.MenuBook,
            testTag = "dock_quran_reader"
        ),
        DockDestination(
            id = QURAN_QUEUE,
            labelRes = R.string.dock_quran_queue,
            selectedIcon = Icons.AutoMirrored.Filled.PlaylistPlay,
            unselectedIcon = Icons.AutoMirrored.Outlined.PlaylistPlay,
            testTag = "dock_quran_queue"
        ),
        DockDestination(
            id = QURAN_STYLE,
            labelRes = R.string.dock_quran_style,
            selectedIcon = Icons.Filled.Palette,
            unselectedIcon = Icons.Outlined.Palette,
            testTag = "dock_quran_style"
        )
    )

    val memorizationDock: List<DockDestination> = listOf(
        DockDestination(
            id = MemorizationHubTab.TODAY.name,
            labelRes = R.string.dock_hifz_today,
            selectedIcon = Icons.Filled.Schedule,
            unselectedIcon = Icons.Outlined.Schedule,
            testTag = "dock_hifz_today"
        ),
        DockDestination(
            id = MemorizationHubTab.PLANS.name,
            labelRes = R.string.dock_hifz_plans,
            selectedIcon = Icons.Filled.CalendarMonth,
            unselectedIcon = Icons.Outlined.CalendarMonth,
            testTag = "dock_hifz_plans"
        ),
        DockDestination(
            id = MemorizationHubTab.WEAK_SPOTS.name,
            labelRes = R.string.dock_hifz_weak,
            selectedIcon = Icons.Filled.Healing,
            unselectedIcon = Icons.Outlined.Healing,
            testTag = "dock_hifz_weak"
        ),
        DockDestination(
            id = MemorizationHubTab.MASTERY_MAP.name,
            labelRes = R.string.dock_hifz_map,
            selectedIcon = Icons.Filled.GridView,
            unselectedIcon = Icons.Outlined.GridView,
            testTag = "dock_hifz_map"
        )
    )

    val practiceDock: List<DockDestination> = listOf(
        DockDestination(
            id = PracticeHubTab.RECITE_STUDIO.name,
            labelRes = R.string.dock_practice_recite,
            selectedIcon = Icons.Filled.Mic,
            unselectedIcon = Icons.Outlined.MicNone,
            testTag = "dock_practice_recite"
        ),
        DockDestination(
            id = PracticeHubTab.COMMUTE_MODE.name,
            labelRes = R.string.dock_practice_commute,
            selectedIcon = Icons.Filled.Headphones,
            unselectedIcon = Icons.Outlined.Headphones,
            testTag = "dock_practice_commute"
        ),
        DockDestination(
            id = PracticeHubTab.SALAH_PREP.name,
            labelRes = R.string.dock_practice_salah,
            selectedIcon = Icons.Filled.Mosque,
            unselectedIcon = Icons.Outlined.Mosque,
            testTag = "dock_practice_salah"
        )
    )

    val gamesDock: List<DockDestination> = listOf(
        DockDestination(
            id = GAMES_PUZZLE,
            labelRes = R.string.dock_games_puzzle,
            selectedIcon = Icons.Filled.Extension,
            unselectedIcon = Icons.Outlined.Extension,
            testTag = "dock_games_puzzle"
        ),
        DockDestination(
            id = GAMES_IMAM_TEST,
            labelRes = R.string.dock_games_imam,
            selectedIcon = Icons.Filled.Casino,
            unselectedIcon = Icons.Outlined.Casino,
            testTag = "dock_games_imam"
        )
    )

    val hadithDock: List<DockDestination> = listOf(
        DockDestination(
            id = HadithHubTab.LIBRARY.name,
            labelRes = R.string.dock_hadith_library,
            selectedIcon = Icons.Filled.AutoStories,
            unselectedIcon = Icons.Outlined.AutoStories,
            testTag = "dock_hadith_library"
        ),
        DockDestination(
            id = HadithHubTab.BOOKS.name,
            labelRes = R.string.dock_hadith_books,
            selectedIcon = Icons.Filled.LibraryBooks,
            unselectedIcon = Icons.Outlined.LibraryBooks,
            testTag = "dock_hadith_books"
        ),
        DockDestination(
            id = HadithHubTab.SAVED.name,
            labelRes = R.string.dock_hadith_saved,
            selectedIcon = Icons.Filled.Bookmark,
            unselectedIcon = Icons.Outlined.BookmarkBorder,
            testTag = "dock_hadith_saved"
        ),
        DockDestination(
            id = HadithHubTab.TOPICS.name,
            labelRes = R.string.dock_hadith_topics,
            selectedIcon = Icons.Filled.Category,
            unselectedIcon = Icons.Outlined.Category,
            testTag = "dock_hadith_topics"
        )
    )

    val settingsDock: List<DockDestination> = listOf(
        DockDestination(
            id = SettingsHubTab.STYLE_PROFILES.name,
            labelRes = R.string.dock_settings_style,
            selectedIcon = Icons.Filled.Palette,
            unselectedIcon = Icons.Outlined.Palette,
            testTag = "dock_settings_style"
        ),
        DockDestination(
            id = SettingsHubTab.RECITATION.name,
            labelRes = R.string.dock_settings_recite,
            selectedIcon = Icons.Filled.RecordVoiceOver,
            unselectedIcon = Icons.Outlined.RecordVoiceOver,
            testTag = "dock_settings_recite"
        ),
        DockDestination(
            id = SettingsHubTab.OFFLINE_AUDIO.name,
            labelRes = R.string.dock_settings_audio,
            selectedIcon = Icons.Filled.Headphones,
            unselectedIcon = Icons.Outlined.Headphones,
            testTag = "dock_settings_audio"
        ),
        DockDestination(
            id = SettingsHubTab.SYSTEM.name,
            labelRes = R.string.dock_settings_system,
            selectedIcon = Icons.Filled.Tune,
            unselectedIcon = Icons.Outlined.Tune,
            testTag = "dock_settings_system"
        )
    )

    /**
     * Resolves which contextual hub (and therefore dynamic bottom dock / NavigationRail)
     * should be displayed for the active route.
     *
     * Returns `null` on Bento Home (which shows the floating Search pill instead of nav tabs),
     * full-screen focused experiences (Reader, Recite, Commute, Search), and active puzzle gameplay.
     */
    fun resolveActiveHub(
        currentRoute: String?,
        isPuzzleGameplayActive: Boolean
    ): ActiveHub? {
        if (currentRoute == null) return null
        return when {
            currentRoute == IkhfaRoutes.ROUTE_HOME -> null
            currentRoute == IkhfaRoutes.ROUTE_SURAH_LIST -> ActiveHub.QURAN
            currentRoute == IkhfaRoutes.ROUTE_REVIEW -> ActiveHub.MEMORIZATION
            currentRoute == IkhfaRoutes.ROUTE_PRACTICE -> ActiveHub.PRACTICE
            currentRoute == IkhfaRoutes.ROUTE_SURAH_PUZZLE -> {
                if (isPuzzleGameplayActive) null else ActiveHub.GAMES
            }
            currentRoute == IkhfaRoutes.ROUTE_IMAM_TEST -> ActiveHub.GAMES
            currentRoute.startsWith(IkhfaRoutes.ROUTE_HADITH_BASE) -> ActiveHub.HADITH
            currentRoute == IkhfaRoutes.ROUTE_SETTINGS ||
                currentRoute == IkhfaRoutes.ROUTE_READER_SETTINGS -> ActiveHub.SETTINGS
            else -> null
        }
    }

    fun destinationsFor(hub: ActiveHub): List<DockDestination> = when (hub) {
        ActiveHub.QURAN -> quranDock
        ActiveHub.MEMORIZATION -> memorizationDock
        ActiveHub.PRACTICE -> practiceDock
        ActiveHub.GAMES -> gamesDock
        ActiveHub.HADITH -> hadithDock
        ActiveHub.SETTINGS -> settingsDock
    }
}
