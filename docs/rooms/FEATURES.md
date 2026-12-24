# Every feature, state and test tag of the app before Rooms

Line numbers are from before the redesign and drift; search by name.
Home is no longer as described: it is now five swipeable cards.

READ-ONLY INVENTORY of /home/user/ikhfa Android Compose UI (app/src/main/java/com/example/ui). Nothing edited, no Gradle run. Labels are English values from res/values/strings.xml (values-in has the same 983 lines in Indonesian). Order within a screen is source order, which is usually visual order; conditional branches are marked "if". Home (ui/home) is excluded from the detail, only its entry points are listed.

CONFIDENCE NOTES
- Per-screen content was built from the composable bodies, the string references and the component calls, not from rendering. Floating overlays (dock, search pill, update banner), z-order and the Mushaf drawing code (MushafArtwork.kt, 895 lines) are not itemized visually. Glass/haze compositing was not verified on a device.
- Stock-component counts are grep counts of call sites, so aliases or fully qualified calls could be missed.
- "Files" counts for shared components include the defining file and imports. They approximate screen reach, not call sites.

=====================================================
PART A. DESTINATIONS
=====================================================

0. ENTRY AND NAV GRAPH
- Onboarding is shown before the NavHost when preferences.onboardingCompleted is false: IkhfaApp.kt:279 (OnboardingScreen, returns early).
- NavHost lives in IkhfaApp.kt:437. Routes (IkhfaRoutes.kt): home, surah_list, unified_search, hadith (optional args hadithId, bookHadith, bookQuery, bookCollection, bookGrade), review, practice, settings, reader_settings, reader/{surah}?initialAyah&layoutSwitch, recite/{surah}?startAyah&endAyah, commute/{surah}?startAyah&endAyah. That is 11 composable entries.
- Contextual bottom dock (or a NavigationRail at width >= 600dp) switches tabs inside a hub. Tabs are not on-screen TabRows. Hub tab enums: MemorizationHubTab {TODAY, PLANS, WEAK_SPOTS, MASTERY_MAP}, PracticeHubTab {RECITE_STUDIO, COMMUTE_MODE, SALAH_PREP}, HadithHubTab {LIBRARY, BOOKS, SAVED, TOPICS}, SettingsHubTab {STYLE_PROFILES, RECITATION, OFFLINE_AUDIO, SYSTEM}. Hub dock labels: Quran = Surahs, Resume, Queue, Style. Memorization = Today, Plans, Weak, Map. Practice = Recite, Commute, Salah. Hadith = Library, 6 Books, Saved, Topics. Settings = Style, Recite, Audio, System. Source: navigation/ContextualDockConfig.kt:66-204, strings dock_*.
- Floating search pill on the hub screens and Home navigates to unified_search.
- Non-route overlays: DisplaySettingsSheet (a full-screen Dialog, IkhfaApp showAppearanceSheet), AboutDialog (showAboutDialog), AppUpdateBanner (global overlay), GlassTunerPanel (toggled only from Home, BentoHomeScreen.kt:137).
- Reader settings route (reader_settings) renders the same SettingsScreen, but back returns to the reader.

1. QURAN HUB - SURAH LIST
Entry: Home "Quran & Mushaf" card, or Quran dock. Composable: surahlist/SurahListScreen.kt:105. Helpers: QueueSelectionActionBanner :421, SurahListMiniPlayerBar :516, JuzFilterRow :697, SurahRow :735, EmptySearchState :882. ViewModel: SurahListViewModel.kt.
Top to bottom:
- GlassTopBar. Normal mode: title "Quran & Mushaf", back orb (hub_back_to_home_cd), saved-bookmarks orb (cd_open_saved_bookmarks; Bookmark filled if any saved). Queue select mode: close orb (action_close), title "Select Surahs" or "N selected", "Clear" pill (action_clear).
- Queue selection banner (GlassCard), if queue mode: hint "Tap Surahs in the order you want to listen.", Cancel, loop toggle (Loop Off / Loop Surah / Loop All), "Listen (N)" / "Listen" pill.
- Loading: ExpressiveLoadingBox "Loading Quran text…".
- Error: GlassCard with "Could not load Quran data. Please try again." and Retry pill (retry_load_button).
- LazyColumn (surah_list):
  - GlassSearchBar, placeholder "Search surah, number, or meaning…", clear cd.
  - JuzFilterRow: "All" pill then "Juz N" pills 1-30, Check icon on selected.
  - Empty: EmptySearchState "No matching surah" plus the subtitle "Try searching by Arabic name, transliteration, English or Indonesian meaning, or surah number."
  - SurahRow per surah: number or selection-order badge, GraphicEq icon while playing, transliteration and meaning, "N ayat" plus Meccan/Medinan, and if a juz filter is active "Juz N · starts ayah N".
- Mini player (if audio playing): OpticalGlassSurface with a LinearProgressIndicator, a GraphicEq icon, "ayah/rangeEnd · reciter" text, stop orb (cd_stop_audio), loop pill, prev-surah, play/pause (or spinner while loading), next-surah orbs.
- SavedBookmarksSheet (see section 13).
States: loading, error+retry, empty search, queue selection mode, mini player, playing. No offline state of its own.
Shared: GlassTopBar, GlassSearchBar, GlassCard, GlassPillButton, GlassHeaderOrbButton, GlassInnerOrbButton, OpticalGlassSurface, ExpressiveLoadingBox, SavedBookmarksSheet.
Stock unstyled: LinearProgressIndicator (mini player, drawStopIndicator = {}).
Test tags: surah_list, surah_list_bookmarks_btn, surah_item_<n>, juz_filter_all, juz_filter_chip_<n>, retry_load_button, queue_select_clear_btn, queue_selection_action_bar, queue_select_cancel_btn, queue_select_loop_toggle, play_selected_surahs_btn, surah_list_mini_player, mini_player_stop, mini_player_loop, mini_player_prev_surah, mini_player_play_pause, mini_player_next_surah.

2. UNIFIED SEARCH ("Search & Topics")
Entry: Home floating search pill (ROUTE_SEARCH). Composable: search/UnifiedSearchScreen.kt:85. Helpers: QuranHitInnerBlock :526. Filter UI: search/SearchFilterControls.kt - SearchScopeTabs :67, SearchFilterRow :116, SearchFilterSheet :217, SectionTitle :298, QuranFilterGroups :309, HadithFilterGroups :359, FilterGroup :413, ChoiceChip :431. ViewModel: UnifiedSearchViewModel.kt.
Top to bottom:
- GlassTopBar "Search & Topics", back orb (cd_back).
- GlassSearchBar, placeholder "Search Arabic, translation, 2:255, hadith, or notes…".
- SearchScopeTabs: SecondaryScrollableTabRow with Tab items. Labels All / Quran / Hadith / Notes / Topics. Indicator is the stock 3dp primary line (TabRowDefaults.SecondaryIndicator).
- Filter row (if scope uses Quran or Hadith filters): FlowRow with "Filters" pill (count variant "Filters · N"), then RemovableFilterChips: "Juz N", revelation, memorization, collection, grade, "Offline only".
- Indexing: ExpressiveLoadingBox "Loading Quran text…".
- LazyColumn (unified_search_results):
  - Topics mode: "Curated Topic Collections" header and GlassCard topic cards (expandable, badge "N ayat", preview hits).
  - "Browse" banner when filters are active and the query is blank: "Showing results matching your active filters."
  - No hits: GlassCard "No results" (or "No notes yet" plus its hint in the notes scope), hint "Try an Arabic word…", "Clear all" pill when filters are active.
  - Quran section: header "Quran (N)", GlassCards per hit with Read (MenuBook) and Recite (Mic) pills, Juz badge, translation snippet.
  - Hadith section: header "Hadith (N)", GlassCards with AutoStories icon, forward orb (hint "Opens Hadith details"), grade/attribution badges, translation snippet, tag search_hadith_hit_<id>.
  - Books section: header "Six Books (N)" and "See all" pill (search_books_see_all), HadithEntryCards.
  - Notes section: header "Notes (N)", StickyNote2 icon cards.
- SearchFilterSheet (ModalBottomSheet, skipPartiallyExpanded): title "Filters" (search_filters_toggle), groups (each with a heading): Juz (All + 1-30), Revealed (Any / Meccan / Medinan), Memorization (Any / Memorized / Learning / Weak spots), Collection (All / Al-Bukhari / Muslim), Grade (Any / Sahih / Hasan), "Offline only" switch row (Switch with null onCheckedChange). Footer: "Clear all" TextButton (search_clear_filters_btn) and "Show results" / "Show 1 result" / "Show N results" Button (search_filter_show, min width 210dp).
States: indexing, empty/no results, notes empty, topics mode, facet-browse banner.
Shared: GlassTopBar, GlassSearchBar, GlassCard, GlassPillBadge, GlassPillButton, GlassInnerOrbButton, FilterRowPill, RemovableFilterChip, HadithEntryCard, ExpressiveLoadingBox.
Stock unstyled: SecondaryScrollableTabRow + Tab (scope tabs), ModalBottomSheet (filter sheet), Switch (offline), TextButton (Clear all), Button (Show results), HorizontalDivider (topic card, filter groups), FlowRow layout.
Test tags: search_scope_row, search_scope_{all,quran,hadith,notes,topics}, search_facets_row, search_filter_button, search_active_{juz,revelation,memorization,collection,grade,offline}, search_filter_sheet, search_filter_sheet_content, search_clear_filters_btn, search_filter_show, search_facet_{juz,juz_all,juz_<n>,revealed_any,meccan,medinan,memorization_any,memorized,learning,weak_spots,collection_all,bukhari,muslim,grade_any,sahih,hasan,offline}, topic_card_<id>, search_hadith_hit_<id>, search_books_see_all, unified_search_results.

