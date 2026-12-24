# App frame and Home top row

The code for this is on the branch `claude/rooms-wip`. It compiles and all 215 existing tests pass.

Still to do:
- Two part fixes in ui/room. Gem.kt, GemState.LEARNING: the edge line runs through the number and looks struck out; keep only a short tick at each side, or drop it and let the fill reach 3:1. New JuzFlower(strengths, modifier, centre): the 30-petal flower with an empty ring in the middle for "7 of 30 juz". Share the petal geometry with HomeCardArt; the Home drawing must not change.
- Shell tests: every hub tab state reaches its screen, no dock on any route, the Home search button opens search.
- Look at Home: light, dark, Obsidian dark, Peach Blossom light, 160% and 200% Indonesian at 360dp, landscape, tablet.

The hub tabs cannot be reached by touch on that branch until tasks 2 to 6 draw them, so do not merge it before then.

Routes are in ui/shell/: AppShell (shared state), HomeRoute, QuranRoutes, ReaderRoutes, PracticeRoutes (Memorize, Practice, Recite, Commute), HadithRoutes (Hadith, Search), SettingsRoutes (and the reading display and About sheets).
New screen parameters, with defaults, not used by the screens yet: SurahListScreen onResumeReading, onToggleQueue, onOpenDisplay; MemorizationScreen, PracticeHubScreen, SettingsScreen onSelectTab; HadithBooksScreen activeTab, onSelectTab.

## The full spec
Files: ui/IkhfaApp.kt, ui/home/BentoHomeScreen.kt, ui/navigation/*, strings for Home.
1. IkhfaApp: stop drawing FloatingLiquidGlassBottomDock and ContextualNavigationRail; remove selectedDockId / onSelectContextualDock / useNavRail / hub clearance. Pass selectedTab and onSelectTab (memorizationTab, practiceTab, hadithTab, settingsTab) into the hub screens as new parameters, so each screen draws its own tabs. Quran hub gets onResumeReading, onToggleQueue, onOpenDisplay callbacks (today's dock actions). Update each hub screen's signature only; do not restyle it. Screens keep working if a parameter is unused for now.
   Keep ContextualDockConfig data and its tests: the tabs reuse the ids and labels. Bottom clearance for screens = navigation bar + 16dp.
   Put the route blocks in clearly separated private composables or files per area (Quran, Memorize/Practice, Hadith/Search, Settings).
2. Home: paper background (colorScheme.background), no grain, no hairline. Top row: nun mark, "ikhfa · إخفاء" at 18sp bold, settings as RoomIconButton. Drop the tagline and the glass tuner button and panel: theme and colours are in Settings > Look, and glass is gone from the app. Do not delete the tuner files yet.
   Search: a 56dp flat button (radius 20, surfaceContainer, search icon from RoomIcons, "Search Quran, hadith and notes" / "Cari Al-Qur'an, hadis, dan catatan"), wraps to two lines at large text, no nested Filter pill (filters are on the search screen). Same width as the cards' row gutter, max 560dp centred. Keep the tag of the old pill. The cards end 16dp above it whatever its height: lay both out in one column instead of a fixed 96dp.
   Main button on the Today card: radius 20 like RoomButton.
   HomeCardsRow, tones and art stay as they are.
3. AppUpdateBanner stays on top; task 6 restyles it.
Tests: every hub tab state reaches its screen; Home shows no dock on any route; search button opens search; existing tests pass. Screenshots of Home: light, dark, Obsidian dark, Peach Blossom light, 160% and 200% Indonesian at 360dp, landscape, tablet.
