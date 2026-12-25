package com.example.ui.shell

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.data.hadithbooks.HadithBookState
import com.example.ui.components.HadithHubTab
import com.example.ui.hadith.HadithRoom
import com.example.ui.hadith.HadithViewModel
import com.example.ui.hadith.defaultHadithTab
import com.example.ui.hadithbooks.HadithBooksViewModel
import com.example.ui.navigation.IkhfaRoutes
import com.example.ui.search.UnifiedSearchScreen
import com.example.ui.search.UnifiedSearchViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/** Hadith, Six Books and Search (track D). */
internal fun NavGraphBuilder.hadithRoutes(shell: AppShell) {
    with(shell) {
        // Hadith, both screens, and the direct detail open.
        composable(
            route = IkhfaRoutes.ROUTE_HADITH,
            arguments = listOf(
                navArgument(IkhfaRoutes.ARG_HADITH_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(IkhfaRoutes.ARG_BOOK_HADITH) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(IkhfaRoutes.ARG_BOOK_QUERY) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(IkhfaRoutes.ARG_BOOK_COLLECTION) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(IkhfaRoutes.ARG_BOOK_GRADE) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { entry ->
            val booksViewModel: HadithBooksViewModel = viewModel(
                factory = remember(hadithBooksRepository) {
                    viewModelFactory {
                        initializer {
                            HadithBooksViewModel(hadithBooksRepository, createSavedStateHandle())
                        }
                    }
                }
            )
            val bookRef = entry.arguments?.getString(IkhfaRoutes.ARG_BOOK_HADITH)
            val bookQuery = entry.arguments?.getString(IkhfaRoutes.ARG_BOOK_QUERY)
            var openedFromOutside by rememberSaveable(entry.id) { mutableStateOf(false) }
            LaunchedEffect(booksViewModel, bookRef, bookQuery) {
                if (!openedFromOutside && (bookRef != null || bookQuery != null)) {
                    openedFromOutside = true
                    booksViewModel.openFromOutside(
                        ref = bookRef,
                        query = bookQuery,
                        bookKey = entry.arguments?.getString(IkhfaRoutes.ARG_BOOK_COLLECTION),
                        gradeWord = entry.arguments?.getString(IkhfaRoutes.ARG_BOOK_GRADE)
                    )
                }
            }
            val requestedHadithId = entry.arguments?.getString(IkhfaRoutes.ARG_HADITH_ID)
            var consumedHadithId by rememberSaveable(entry.id) { mutableStateOf<String?>(null) }
            val pendingHadithId = requestedHadithId?.takeIf { it != consumedHadithId }

            val hadithViewModel: HadithViewModel = viewModel(
                factory = remember(hadithRepository, preferences.language) {
                    HadithViewModel.Factory(hadithRepository, preferences.language)
                }
            )
            // Opened plainly (from Home) before the books' state was read: pick the tab when it arrives,
            // unless the reader has moved by then.
            val plain = requestedHadithId == null && bookRef == null && bookQuery == null
            var tabSettled by rememberSaveable(entry.id) {
                mutableStateOf(!plain || hadithBooksRepository.states.value != null)
            }
            LaunchedEffect(entry.id) {
                if (!tabSettled) {
                    val states = hadithBooksRepository.states.filterNotNull().first()
                    if (!tabSettled && hadithTab == HadithHubTab.LIBRARY) hadithTab = defaultHadithTab(states)
                    tabSettled = true
                }
            }

            HadithRoom(
                booksViewModel = booksViewModel,
                hadithViewModel = hadithViewModel,
                preferences = preferences,
                recognitionEngineFactory = {
                    recognitionEngineFactory(preferences.recognitionEngineMode)
                },
                activeTab = hadithTab,
                onSelectTab = {
                    tabSettled = true
                    hadithTab = it
                },
                onNavigateBack = navigateBack,
                initialHadithId = pendingHadithId,
                onInitialHadithConsumed = { consumedHadithId = requestedHadithId }
            )
        }

        // Search across Quran, hadith and notes.
        composable(route = IkhfaRoutes.ROUTE_SEARCH) {
            val searchViewModel: UnifiedSearchViewModel = viewModel(
                key = "search_${preferences.selectedTranslationKey}_${preferences.language.code}",
                factory = remember(
                    quranRepository,
                    translationRepository,
                    hadithRepository,
                    memorizationRepository,
                    preferences.selectedTranslationKey,
                    preferences.language
                ) {
                    UnifiedSearchViewModel.Factory(
                        quranRepository = quranRepository,
                        translationRepository = translationRepository,
                        hadithRepository = hadithRepository,
                        hadithBooks = hadithBooksRepository,
                        memorizationRepository = memorizationRepository,
                        activeTranslationKey = preferences.selectedTranslationKey,
                        language = preferences.language
                    )
                }
            )
            val bookStates by hadithBooksRepository.states.collectAsState()
            UnifiedSearchScreen(
                viewModel = searchViewModel,
                preferences = preferences,
                onOpenReader = { s, a ->
                    navController.navigate(IkhfaRoutes.readerRoute(s, a))
                },
                onOpenRecite = { s, start, end ->
                    audioPlayer.stop()
                    navController.navigate(IkhfaRoutes.reciteRoute(s, start, end))
                },
                onOpenHadith = { hadithId ->
                    hadithTab = HadithHubTab.LIBRARY
                    navController.navigate(IkhfaRoutes.hadithRoute(hadithId))
                },
                onOpenBookHadith = { ref ->
                    hadithTab = HadithHubTab.BOOKS
                    navController.navigate(IkhfaRoutes.bookHadithRoute(ref))
                },
                onSeeAllBookHits = { request ->
                    hadithTab = HadithHubTab.BOOKS
                    navController.navigate(
                        IkhfaRoutes.bookSearchRoute(
                            query = request.query,
                            collection = request.bookKeys?.singleOrNull(),
                            grade = request.gradeWord
                        )
                    )
                },
                onNavigateBack = navigateBack,
                noBooksDownloaded = bookStates?.values?.none { it is HadithBookState.Ready } == true,
                onOpenSixBooks = {
                    hadithTab = HadithHubTab.BOOKS
                    navController.navigate(IkhfaRoutes.hadithRoute())
                }
            )
        }
    }
}