3. HADITH HUB (Library / Saved / Topics tabs, and the Six Books route)
Entry: Home "Hadith Library" card, hub dock, search hit, hadith?hadithId deep link. Composable: hadith/HadithScreen.kt:101 (library/saved/topics); hadith detail sheet HadithScreen.kt:863; filter sheet :619; list card :770. HadithHifzSheet.kt:91. ViewModel: HadithViewModel.kt.
The hadith route shows HadithBooksScreen (section 4) when the tab is BOOKS, otherwise HadithScreen.
Top to bottom (LIBRARY / SAVED):
- GlassTopBar "Hadith Library", subtitle "Source: HadeethEnc.com (IslamHouse)", back cd hub_back_to_home_cd.
- Search row: GlassSearchBar "Search hadiths by title or topic…" plus GlassHeaderOrbButton (Tune, cd hadith_filter_button_cd, test tag hadith_filter_btn, with a BadgedBox/Badge showing the active filter count).
- Category LazyRow: "Essential Offline" starter pill and category pills (Check icon on selected). Hidden in SAVED mode.
- Active topic chip (Close icon) when a topic is picked.
- Loading: ExpressiveLoadingBox "Loading authentic hadiths…".
- Error (listError and no items): GlassCard "Could not reach HadeethEnc.com. Check your connection or browse Essential Offline hadiths." with Retry.
- Empty: GlassCard "No hadiths match your filter." (or "No hadiths match your current filters."), Reset filters pill, Load more pill.
- LazyColumn (hadith_list): HadithListCard per item (title, meta, Offline ready (CloudDone) label, bookmark orb; hadith_card_<id>). If the saved item is not available offline: "Saved hadith #N" / "Not available offline · Tap to load". Then Load more pill (hadith_load_more_btn) and the attribution footer "Authentic hadiths provided unmodified by HadeethEnc.com (IslamHouse.com)."
TOPICS tab: LazyColumn (hadith_topics_list): "Browse by Topic" header, subtitle "Pick a theme to filter the library instantly.", a starter GlassCard, and category GlassCards with a count badge and pill buttons.
Filter sheet (HadithFilterBottomSheet, ModalBottomSheet): title "Filter Hadiths", "Reset filters" pill, "Offline / Cached only" switch row (switch testTag hadith_filter_offline_switch, hint "Show only starter and previously opened hadiths"), "Collection" connected toggle (All / Al-Bukhari / Muslim), "Grade" connected toggle (All / Sahih / Hasan), "Done" pill.
Detail sheet (HadithDetailSheet, ModalBottomSheet): title, bookmark orb, grade and attribution badges, Arabic text in a Surface, translation text, "Memorize This Hadith (Hide & Recite)" pill with Mic (hadith_memorize_btn), "Explanation (Sharh)", "Key Benefits", "Arabic Vocabulary", source footer. Loading: spinner plus the caption. Error sheet: "Couldn't load this hadith. Check your connection and try again." with Retry (hadith_detail_retry_btn).
HadithHifzSheet (ModalBottomSheet, reached from the detail sheet): title "Hadith Hide & Recite", Close TextButton. ExpressiveConnectedToggleGroup for hide styles (Show all / Hide upcoming / First letter / Hide ayah). ExpressiveWavyLinearProgress with "N / N words matched · N hints". Error banner (Surface, ErrorOutline icon) using the mic-permission / microphone / network / timeout / failed messages. Word Surfaces (per-word status colours). Mic Button (hadith_hifz_mic_btn, error-container colours while reciting, Mic / Stop label Start / Stop). OutlinedButton Reset.
States: loading, offline error, empty, filter-empty, detail loading, detail error, saved-unavailable card, mic permission denied / recognition error in Hifz.
Shared: GlassTopBar, GlassSearchBar, GlassHeaderOrbButton, GlassCard, GlassPillButton, GlassPillBadge, GlassInnerOrbButton, ExpressiveConnectedToggleGroup, ExpressiveLoadingBox, ExpressiveWavyLinearProgress.
Stock unstyled: Scaffold, ModalBottomSheet (x3: filter, detail, Hifz), Switch (offline), BadgedBox + Badge (filter count), HorizontalDivider, TextButton (Hifz Close), Button (mic), OutlinedButton (Hifz Reset, Hifz error retry), Surface (Hifz word tokens and error banner).
Test tags: hadith_topics_list, hadith_filter_btn, hadith_active_topic_chip, hadith_reset_filters_btn, hadith_load_more_btn, hadith_list, hadith_card_<id>, hadith_detail_error, hadith_detail_retry_btn, hadith_memorize_btn, hadith_filter_sheet, hadith_filter_reset_btn, hadith_filter_offline_switch, hadith_filter_col_{all,bukhari,muslim}, hadith_filter_grade_{all,sahih,hasan}, hadith_hifz_mic_btn.

4. SIX BOOKS (hadith route, BOOKS tab)
Entry: hub dock "6 Books", unified search "See all" or a book hit (bookHadithRoute / bookSearchRoute), dock in hadith hub. Composable: hadithbooks/HadithBooksScreen.kt:116. Sub-composables: BooksList :214, WideButton :235, SourceLine :247, ConfirmDialog :285, Shelf :304, BookRow :371, LoadMoreAtEnd :495, Results :507, FilterPill :630, ChapterList :641, SectionList :715, HadithBookDetail :739, TextPanel :937. Components file: hadithbooks/HadithBooksComponents.kt (HadithEntryCard :142, GradeLine :117). ViewModel: HadithBooksViewModel.kt.
Routing: the screen uses a BackHandler and step-back through detail → section → chapter → shelf.
Top to bottom:
- GlassTopBar titled with the book name, or "Six Books", or the citation of the open hadith. Back cd cd_back (hadithbooks_back_btn).
- Loading (states null): ExpressiveLoadingBox "Searching…".
- Shelf (no query, or nothing installed): if any installed, GlassSearchBar "Words or “Muslim 1599”…". Then LazyColumn (hadithbooks_shelf): intro "Download the six major hadith collections once…", WideButton "Download all six (about N MB)" or "Download the other books (about N MB)" (hadithbooks_download_all), "Uses about N MB on this device.", a BookRow for each of the six books (name, "N hadith · about N MB download" or "N hadith", status line Not downloaded / Waiting to download / Downloading N% / Preparing search… / Ready offline / failure text; LinearProgressIndicator while downloading or queued; Cancel pill; Download/Retry pill; Remove orb with confirm dialog), then the source line "Text and translations: fawazahmed0/hadith-api. Translators are not named by the source."
- Results (query non-blank and installed): filter pills "All books", per-book pills, "Hide weak"; a grade RemovableFilterChip ("Hasan" / "Sahih"). Count text: "Type at least 2 characters." / "Searching…" / "1 result" / "N results". HadithEntryCards. Empty: GlassCard "No hadith found", "Searched for “…” in: …", "Weak-graded hadith are hidden.", Clear filters pill, WideButton "Download the other books (about N MB)". "Show more" pill at the end.
- Chapter list (book open): jump row with OutlinedTextField "Hadith number" and "Go" pill, "No hadith with number N in this book." message; GlassCards per chapter "Chapter N" or "Introduction" with the count.
- Section list (section open): GlassCards of HadithEntryCards.
- Detail (detailRef open): HadithBookDetail: GlassCard citation (e.g. "Chapter" style text), Arabic panel or "The source has no Arabic text for this hadith.", translation panel or "An Indonesian translation is not yet available for this hadith." / "The source has no English translation for this hadith.", grades card ("Grades", "Name: grade" lines or "This collection carries no separate grading in the source." / "The source gives no grade for this hadith."), pills Copy (Copied when done), Share, Previous, Next.
Dialogs: ConfirmDialog (AlertDialog) for metered download "Download on mobile data?" ("This connection is metered. The download is about N MB.", confirm "Download", "Cancel") and for removal "Remove <book>?" ("It will be deleted from this device. You can download it again.", confirm "Remove").
States: loading, shelf empty (intro only), queued, downloading %, preparing, ready, failed (network / checksum / storage), metered confirm, no results, keep typing, hide-weak empty.
Shared: GlassTopBar, GlassSearchBar, GlassCard, GlassPillButton, GlassInnerOrbButton, GlassPillBadge, HadithEntryCard, RemovableFilterChip, ExpressiveLoadingBox.
Stock unstyled: Scaffold, Button (WideButton, 52dp min height), TextButton (dialog Cancel/confirm), AlertDialog (ConfirmDialog), OutlinedTextField (chapter jump), LinearProgressIndicator (book rows), HorizontalDivider (detail grades).
Test tags: hadithbooks_shelf, hadithbooks_download_all, hadithbooks_download_missing, hadithbooks_search_input, hadithbooks_results, hadithbooks_filter_all, hadithbooks_filter_<book>, hadithbooks_filter_weak, hadithbooks_filter_grade, hadithbooks_count, hadithbooks_clear_filters, hadithbooks_load_more, hadithbooks_chapters, hadithbooks_jump_input, hadithbooks_jump_go, hadithbooks_chapter_<n>, hadithbooks_section, hadithbooks_detail, hadithbooks_translation, hadithbooks_missing_translation, hadithbooks_copy, hadithbooks_share, hadithbooks_previous, hadithbooks_next, hadithbooks_confirm, hadithbooks_back_btn, hadithbook_row_<key>, hadithbook_download_<key>, hadithbook_cancel_<key>, hadithbook_remove_<key>, hadithbook_hit_<book>_<id>.

5. MEMORIZATION HUB (Today / Plans / Weak / Map)
Entry: Home "Memorization & Map" card (ROUTE_REVIEW), hub dock, and Reader/Recite flows. Composable: memorization/MemorizationScreen.kt:97. Helpers: CompactReviewSummaryCard :449, DailyGoalEditorDialog :653, WeakSpotCard :752, PacePlanCard :818, DueReviewCard :886, RecentSessionRow :936, JuzProgressRow :977, SabaqSabqiManzilSection :1021, TierActionCard :1117. Mastery map: memorization/MasteryMapScreen.kt - MasteryMapContent :86, ConsistencyHeatmapCard :298, MasteryLegendPill :423, PageTileCell :450, PageDetailBottomSheet :510. Dialogs: memorization/MemorizationFeatureDialogs.kt - CreatePacePlanDialog :32, CreateSalahPresetDialog :136. ViewModel: MemorizationViewModel.kt.
GlassTopBar title per tab: Today = "Muraja'ah & Progress", Plans = "Adaptive Hifz Plans", Weak = "Mistake & Hesitation Heatmap", Map = "Mastery Map & Heatmap". Back cd hub_back_to_home_cd.
TODAY (LazyColumn, memorization_screen_list):
- CompactReviewSummaryCard (GlassCard daily_goal_shield_card): streak pill ("N days", LocalFireDepartment), memorized and memorizing counts ("N memorized" / "N learning"), "Edit Goal" pill (edit_daily_goal_btn), "Daily Study Goal" with "N / N ayat today" and ExpressiveWavyLinearProgress, HorizontalDivider, streak shield row ("1-Day Streak Shield" plus ready / active / cooldown description, "Use Shield" or "Active" pill, activate_streak_shield_btn).
- "Daily Review Queue" header. Empty: GlassCard EventAvailable icon, "All caught up for today", "Mark ayat as memorizing in the Reader or finish a Recite session to build your spaced-repetition review queue." Otherwise DueReviewCard per item (surah · range, juz · last accuracy, "Recite now" pill with Mic).
- SabaqSabqiManzilSection (ssm_heading "Sabaq · Sabqi · Manzil"): three TierActionCards: Sabaq (New Memorization), Sabqi (Last 7 Days), Manzil (Long-Term Review), each with the next range, "N ayat" / "N due of N ayat", a wavy progress bar, and a Recite button (Sabaq / Sabqi / Manzil). Empty texts: "No active new ayat — start Surah Al-Mulk 1–5", "Newly memorized ayat from the past week appear here", "Established memorization rotates here automatically".
PLANS: "Adaptive Hifz Plans" header plus "New Plan" pill (add_pace_plan_btn). Empty GlassCard: "Create a gentle, no-guilt Khatam or Surah pace plan. Missed days automatically redistribute without stress." Otherwise PacePlanCard per plan (name, "Today: N ayat · N days left · N/N memorized", delete orb, wavy progress, "Recite Today's N Ayat" pill).
WEAK: "Mistake & Hesitation Heatmap" header, WeakSpotCard per weak spot ("Fix Weak Spots" / "Drill" pill). Empty: GlassCard with the "All caught up" subtitle text. Then "Recent Sessions" header and RecentSessionRow cards ("No recitation sessions yet." when empty). Then "Progress by Juz" header and JuzProgressRow cards ("N / N memorized", wavy progress).
MAP: MasteryMapContent. Loading: ExpressiveLoadingBox "Loading Quran text…" while tiles are empty. LazyColumn (mastery_map_list): ConsistencyHeatmapCard "16-Week Consistency Heatmap" (cells, "N active days · N sessions · N min", Less / More), header "604-Page Madani Mastery Grid" with GridView icon and legend pills Solid / Due / Learning with counts, juz filter LazyRow ("All" + "Juz N" pills), then a grid of PageTileCell Surfaces (tag mastery_page_tile_<n>, "!" for due). PageDetailBottomSheet (ModalBottomSheet): title "Page N · Juz N", status icon and text "N / N ayat memorized · N due", "Read Page" (MenuBook) and "Recite Page" (Mic) pills, Close.
Dialogs:
- DailyGoalEditorDialog (AlertDialog): "Customize Daily Goal"; "Measure daily goal by" with unit pills (ayat / pages / minutes); "Daily target" preset pills and an OutlinedTextField; Save (Button) and Cancel (TextButton).
- CreatePacePlanDialog (AlertDialog): "Create Hifz Pace Plan"; FilterChips Juz / Surah (ikhfaFilterChipColors); OutlinedTextFields for number, target days, and name; "Done" Button and "Close" TextButton.
- CreateSalahPresetDialog (AlertDialog): "New Salah Rehearsal Preset", name field, Rak'ah 1 and Rak'ah 2 blocks (Surah, From ayah, To ayah fields); "Done" and "Close".
States: per-tab empty states (due queue, plans, weak spots, recent sessions), map loading, daily-goal and streak-shield states (ready / active / cooldown).
Shared: GlassTopBar, GlassCard, GlassPillButton, GlassPillBadge, GlassInnerOrbButton, ExpressiveWavyLinearProgress, ExpressiveLoadingBox, ikhfaFilterChipColors.
Stock unstyled: Scaffold, AlertDialog (x3), ModalBottomSheet (page detail), FilterChip (plan dialog), OutlinedTextField (dialog fields), Button and TextButton (dialogs), HorizontalDivider, Surface (page tiles).
Test tags: memorization_screen_list, daily_goal_shield_card, edit_daily_goal_btn, activate_streak_shield_btn, due_review_<surah>_<ayah>, add_pace_plan_btn, sabaq_sabqi_manzil_section, ssm_sabaq_btn, ssm_sabqi_btn, ssm_manzil_btn, consistency_heatmap_card, mastery_map_list, mastery_page_tile_<n>, mastery_sheet_read_btn, mastery_sheet_recite_btn.

6. PRACTICE HUB (Recite / Commute / Salah tabs)
Entry: Home "Practice & Recite", hub dock. Composable: practice/PracticeHubScreen.kt:88. Helpers: QuickLaunchRow :615, PracticeSalahPresetCard :673, PracticeSurahPickerSheet :736 (ModalBottomSheet), practiceHideModeName :835. Reuses CreateSalahPresetDialog (memorization section 5).
Top to bottom:
- GlassTopBar "Practice & Recite", back cd hub_back_to_home_cd.
- RECITE_STUDIO / COMMUTE_MODE (practice_hub_list):
  - Hero GlassCard: accent-tinted; Surface icon (Mic, or Headphones for commute); title "Live Recite Studio" or "Eyes-Closed Commute Mode"; description; FlowRow badges "Active hide mode: <mode>" and "Whisper Hints ON/OFF".
  - Surah and range card: "Selected Surah" label; Surface button (practice_pick_surah_btn) with the chosen surah and "Change" pill; "Ayah Range" label with pills "Full Surah", "Ayat 1–10", "Custom" (Custom shows From / To OutlinedTextFields with OutlinedTextFieldDefaults colors); primary CTA pill "Start Recite Studio" (Mic) or "Start Commute Mode" (Headphones).
  - "Quick Picks" header and QuickLaunchRow cards: due review ("Due Review", Schedule icon), last read ("Last Read", Bookmark icon), and one surah suggestion (AutoAwesome icon).
- SALAH_PREP:
  - Hero GlassCard "Salah Prep Rehearsal" and its description.
  - "Salah Rehearsal Presets" header plus "New Preset" pill (add_salah_preset_btn). Empty: GlassCard text "Pair Rak'ah 1 and Rak'ah 2 passages (e.g., Fajr or Tahajjud) to rehearse them back-to-back before prayer." with the add pill. Otherwise PracticeSalahPresetCard per preset (name, delete orb, "R1 · Surah a–b" and "R2 · Surah c–d" lines, which are hard-coded English, not strings; start buttons).
- PracticeSurahPickerSheet (ModalBottomSheet): title "Choose Surah", GlassSearchBar "Search Surah name or number…", LazyColumn of Surface rows (selected row uses active fill).
States: empty salah presets, no surah selected (Selected Surah placeholder), custom range inputs.
Shared: GlassTopBar, GlassCard, GlassPillButton, GlassPillBadge, GlassInnerOrbButton, GlassSearchBar, FlowRow.
Stock unstyled: Scaffold, OutlinedTextField (custom range), ModalBottomSheet (picker), Surface.
Test tags: practice_hub_list, practice_pick_surah_btn, practice_range_full, practice_range_first_ten, practice_range_custom, practice_custom_from_input, practice_custom_to_input, practice_start_recite_btn, practice_start_commute_btn, practice_quick_due_card, practice_quick_last_read_card, practice_quick_surah_<n>, add_salah_preset_btn.

7. RECITE STUDIO
Entry: Practice (Start Recite Studio / quick picks), Home "Start review", Memorization (Recite Today / Recite Page / Due review / Sabaq-Sabqi-Manzil), Search (Recite), Reader toolbar (Recite), Hadith detail (not route). Composable: recite/ReciteScreen.kt:137. Helpers: SmartFadeLevelBar :711, ReciteWordToken :752, HideModeSelectorRow :937, RecognitionErrorBanner :970, ReciteControlBar :1032, AyahRangePickerDialog :1137. ViewModel: ReciteViewModel.kt. Summary: recite/SessionSummaryView.kt (section 8).
Top to bottom:
- GlassTopBar: title "Recite · <surah>", subtitle "Ayat a–b", back cd cd_back. Header orbs: hands-free whisper (Headphones, recite_hands_free_btn), range (Tune, recite_range_button), reset (Replay, recite_reset_button).
- Error (recite_load_error): text "Could not load Quran data. Please try again." and Retry pill. Loading: CircularProgressIndicator.
- Word list (LazyColumn recite_word_list):
  - HideModeSelectorRow: LazyRow pills for Show all / Hide upcoming / Hide ayah / First letter / Smart Fade / Transitions (hide_mode_<key> tags; Check on selected).
  - If Smart Fade: SmartFadeLevelBar GlassCard "Smart Fade · Level N/5 (N fragile words kept visible)" with level pills.
  - If hands-free whisper on: GlassCard "Hands-Free Whisper ON: pauses longer than Ns will play a short reciter prompt."
  - If hide mode is not Show all: peek hint banner ("Tap any hidden word to peek (counts as a hint)", or the transition drill hint).
  - Gemini fallback banner (recite_gemini_fallback_banner) "Gemini Cloud limit reached — switched automatically to On-Device speech recognition for this session." with a dismiss orb.
  - RecognitionErrorBanner if mic denied or recognition error (messages: "Microphone permission is needed to follow your recitation aloud." / "No microphone was detected on this device." / "No internet connection…" / "Recognition timed out…" / "Could not transcribe audio…", plus "Allow microphone" pill).
  - Word tokens: ReciteWordToken Surfaces (recite_word_<idx>), hidden as pills, underline or ghost style, or first letter (hidden_word_<idx>, hint "Tap to peek hidden word"), with status icons Check / SkipNext / Close and labels Correct / Skipped / Wrong / Pending.
- ReciteControlBar (OpticalGlassSurface, not in the Session Summary): status text ("Tap Start and recite aloud" / "Listening… recite clearly" / "Matching recitation…"), progress "N / N words · Hints: N", LinearProgressIndicator, Start/Stop pill (recite_start_stop_button, Mic/Stop), Finish pill (recite_finish_button). Hidden while loading, finishing or in summary.
- AyahRangePickerDialog (AlertDialog): "Change range": preset pills (Full Surah (1–N), Ayat 1–10, range_preset_full_surah), From / To OutlinedTextFields, Done and Close pills.
- FootnoteBottomSheet and AboutTranslationSheet can open from a tap (section 11).
States: loading spinner, error with retry, mic permission denied, recognition error, gemini fallback, Smart Fade levels, transition drill, summary (replaces the screen).
Shared: GlassTopBar, GlassCard, GlassPillButton, GlassPillBadge, GlassInnerOrbButton, GlassHeaderOrbButton, OpticalGlassSurface, FlowRow, FootnoteBottomSheet, AboutTranslationSheet.
Stock unstyled: Scaffold, CircularProgressIndicator (loading), LinearProgressIndicator (control bar), AlertDialog (range picker), OutlinedTextField, Surface (word tokens).

8. SESSION SUMMARY (inside Recite)
Entry: when the recite session finishes (uiState.showSummary). Composable: recite/SessionSummaryView.kt:132. Helpers: MetricCard :435, StatusCountPill :475, MistakeAyahCard :508.
Top to bottom (LazyColumn session_summary_list):
- Header "Session Summary", "<surah> · Ayat a–b".
- "Tasmi' Report" share pill (summary_share_tasmi_btn), with a plain-text share intent: "Share Tasmi' Report".
- Metric cards: Accuracy (percent), Duration (Timer icon), Hints (Lightbulb icon).
- Count chips (FlowRow): "Correct: N" (CheckCircle), "Skipped: N" (SkipNext), "Wrong: N" (Close), "N hesitations" (HourglassTop, if any).
- "Continue ayat a–b" pill (summary_continue_remaining_btn) if more ayat remain.
- "Next Smart Fade Pass (Level N)" pill (summary_next_fade_btn) if Smart Fade is below max.
- HorizontalDivider and "Mistakes to Review" header. Empty GlassCard: "No mistakes recorded in this session." Otherwise MistakeAyahCard per ayah (mistake_ayah_card_<n>, the "surah:ayah · Ayah N" line, "Jump to ayah" pill (jump_to_ayah_<n>), word chips for Wrong / Skipped, optional translation block).
- Actions: "Practice again" pill (Replay, summary_practice_again_btn) and "Back to reader" pill (summary_back_to_reader_btn).
States: no mistakes, has mistakes.
Shared: GlassCard, GlassPillButton, GlassPillBadge, FlowRow, AyahTranslationBlock.
Stock unstyled: HorizontalDivider, Surface (status chips).

9. COMMUTE (Eyes-Closed Commute)
Entry: Practice Commute tab / quick pick, Reader toolbar "Commute". Composable: recite/CommuteMurajaahScreen.kt:114, CommuteDockOrb :626. Uses ReciteViewModel and the accelerometer (shake-to-peek).
Top to bottom (dark OLED page, root tag commute_murajaah_root):
- Top OpticalGlassSurface row: back orb (cd_navigate_back), title "Eyes-Closed Commute", shake toggle orb (Vibration, cd commute_toggle_shake), whisper orb (RecordVoiceOver), reset orb (Refresh).
- Giant peek zone (commute_peek_zone, OpticalGlassSurface): hint "Tap here or shake phone to whisper next word" (or "Tap here to peek & whisper next word" when shake is off), last peeked word with a Visibility icon.
- Mic orb (commute_mic_orb): ExpressiveWavyCircularProgress ring while reciting, Mic / Stop icon, label "Start" or "Listening…". Permission denied or recognition error banner (commute_error_banner, same messages, "Allow microphone" Surface button).
- Progress caption "Ayah N · N / N words" or the completion caption "Passage complete — MashaAllah!", plus a "Practice again" Surface pill (commute_practice_again_btn, Refresh icon).
States: shake on/off, mic denied, recognition error, passage complete.
Shared: OpticalGlassSurface, ExpressiveWavyCircularProgress, CommuteDockOrb (private).
Stock unstyled: Surface (the custom colour overrides are hard-coded, not from the theme); no stock indicator.
Hard-coded colours in this file: 13 Color(0x...) literals (e.g. Color(0xFF455A64), Color(0xFFD9534F), Color(0xFFF2B8B5), Color(0xFF9CC3CE)).
Test tags: commute_murajaah_root, commute_peek_zone, commute_mic_orb, commute_error_banner, commute_practice_again_btn.

10. READER (Mushaf and Ayah-by-ayah)
Entry: Surah list row, Home resume, Search Read, Memorization Read Page, Summary "Back to reader", next/prev surah (popUpTo replace). Composable: reader/ReaderScreen.kt:257. Helpers: ReaderListenBar :216, FloatingReaderGlassHeader :1070, SurahOpeningHeader :1264, AyahReaderItem :1493, AyahStudyActionChip :1873, SurahFooterNavigation :1921, ReaderActionBar :1985, DockActionItem :2077, MushafAyahTranslationSheet :2114. Mushaf: reader/MushafPageView.kt (MushafPageView :148, pagers :247/:377, single-page screen :638, printed page panel :768, editorial ribbon :1394, loading placeholder :1553, jump dialog :1571, layout pill :1613), reader/MushafLineAndPopover.kt (justified line layout :131, justified line :197, ayah action popover :468), reader/MushafArtwork.kt (printed paper, borders, surah banner :484/:545, ornaments - drawing code, not itemized). ViewModel: ReaderViewModel.kt.
Ayah-by-ayah mode (LazyColumn reader_ayah_list), top to bottom:
- FloatingReaderGlassHeader (collapsible): expanded ReaderGlassBar (reader_expanded_header_pill) with back (reader_back_button), title (surah name), subtitle "N · Meccan/Medinan · N ayat" or the mushaf page line "Page N · Juz N · Hizb N", toggle mushaf view orb (reader_toggle_mushaf_btn, cd "Toggle 604-page Mushaf view"), saved-bookmarks orb (reader_bookmarks_btn), appearance orb (appearance_button, FormatSize icon, cd "Reading display settings"), settings orb (reader_settings_btn). Collapsed: pill reader_collapsed_header_pill (KeyboardArrowDown, "Show reader controls").
- SurahOpeningHeader: Surface with the surah name and metadata; "Mark surah" Surface (header_mark_surah_btn, CheckCircle) opening a DropdownMenu with "Memorizing" (mark_surah_memorizing_item), "Memorized" (mark_surah_memorized_item), "Not started" (mark_surah_not_started_item); "Download audio" Surface (header_download_audio_btn, CloudDownload) showing "N/N cached offline" or "Downloading N/N…"; bismillah line if present.
- Per ayah AyahReaderItem (ayah_item_<n>): juz badge "Juz N", sajdah badge "۩ Sajdah" (if sajdah), "· Bookmarked" label, memorization status Surface (memorization_ayah_<n>; icon and label "Memorized" / "Memorizing" / "Not started", cd "Change memorization status for ayah N"), play orb (play_ayah_<n>), bookmark orb (bookmark_ayah_<n>, cd Bookmark / Remove bookmark), Arabic text (MushafJustifiedTextLine or the ayah text with the chosen font), latin transliteration (latin_ayah_<n>, if enabled), translation block (AyahTranslationBlock, when translation on), personal note card (Surface, StickyNote2, "Hifz Mnemonic" or "Tadabbur Reflection"), study chips: "Tafsir" (tafsir_ayah_<n>, MenuBook), "Voice" (voice_compare_ayah_<n>, GraphicEq), "Note" (note_ayah_<n>, EditNote or StickyNote2), "N similar" mutashabihat pill (mutashabihat_pill_<n>, CompareArrows, if any similar).
- Footnotes: FootnoteBottomSheet opens from footnote buttons (footnote_btn_<ayah>_<n>). Surah translation footer card (surah_translation_footer_card, "About this translation" and "Report an issue" buttons).
- SurahFooterNavigation: "Previous" OutlinedButton (prev_surah_button) and "Next" Button (next_surah_button).
Mushaf mode:
- MushafPageView pagers (mushaf_horizontal_pager), two-page spread (mushaf_two_page_spread, label "Pages a–b"), 15-line container (mushaf_15line_container) or flow page list (mushaf_page_list). Loading placeholder: CircularProgressIndicator.
- Top editorial ribbon: jump-to-page pill (mushaf_jump_page_btn, "Jump", UnfoldMore icon, MushafJumpPageDialog AlertDialog "Jump to Mushaf Page (1–604)" with OutlinedTextField, Done and Close), sajdah badge (mushaf_sajdah_badge), recall toggle (mushaf_recall_toggle_btn, Visibility icons, "Recall"), layout segmented pill (mushaf_style_15line "15-Line" / mushaf_style_flow "Flow").
- Anchor toggles (ExpressiveConnectedToggleGroup): Read / Anchors / Recall (mushaf_anchor_read, _highlight, _recall), helper hint (mushaf_anchor_helper_hint), per-mode text.
- Printed page: juz header, surah banner (PrintedSurahHeaderBanner), justified lines of words (word tokens with peek), popover on ayah tap (mushaf_ayah_floating_bar, mushaf_popover_bookmark / _note / _share / _translate / _play).
- Mushaf ayah translation sheet (ModalBottomSheet): title "<surah> · Ayah N", latin block, translation or "Translation is turned off. Enable a translation in Display Settings to read it here.", buttons "Inspect Word" (mushaf_sheet_inspect_word_btn), "Open Tafsir" (mushaf_sheet_tafsir_btn), play orb (mushaf_sheet_play_btn), spinner while loading.
Overlays and sheets from the reader (non-exhaustive): ListenPlayerBar (section 12), TafsirBottomSheet, VoiceCompareSheet, AyahNoteSheet, WordInspectorSheet, MutashabihatComparisonSheet, SavedBookmarksSheet, FootnoteBottomSheet, AboutTranslationSheet, DisplaySettingsSheet (section 14).
Reader toolbar (ReaderActionBar, testTag reader_floating_toolbar): in Mushaf mode, a previous-page icon orb (mushaf_next_page_btn is the next-page button, mushaf_prev_page_btn the previous), Listen (toolbar_listen_btn, PlayArrow), Recite (toolbar_recite_btn, Mic), Commute (toolbar_commute_btn, Headphones).
Snackbar (SnackbarHost): bookmark saved / removed messages.
States: loading (ExpressiveLoadingBox "Loading Quran text…" or the Mushaf placeholder), error with "reader_retry_button" Retry Button ("Could not load Quran data. Please try again."), offline audio error (in the listen bar), the audio-cached counts, layout-switch, recall mode, no translation.
Shared: ReaderGlassBar, OpticalGlassSurface, GlassPillButton, GlassPillBadge, MushafAyahActionPopover, JustifiedMushafLineLayout, PrintedSurahHeaderBanner, AyahTranslationBlock, AyahLatinTransliterationBlock, SurahTranslationFooterCard, FootnoteBottomSheet, AboutTranslationSheet, ExpressiveConnectedToggleGroup, ExpressiveLoadingBox, PaperGrainBackground.
Stock unstyled: Scaffold, SnackbarHost + SnackbarDuration (snackbars), DropdownMenu + DropdownMenuItem (mark-surah menu), IconButton (header and popover icons), Button (Next surah), OutlinedButton (Previous surah), ModalBottomSheet (translation sheet), AlertDialog (jump page), OutlinedTextField (jump), TextButton, CircularProgressIndicator (loading and sheet), HorizontalDivider, Surface.

11. TRANSLATION AND FOOTNOTE SHEETS
In components/TranslationComponents.kt: AyahLatinTransliterationBlock :72, AyahTranslationBlock :104 (footnote and translation buttons; "Report an issue" and "About this translation"), SurahTranslationFooterCard :332, FootnoteBottomSheet :474 (ModalBottomSheet, title "Footnotes · Ayah N" or "Footnote N", TextButton Close, Source line), AboutTranslationSheet :574 (ModalBottomSheet, "About This Translation", publisher/version/updated lines, Close). Also used from Settings and Recite.

12. LISTEN PLAYER BAR (audio)
Entry: Reader Listen (toolbar), Surah list mini player (separate, section 1). Composable: reader/ListenPlayerBar.kt:96 (in ReaderGlassBar :87), PlayerDisc :457, PlayerChip :510. Also ReaderListenBar at ReaderScreen.kt:216.
Top to bottom: ReaderGlassBar (listen_player_bar): "now playing" line ("<surah> · Ayah N", from audio_now_playing), expand handle orb (listen_sheet_handle, cd "Show playback settings" / "Hide playback settings"), stop orb (audio_stop_btn). Controls row: repeat chip (audio_repeat_chip, "Repeat: …" cd; values ∞ / until stopped / Repeat / count), previous (audio_prev_btn), play/pause (audio_play_pause_btn, spinner while loading, cd "Pause audio" / "Play audio"), next (audio_next_btn), speed chip (audio_speed_chip, "Speed: 1×"). Shadow-pause line "Repeat aloud · N s" with LinearProgressIndicator (if active). Error text "Audio could not be played. Connect to download once for offline use." Expanded settings row: PlayerChip "Loop range" (audio_loop_range_chip), "Pause: <gap>" (audio_pause_gap_chip), range picker (audio_range_picker_chip, Tune icon). Range AlertDialog "Audio Range" with From / To OutlinedTextFields, "Play range" and "Close" pills.
States: loading, error (offline), shadow pause active, expanded settings. In the test the chips and buttons must be at least 48dp.
Stock unstyled: AlertDialog, OutlinedTextField, IconButton (handle, stop), LinearProgressIndicator, CircularProgressIndicator.

13. SAVED BOOKMARKS SHEET
Entry: Surah list bookmarks orb, Reader bookmarks orb. Composable: components/SavedBookmarksSheet.kt:60, SavedBookmarkRow :253. ModalBottomSheet "Saved Bookmarks" with bookmark icon, close TextButton (saved_bookmarks_close_btn). Last-read card (bookmarks_sheet_last_read_card, "Last Read", play icon). LazyColumn (saved_bookmarks_list) of rows "Surah N · Ayah N" (saved_bookmark_item_<s>_<a>, remove_bookmark_<s>_<a> orb). Empty: "No saved bookmarks yet" / "Tap the bookmark icon on any ayah in the Reader or Mushaf to save it here."
Stock unstyled: ModalBottomSheet, TextButton, IconButton.

14. SETTINGS (Style / Recite / Audio / System) and READING DISPLAY SHEET
Entry: Home settings orb; Reader settings gear (reader_settings); dock Settings tabs. Composable: settings/SettingsScreen.kt:104; components settings/SettingsComponents.kt (SettingsCategoryCard :60, SettingsSectionCard :141, SettingsSliderItem :163, HideModeVisualOptionCard :214, ConcealmentStyleVisualCard :428, CompactOptionTile :482, SelectionIndicatorDot :529, SettingsSwitchRow :557, TranslationRadioRow :596); settings/AudioStorageManagerSection.kt:78.
GlassTopBar title per tab: Appearance & Language / Recitation & Hifz / Audio & Offline Storage / Backup, Updates & About. LazyColumn (settings_list).
STYLE:
- SettingsCategoryCard "Mushaf & Reading Defaults" (settings_open_display_sheet_card) with the "Customize" badge (opens DisplaySettingsSheet).
- "Theme & Editorial Palette": System / Light / Dark pills (Check), "Color Palette" with ColorPalettePickerSection (14 palette swatch cards: Deep / Soft categories; Ikhfa Indigo, Obsidian Gold, Cedar Forest, Atlas Navy, Desert Slate, Royal Teal, Rose Quartz, Lavender Mist, Peach Blossom, Jade Pearl, Sakura Cream; Wireframe app preview).
- "App Language": English / Bahasa Indonesia pills.
RECITE:
- "Default Hide Mode" HideModeVisualOptionCard x6 (Show all, Hide upcoming, Hide ayah, First letter, Smart Fade, Transitions).
- "Hidden Word Style": ConcealmentStyleVisualCard x3 (Pill / Underline / Ghost Blur).
- "Recitation & Hide-Mode Studio": "Aligner Strictness" TranslationRadioRows (Lenient / Balanced / Strict; testTag strictness_opt_<key>), "Hesitation Threshold" slider (SettingsSliderItem, Slider), "Mistake Feedback Style" radios (Vibration only / Soft tone / Silent highlight), SettingsSwitch "Auto-scroll to active word" (settings_recite_autoscroll_switch), SettingsSwitch "Hands-Free Audio Whisper" (settings_whisper_switch).
- "Speech Recognition Engine": "Gemini Cloud (Recommended)" and "On-Device Offline (Beta)" radios.
AUDIO:
- AudioStorageManagerSection (in a SettingsSectionCard "Audio & Offline Storage"): "Offline audio stored: …", isolated-folder note, "Download on Wi-Fi only" switch (audio_mgr_wifi_only_switch), active progress card (audio_mgr_active_progress_card; "Waiting for Wi-Fi connection…" / error / "Paused · N/N ayat" / "Downloading · N/N ayat"; LinearProgress wavy; Pause or Resume pill; Cancel pill), "Offline Downloads · <reciter>" with "Whole Quran (114 Surahs)" pill, "Download by Juz" and "Manage by Surah" pills, "Cached: … (N ayat)" usage line, "Reciters (N Verified)" list (radio rows reciter_opt_<id>, clear-cache orb per reciter).
- Dialogs: "Clear Reciter Cache?" confirm (AlertDialog; "Clear Cache" and "Close" pills), "Download Audio by Juz" grid AlertDialog (1-30, audio_mgr_juz_<n>), "Surah Audio · <reciter>" AlertDialog (search field "Search…", list of surahs with cache state and clear orb).
- "Playback speed" CompactOptionTile grid (speed options), "Shadow-Recite Pause Gap" tiles (Off / 0.5× / 1.0× / 1.5×).
SYSTEM:
- "Quran Translation" TranslationRadioRows: "Off (Arabic only)" (translation_opt_off) plus the translation catalogue (translation_opt_<key>), "About this translation" pill (settings_about_translation_btn), "Check for translation updates" pill (settings_check_updates_btn; "Checking QuranEnc.com…"), status text, weekly Wi-Fi note.
- "Daily Review Reminder": switch (daily_reminder_switch), "Remind me at HH:MM every day", reminder time pills, permission-denied red text.
- "Built-In Auto-Update": "Installed version: vX (build N)", description, switches "Auto-check on launch" (settings_auto_update_switch) and "Wi-Fi only for auto-checks" (settings_auto_update_wifi_switch), "Last checked: …", status (checking spinner / up to date / new version / store unavailable / error), "Check for Updates" pill (settings_check_app_update_btn), Download / Install Update / Open Play Store pills (settings_download_update_btn, settings_install_update_btn, settings_open_play_store_btn).
- "Local Backup & Restore": "Export JSON" (settings_export_backup_btn) and "Import JSON" (settings_import_backup_btn) pills, status texts.
- "About Ikhfa & Attributions" pill (settings_about_app_btn) opening AboutDialog.
States: permission denied (reminder), update states, backup states, reciter cache states, downloads paused / waiting for Wi-Fi / failed, empty.
Shared: GlassTopBar, GlassCard, GlassPillButton, GlassPillBadge, GlassInnerOrbButton, SettingsCategoryCard, SettingsSectionCard, SettingsSliderItem, HideModeVisualOptionCard, ConcealmentStyleVisualCard, CompactOptionTile, SettingsSwitchRow, TranslationRadioRow, ColorPalettePickerSection, ExpressiveWavyLinearProgress, AudioStorageManagerSection, AboutTranslationSheet.
Stock unstyled: Scaffold, Switch (daily reminder), RadioButton (reciter list, TranslationRadioRow), Slider (hesitation), AlertDialog (x3 audio dialogs), CircularProgressIndicator (checks and backup), HorizontalDivider, Surface, IconButton.

15. READING DISPLAY SHEET (DisplaySettingsSheet, full-screen Dialog)
Entry: Reader appearance orb, hub dock "Style", Settings "Customize" card, Glass tuner (Home). Composable: components/DisplaySettingsSheet.kt:165 (Dialog, 1657 lines). Helpers: FontAndScriptTabContent :504, MushafEditionPreviewCard :832, LayoutAndSpacingTabContent :1023, AyahNumeralOptionCard :1215, ReadingTabContent :1266, TajweedRuleSelectorAndLegend :1390, TajweedLegendRow :1559, LabeledSliderRow :1596, SheetToggleRow :1630.
Top to bottom:
- Stock TopAppBar (containerColor surfaceContainerLowest): close orb (appearance_nav_close_button), title "Reading Display", Done TextButton (appearance_close_button).
- Sticky live preview Surface (display_sticky_live_preview): Arabic sample, latin sample (display_preview_latin_sample), translation samples (Kemenag / standard).
- 3-tab ExpressiveConnectedToggleGroup: "Font & Script", "Layout", "Reading".
- Tab Font & Script: "Arabic Font Size" with "N sp" value, font_decrease_button (FilledTonalIconButton, Remove), Slider (font_size_slider), font_increase_button (FilledTonalIconButton, Add). "Mushaf Edition" section: carousel (mushaf_edition_carousel) of 5 MushafEditionPreviewCards (Madani 1421, Classic Madani 1405, Shemerly, Indo-Pak Script, Rasm Imla'i Iqro'/Kemenag; each with a Rasm Uthmani / Iqro' / Indo-Pak badge). "Calligraphy Font" override row (custom_font_override_row, "<font> · Auto" or "· Custom", "Use default" TextButton (custom_font_reset_btn)) with an expandable LazyRow font card carousel (font_family_carousel; 6 cards KFGQPC Hafs, Amiri Quran, Scheherazade New, Noto Naskh Arabic, Indo-Pak Nastaliq, Amiri Classic, with check on selected). "Arabic Text Style & Tajweed" section: script style cards (Usmani, Usmani Regular, Indo-Pak, LPMQ, Tajweed; script_style_<key>) and the tajweed rules block (SheetToggleRow "Tajweed Color Coding" with the five rules Ghunnah, Qalqalah, Madd, Ikhfa, Idgham as rows with Switch (tajweed_rule_chip_<rule>), info orb (tajweed_rule_info_<rule>, cd "Rule details for …"), example legend card (tajweed_rule_legend_card) and legend dots).
- Tab Layout: "Reading Surface" presets (4 cards: App Theme / Warm Mushaf Ivory / Aged Parchment / True Black OLED; surface_preset_<key>), "True 15-Line Madinah Mushaf Layout" toggle, "Arabic Line Height" slider, "Word Spacing" slider, "Translation Font Size" slider (LabeledSliderRow), "Ayah Numeral Style" (AyahNumeralOptionCard: "Arabic-Indic ﴿١﴾" and "Western (1)").
- Tab Reading: "Translation" off/on state line, "Latin Transliteration" toggle, "Mutashabihat Alerts" toggle, "Keep Screen On" toggle (SheetToggleRow), "Quran Translation" shortcut card (sheet_translation_settings_shortcut) with "Change surah"-style label (hard-coded reuse of practice_change_surah string).
States: translation off, mushaf edition auto vs custom font, tajweed rule expanded, live preview.
Shared: ExpressiveConnectedToggleGroup, ExpressiveToggleOption, SquircleShape cards, LabeledSliderRow, SheetToggleRow, TajweedRuleSelectorAndLegend, MushafEditionPreviewCard, resolveArabicFontFamily.
Stock unstyled: Dialog (full screen), TopAppBar, TextButton (Done, Use default), FilledTonalIconButton (x2 font steppers), Slider (x2), Switch (rule chips and toggles), HorizontalDivider, IconButton, Surface.
Test tags: appearance_nav_close_button, appearance_close_button, display_sticky_live_preview, display_preview_latin_sample, font_decrease_button, font_size_slider, font_increase_button, mushaf_edition_carousel, script_style_<key>, custom_font_override_row, custom_font_reset_btn, font_family_carousel, font_card_<key>, tajweed_rule_chip_<rule>, tajweed_rule_info_<rule>, tajweed_rule_legend_card, surface_preset_<key>, sheet_translation_settings_shortcut.

16. ONBOARDING (first run only)
Entry: shown instead of the NavHost until onboarding completes. Composable: onboarding/OnboardingScreen.kt:65, OnboardingPageContent :286. HorizontalPager with 3 pages (rememberPagerState pageCount 3).
Top to bottom: Surface background; "Skip" TextButton (onboarding_skip_btn); the pager:
- Page 1 "Quiet space for memorization" (AutoStories icon, body about offline Tanzil text).
- Page 2 "Conceal, recite aloud, reveal" (VisibilityOff icon, two demo Surfaces showing concealed words; body on hide and reveal).
- Page 3 "Microphone access" (mic) with an OutlinedButton "Allow microphone" (onboarding_allow_mic_btn), switching to "Microphone allowed" with a check.
Bottom: primary Button (onboarding_primary_btn) "Next" on pages 1-2 and "Start reading" on page 3. No page indicator was found in the file (I did not confirm one visually).
States: mic granted / not granted.
Stock unstyled: HorizontalPager, TextButton, OutlinedButton, Button, Surface.

17. OVERLAYS
- AboutDialog (components/AboutDialog.kt:25): AlertDialog titled "About Ikhfa", version "Version 1.1 · Standout Edition", description, sections: Quran Text Attribution (Surface with Tanzil body and https://tanzil.net), Quran Translations Attribution (QuranEnc body, source line), Hadith Collection (HadeethEnc body and source URL), Kutubus Sittah (hadithbooks source line), Typography (Amiri Quran body), TextButton "Close" (about_close_button). Stock: AlertDialog, TextButton, HorizontalDivider, Surface.
- AppUpdateBanner (components/AppUpdateBanner.kt:45): Surface (in_app_update_banner) at the bottom, with a Verified or SystemUpdate icon, title and subtitle for states (Update available / Downloading N% / Update ready to install / Installing update…), action: FilledTonalButton "Update" (update_banner_start_btn) or "Install Update" (update_banner_install_btn), dismiss IconButton (update_banner_dismiss_btn, Close); ExpressiveWavyLinearProgress while downloading. Stock: FilledTonalButton, IconButton.
- GlassTunerPanel (components/GlassTunerSheet.kt:49): panel with title "Appearance", close orb (Close, cd appearance_sheet_close_cd), glass look presets "Glass" / "Frosted Glass" (swatch brushes), theme mode pills System / Light / Dark, palette swatches. Only toggled from Home (BentoHomeScreen.kt:137).

=====================================================
PART B. SHARED COMPONENTS (ui/components) - name, file:line, purpose, files referencing it
=====================================================
(files = files containing the identifier, including defining file and imports)
- GlassScreenCanvas - IkhfaGlassChrome.kt:197 - paper/glass canvas giving backdrop and tokens to a screen - 9 files
- GlassTopBar - IkhfaGlassChrome.kt:224 - glass top bar with back icon (default cd "Back"), subtitle, action slot - 9
- GlassHeaderOrbButton - IkhfaGlassChrome.kt:307 - circular glass header icon orb - 4
- GlassInnerOrbButton - IkhfaGlassChrome.kt:367 - smaller glass icon orb (inside cards and bars) - 10
- GlassCard - IkhfaGlassChrome.kt:425 - squircle glass card, default radius 28dp, optional onClick scale - 13
- GlassPillBadge - IkhfaGlassChrome.kt:482 - pill label badge with optional leading icon - 9
- GlassPillButton - IkhfaGlassChrome.kt:542 - pill text/icon button (primary CTA and chips) - 14
- GlassSearchBar - IkhfaGlassChrome.kt:613 - glass search field with clear action - 6
- OpticalGlassSurface - OpticalGlassSurface.kt:392 (plus Modifier.opticalGlassBackdropSource :182, OpticalGlassPreset.defaultSpec :82) - AGSL RuntimeShader optical glass with haze backdrop - 9
- PaperGrainBackground - PaperGrainBackground.kt:104 - paper grain canvas background - 4
- SquircleShape - SquircleShape.kt:21 - squircle Shape class (default corner 28dp) used for most cards - 25
- FloatingLiquidGlassBottomDock - ContextualDock.kt:87 - floating bottom contextual dock (pill, RoundedCornerShape 999dp) - 2
- ContextualNavigationRail - ContextualDock.kt:208 - NavigationRail variant for width >= 600dp - 2
- FloatingLiquidGlassSearchPill - ContextualDock.kt:265 - bottom search pill (Home and hubs) - 3
- FilterRowPill / FilterPillText - FilterChips.kt:37 / :73 - filter pill (Juz, Search filters button) - 2
- RemovableFilterChip - FilterChips.kt:83 - chip with close and cd "Remove filter: %1$s" - 3
- ExpressiveConnectedToggleGroup + ExpressiveToggleOption - ExpressiveComponents.kt:54 - connected ToggleButton group (segmented-style) with radio semantics - 9
- ExpressiveLoadingBox - ExpressiveComponents.kt:117 - ContainedLoadingIndicator with caption - 9
- ExpressiveWavyLinearProgress - ExpressiveComponents.kt:145 - LinearWavyProgressIndicator wrapper - 6
- ExpressiveWavyCircularProgress - ExpressiveComponents.kt:170 - CircularWavyProgressIndicator wrapper - 2
- ikhfaFilterChipColors - ExpressiveComponents.kt:201 - SelectableChipColors for FilterChip - 2
- AyahLatinTransliterationBlock / AyahTranslationBlock - TranslationComponents.kt:72 / :104 - ayah latin and translation text with footnote and about buttons - 3
- SurahTranslationFooterCard - TranslationComponents.kt:332 - surah translation attribution card - 2
- FootnoteBottomSheet - TranslationComponents.kt:474 - footnotes sheet - 3
- AboutTranslationSheet - TranslationComponents.kt:574 - about translation sheet - 4
- SavedBookmarksSheet - components/SavedBookmarksSheet.kt:60 - saved bookmarks sheet - 3
- TafsirBottomSheet - TafsirBottomSheet.kt:59 - tafsir sheet with Ibn Kathir / Kemenag / Saadi source toggle - 2
- AyahNoteSheet - AyahNoteSheet.kt:63 - personal note sheet - 2
- VoiceCompareSheet - VoiceCompareSheet.kt:94 - A/B recording sheet plus tajweed coach panel - 2
- WordInspectorSheet / MutashabihatComparisonSheet - WordAndMutashabihatSheets.kt:75 / :369 - word detail and similar-verse diff sheets - 2 each
- GlassTunerPanel - GlassTunerSheet.kt:49 - appearance panel (Home only) - 2
- DisplaySettingsSheet - DisplaySettingsSheet.kt:165 - full-screen reading display dialog - 2
- ColorPalettePickerSection - ColorPalettePicker.kt:74 - palette swatches and wireframe preview - 2
- AboutDialog - AboutDialog.kt:25 - about and attributions dialog - 2
- AppUpdateBanner - AppUpdateBanner.kt:45 - in-app update banner - 2
- ListenPlayerBar / ReaderGlassBar - ListenPlayerBar.kt:96 / ReaderGlassBar.kt:87 - listen bar and reader glass bar - 2 / 3
- MushafAyahActionPopover / JustifiedMushafLineLayout - MushafLineAndPopover.kt:468 / :131 - popover and justified line layout (reader/) - 2 / 1
- HadithEntryCard - hadithbooks/HadithBooksComponents.kt:142 - hadith entry card (Books, Search) - 3
- SettingsCategoryCard, SettingsSectionCard, SettingsSliderItem, HideModeVisualOptionCard, ConcealmentStyleVisualCard, CompactOptionTile, SettingsSwitchRow, TranslationRadioRow - settings/SettingsComponents.kt:60,141,163,214,428,482,557,596 - settings building blocks - 2 each
- AudioStorageManagerSection - settings/AudioStorageManagerSection.kt:78 - audio storage block - 2
- SessionSummaryView - recite/SessionSummaryView.kt:132 - session summary - 2
- resolveArabicFontFamily - components/ArabicFormatters.kt:115 - ArabicFontOption to FontFamily - 16
- PrintedSurahHeaderBanner - reader/MushafArtwork.kt:484 (and :545) - printed surah banner - 3
- HadithHifzSheet - hadith/HadithHifzSheet.kt:91 - hadith hide & recite sheet - 2
- TajweedRuleSelectorAndLegend - DisplaySettingsSheet.kt:1390 - tajweed rule toggles and legend - 1
- Other: the Glass tuner state (GlassTunerState.kt:175) and ColorPalettePicker wireframe helpers (WireframeAppPreviewCard, WireBar, WireDot, WirePill).

=====================================================
PART C. TYPOGRAPHY
=====================================================
- Font families: Plus Jakarta Sans (regular, medium, semibold, bold; res/font/plus_jakarta_sans*.ttf) is the UI face. Arabic: Amiri Quran (amiri_quran.ttf), Amiri (amiri.ttf, "Amiri Classic"), KFGQPC Uthmanic Hafs (kfgqpc_uthmanic_hafs.ttf), Scheherazade New, Noto Naskh Arabic, Indo-Pak Nastaliq. Declared in ui/theme/Type.kt (lines 9-50: *FontFamily vals). Arabic is chosen at runtime through resolveArabicFontFamily (components/ArabicFormatters.kt:115) and used via arabicFontFamily ~41 times.
- Type scale: IkhfaTypography in ui/theme/Type.kt (Plus Jakarta Sans for every role):
  - displaySmall 30sp/38, SemiBold, tracking -0.4
  - headlineMedium 24sp/32 SemiBold, tracking -0.25
  - headlineSmall 20sp/28 SemiBold
  - titleLarge 18sp/25 SemiBold
  - titleMedium 16sp/22 SemiBold
  - titleSmall 14sp/20 Medium
  - bodyLarge 16sp/24 Normal
  - bodyMedium 14sp/20 Normal
  - bodySmall 12sp/18 Normal
  - labelLarge 14sp/20 Medium
  - labelMedium 12sp/16 Medium
  - labelSmall 11sp/15 Medium
- displayMedium is not defined in IkhfaTypography, but it is used once in the UI, so it falls back to the Material default (not Plus Jakarta).
- Usage counts of MaterialTheme.typography roles: bodySmall 84, labelSmall 78, titleSmall 58, labelMedium 51, bodyMedium 45, labelLarge 39, titleMedium 37, bodyLarge 37, titleLarge 14, headlineSmall 3, headlineMedium 3, displaySmall 1, displayMedium 1.
- Raw .sp literals appear only about 150 times, mostly for Arabic sizes (e.g. 20sp x8, 14sp x8, 22sp x6, 12sp x6, 11sp x6, 24sp x5).
- Theme wrapper: MaterialExpressiveTheme (ui/theme/Theme.kt:43) with typography = IkhfaTypography, motionScheme = MotionScheme.expressive().

=====================================================
PART D. SHAPE AND SPACING TOKENS
=====================================================
- Shapes (ui/theme/Theme.kt:16-22, IkhfaShapes): extraSmall 8dp, small 14dp, medium 20dp, large 26dp, extraLarge 34dp. Used via MaterialTheme.shapes: extraSmall 5, small 15, medium 16, large 12, extraLarge 0.
- Spacing: there is NO spacing token object (no Spacing/Dimens). All spacing is literal dp. Most common literal dp values: 8dp (235), 16dp (158), 12dp (146), 6dp (144), 10dp (135), 4dp (112), 14dp (94), 20dp (88), 18dp (65), 24dp (50), 28dp (47), 48dp (33, touch targets), 22dp (26), 26dp (24), 40dp (14). Hairlines/borders: 1dp (72), 2dp (70), 0.75dp (34), 0.9dp (23).
- Hard-coded corner radii, RoundedCornerShape(...) counts: 999dp x32 (pills), 4dp x10, 8dp x4, 10dp x4, 24dp x3, 14dp x3, 6dp x2, 20dp x2, 16dp x2, 12dp x2, and one each for 34, 3, 26, 2, 11, plus HomeCardCorner (28dp, BentoHomeScreen.kt:90).
- cornerRadius arguments on GlassCard and friends: 26dp x21, 24dp x11, 28dp x9 (plus 2 default parameters at 28dp), 22dp x7, 30dp x4, 20dp x4, 32dp x2, 78dp x1, 0dp x1.
- SquircleShape(...) literals: 28dp x24, 14dp x9, 20dp x6, 18dp x6, 22dp x4, 16dp x4, 30dp x2, 26dp x1, 24dp x1 (default 28dp at SquircleShape.kt:22).
- CircleShape x63.
- Colours: 508 colorScheme references. Raw Color(0x...) literals outside theme: 149 (MushafArtwork.kt 66, PaperGrainBackground.kt 25, DisplaySettingsSheet.kt 16, CommuteMurajaahScreen.kt 13, GlassTunerSheet.kt 9, OpticalGlassSurface.kt 7, IkhfaGlassChrome.kt 5, MushafLineAndPopover.kt 3, GlassTunerState.kt 2, ContextualDock.kt 2, ListenPlayerBar.kt 1). Theme colours live in ui/theme/Color.kt (light/dark tokens, tajweed colours, recitation status colours) and Palettes603010.kt (14 palettes); ReadingSurfaceColors.kt holds reading surfaces.

=====================================================
PART E. ICONS (Material icon sets; ~299 Icons.* references across 35 files)
=====================================================
Most used (usage counts):
- Filled.Check 21
- Filled.Mic 15
- Filled.Close 11 (plus Rounded.Close 3)
- Filled.PlayArrow 9
- Outlined.DeleteOutline 7
- Filled.Bookmark 7 (plus BookmarkBorder: Outlined 5, Filled 2)
- Outlined.Info 6
- Filled.Headphones 6 (plus Outlined.Headphones 4)
- Filled.CheckCircle 6
- Filled.Stop 5
- Filled.SkipNext 5
- AutoMirrored.Filled.ArrowForward 5
- Outlined.MenuBook 4 (plus Filled.MenuBook 3)
- Outlined.CloudDownload 4
- Outlined.AutoStories 4 (plus Filled.AutoStories 2)
- Filled.Repeat 4
- Filled.Add 4
- AutoMirrored.Rounded.ArrowBack 4 (plus AutoMirrored.Filled.ArrowBack 3)
- Rounded.Tune 3 (plus Outlined.Tune 3, Filled.Tune 2)
- Outlined.VisibilityOff 3
- Outlined.Pending 3
- Outlined.Palette 3 (plus Filled.Palette 2)
- Outlined.ErrorOutline 3
- Filled.StickyNote2 3
- Filled.Refresh 3
- Filled.RecordVoiceOver 3
- Filled.Pause 3
- Filled.KeyboardArrowDown 3
- Lower counts: Outlined.Verified, SystemUpdate, Share, Replay, RadioButtonUnchecked, Lightbulb, HourglassTop, Flag, Download, CompareArrows, CloudDone, WarningAmber, SkipPrevious, RepeatOne, GraphicEq, GridView, CalendarMonth, AutoAwesome (filled and outlined), KeyboardArrowUp, Rounded.Search 2.
- Icon-related: Icon(...) calls 135 across 35 files; Text(...) 547 across 39 files.

=====================================================
PART F. TEST TAGS REFERENCED BY TESTS (must keep)
=====================================================
Test files: app/src/test/java/com/example/ui/{search/UnifiedSearchScreenTest.kt, hadithbooks/HadithBooksScreenTest.kt, reader/ReaderLayoutSwitchTest.kt, reader/ListenPlayerBarTest.kt, BentoNavigationAndSearchTest.kt}. app/src/androidTest contains only ExampleInstrumentedTest.kt (no tags).
Grouped by screen:
- Unified search (UnifiedSearchScreenTest): search_scope_all, search_scope_quran, search_scope_hadith, search_scope_notes, search_filter_button, search_active_juz, search_active_grade, search_facets_row, search_facet_juz, search_facet_sahih, search_facet_grade_any, search_clear_filters_btn, search_filter_show, search_filter_sheet.
  - Also asserted content descriptions: search_filter_button "Filters" / "Filters, N active"; search_active_juz "Remove filter: Juz 30"; search_filter_show text "Show results".
- Six Books (HadithBooksScreenTest): hadithbook_download_bukhari, hadithbooks_confirm, hadithbooks_search_input, hadithbook_hit_bukhari_1, hadithbook_remove_bukhari, hadithbooks_detail, hadithbooks_missing_translation, hadithbooks_translation, hadithbooks_back_btn.
- Hadith dock (BentoNavigationAndSearchTest and HadithBooksScreenTest, data-level, not UI nodes): dock_hadith_library, dock_hadith_books, dock_hadith_saved, dock_hadith_topics. BentoNavigationAndSearchTest also asserts testTags are unique across hub destinations and that dock_* names exist in strings.xml.
- Reader (ReaderLayoutSwitchTest): reader_collapsed_header_pill, reader_toggle_mushaf_btn, mushaf_next_page_btn, reader_ayah_list, ayah_item_<ayah>.
- Listen bar (ListenPlayerBarTest): audio_repeat_chip, audio_prev_btn, audio_play_pause_btn, audio_next_btn, audio_speed_chip, listen_sheet_handle, audio_stop_btn, audio_loop_range_chip, audio_pause_gap_chip, audio_range_picker_chip.
  - Asserted content descriptions: audio_repeat_chip "Repeat: 1×"; audio_speed_chip "Speed: 1×"; audio_play_pause_btn "Pause audio". Also asserted minimum size 48dp x 48dp on the controls, and loop/pause chips must not exist when not expanded.
- Total: 42 distinct tags used by tests (14 search, 9 books, 4 dock data, 5 reader, 10 listen). Main code has about 424 testTag references across ui/; the rest are not required by tests.

=====================================================
PART G. STRINGS AND HARD-CODED TEXT (for the redesign)
=====================================================
- Hard-coded English in UI code (not in strings.xml): Tafsir source names "Ibn Kathir", "Kemenag", "السعدي" (TafsirBottomSheet.kt:163-165); "HadeethEnc.com" (HadithScreen.kt:1045); practice salah preset lines "R1 · …" and "R2 · …" (PracticeHubScreen.kt:718, 724); default GlassTopBar content description "Back" (IkhfaGlassChrome.kt:232); default "Surah $it" lookup (WordAndMutashabihatSheets.kt:81); "Surah N" fallbacks in Memorization and Reader.
- Hard-coded colours on the Commute screen and in the Mushaf and popover (see PART D).

=====================================================
ITEMS I COULD NOT CONFIRM
=====================================================
- Visual rendering, z-order and exact placement of the floating dock, search pill, update banner, glass tuner and Commute OLED layout (read from code only).
- Whether an onboarding page indicator exists (none found by grep).
- Mushaf drawing details in MushafArtwork.kt (names only).
- Counts for stock components are grep counts of call sites and may miss aliases or fully qualified names.