# Task 2 Verification — Quran List, Saved Ayat, Listen Player & Ayah Sheets

Line-by-line check against `docs/rooms/FEATURES.md` sections 1, 11, 12, 13 and the ayah sheets.

## Section 1 — Quran Hub / Surah List (`ui/surahlist/SurahListScreen.kt`, `SurahListViewModel.kt`, `ui/shell/QuranRoutes.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Normal top bar title ("Quran" / "Al-Qur'an") & back to Home | `RoomScaffold(Room.QURAN)` header (`onBack = onNavigateBack`) |
| Last-read status line & resume action (replaces old dock "Resume") | `RoomScaffold` `status = "Last read <Surah> <s:a>"` with `onStatusClick = onResumeReading` (`room_status`) |
| Header art | `RoomArt(Room.QURAN)` in `RoomScaffold` `art` slot (hidden in search & queue modes) |
| Saved bookmarks action (`surah_list_bookmarks_btn`) | `RoomIconButton(RoomIcons.Save / SaveFilled)` in header `actions`, opens `SavedBookmarksSheet` |
| Search surahs (`search_surah_input`) | `RoomIconButton(RoomIcons.Search, quran_search_btn)` opens `RoomTextField` in `RoomScaffold.titleContent` with keyboard focus; back closes search first and clears query |
| Overflow dock actions ("Listen queue" & "Reading display") | `RoomMenu` (`quran_more_menu_btn`) with `quran_menu_queue` (`onToggleQueue`) and `quran_menu_display` (`onOpenDisplay`) |
| Juz filter chips -> 30-bar Juz strip (`juz_strip`) | `JuzStrip` in `RoomScaffold.signature`; bidirectional sync with `LazyColumn` (`surahIndexForJuz` / `juzForSurahIndex`) with no feedback loop; hidden while search query is non-blank |
| Memorized share per juz & per surah | Derived once per `MemorizationRepository.allEntities` change off-main-thread (`Dispatchers.Default`) in `SurahListViewModel` via `juzStrengths` + `surahMemorizationProgress`; drives `JuzStrip`, `GemNumber` state, and 3dp row hairline fill |
| Surah row (`surah_item_<n>`) | `RoomRow` (no card): `GemNumber`, 18sp bold name, `"<Meaning>, <N> ayat"` (+ mid-juz start ayah when pinned from strip + `"Playing"` when playing), RTL Arabic name (`locale ar`), 3dp primary hairline fill, full spoken label including Meccan/Medinan & gem state |
| Queue-select mode (`queue_selection_action_bar`, `queue_select_clear_btn`, `queue_select_cancel_btn`, `queue_select_loop_toggle`, `play_selected_surahs_btn`) | Header switches to `"Select Surahs"` / `"N selected"` + Clear button + selection hint in `signature`; rows show ordered `GemNumber(1..N)` + checkbox state; `QueueSelectionBottomBar` in `RoomScaffold.bottomBar`; `BackHandler` exits queue mode |
| Mini player (`surah_list_mini_player`, `mini_player_stop`, `mini_player_loop`, `mini_player_prev_surah`, `mini_player_play_pause`, `mini_player_next_surah`) | Floating glass card in `RoomScaffold` (one row in a window shorter than 480dp or from 1.3x text; when it is also narrower than 560dp, `mini_player_expand` opens the other controls) with `RoomProgress`, surah/queue index/reciter info (tappable to open Reader), and >= 48dp controls (`RoomPlayButton` 64dp + `RoomIconButton` 48dp) |
| Loading state | `RoomLoading` inside `RoomScaffold` (header stays visible, delayed 300ms) |
| Error + retry (`retry_load_button`) | `SurahListErrorState` with `RoomMark` + `RoomButton(retry_load_button)` |
| Empty search state | `RoomEmpty` with clear-search action |

## Section 11 — Translation & Footnote Sheets (`ui/components/TranslationComponents.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| `AyahLatinTransliterationBlock` | Signature kept; uses `RoomType.Body` italic LTR |
| `AyahTranslationBlock` (unmodified text, superscript links, >=48dp `footnote_btn_<ayah>_<n>`, attribution, optional footer actions) | Signature kept; uses `roomColors()`, >=48dp `Box` footnote buttons, `RoomButtonRow` + `RoomIcons.Info` |
| `formatTranslationAttributionLines` | Unchanged |
| `SurahTranslationFooterCard` (`surah_translation_footer_card`, `about_translation_btn_surah`, `report_translation_btn_surah`) | Signature kept; flat lifted `Room` block + `RoomButtonRow` |
| `FootnoteBottomSheet` | Signature kept; rebuilt on `RoomSheet`, highlighted footnote has 2dp accent border + lifted ground |
| `AboutTranslationSheet` | Signature kept; rebuilt on `RoomSheet` |

## Section 12 — Listen Player Bar (`ui/reader/ListenPlayerBar.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Signature & ReaderScreen compatibility | Public signature unchanged; internal contrast constants kept for `ReaderGlassContrastTest` until Task 3 |
| Bar surface & swipe expand/collapse (`listen_player_bar`, `listen_sheet_handle`, `audio_stop_btn`) | Flat Rooms bar (radius 28, respects custom `ReadingSurfaceColors` when passed, otherwise `roomColors()`), 48dp `RoomIcons.ChevronDown` (rotated) & `RoomIcons.Close` |
| 5 main controls (`audio_repeat_chip`, `audio_prev_btn`, `audio_play_pause_btn`, `audio_next_btn`, `audio_speed_chip`) | All >= 48dp (`RoomPlayButton` 64dp for play/pause with `BusyGem` loading state), `RoomIcons`, exact spoken descriptions |
| Shadow-pause countdown | `RoomProgress` + `audio_shadow_pause_active` text |
| Offline error message | `audio_error_offline` in `colors.error` / `playerErrorColor` |
| Expanded settings (`audio_loop_range_chip`, `audio_pause_gap_chip`, `audio_range_picker_chip`) | `AnimatedVisibility` `FlowRow` of >=48dp Rooms chips (absent when collapsed) |
| Range picker (was `AlertDialog`) | Rebuilt as `RoomSheet` ("Form dialogs become sheets") with two `RoomTextField`s and pinned `RoomButton` |

## Section 13 — Saved Bookmarks Sheet (`ui/components/SavedBookmarksSheet.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Sheet container (`saved_bookmarks_sheet`) | `RoomSheet` (`scrollable = false`, title includes count when non-empty, `RoomIconButton(RoomIcons.Close)` at top end) |
| Last-read resume card (`bookmarks_sheet_last_read_card`) | Lifted 20dp row with `RoomIcons.Play` & `RoomIcons.ChevronEnd` |
| Bookmarks list (`saved_bookmarks_list`, `saved_bookmark_item_<s>_<a>`, `remove_bookmark_<s>_<a>`) | `LazyColumn` of `RoomRow`s with `GemNumber`, Arabic name, and 48dp `RoomIconButton(RoomIcons.Delete)` |
| Empty state | `RoomEmpty` with `bookmarks_empty_title` & `bookmarks_empty_desc` |

## Ayah Sheets (`ui/components/`)

| Sheet | Features & States Preserved |
|---|---|
| `AyahNoteSheet.kt` | Rebuilt on `RoomSheet`; Arabic preview (`rememberQuranDrawText` untouched), `RoomChoice` (`note_tag_mnemonic`, `note_tag_tadabbur`), `RoomTextField` (`ayah_note_input`), pinned `RoomButtonRow` with Delete (`ayah_note_delete_btn`) & Save (`ayah_note_save_btn`) |
| `TafsirBottomSheet.kt` | Rebuilt on `RoomSheet`; Arabic anchor untouched, `RoomChoice` (`tafsir_src_en`, `tafsir_src_id`, `tafsir_src_ar`) with localized labels, `RoomLoading`, `RoomError` with retry, RTL/LTR body (`tafsir_body_text`) + attribution |
| `WordAndMutashabihatSheets.kt` | `WordInspectorSheet` & `MutashabihatComparisonSheet` rebuilt on `RoomSheet`; Tajweed word styling untouched, `Gem` rule markers, personal heatmap history, pinned `RoomButtonRow` (Listen + Similar), cross-verse occurrences & diff highlighting (gold 34% wash + bold + underline — never color alone) |
| `VoiceCompareSheet.kt` | Rebuilt on `RoomSheet`; Arabic ayah untouched, live waveform Canvas, pinned Record/Stop `RoomButton` (`voice_compare_record_btn`), `RoomChoice` (`voice_compare_qari_btn`, `voice_compare_user_btn`), `RoomButtonRow` for A/B (`voice_compare_ab_btn`) & AI Tajweed Coach (`voice_compare_tajweed_coach_btn`), `RoomLoading`, error block, and `TajweedCoachFeedbackPanel` (`tajweed_coach_feedback_panel`) |

## Items Not Placed / Notes
- `juz_filter_all` and `juz_filter_chip_<n>` were replaced by `juz_strip` (`JuzStrip`) per `DESIGN.md` ("The juz bars replace the juz chips"); no test referenced those old chip tags (verified against `FEATURES.md` Part F).
- `saved_bookmarks_close_btn` was replaced by `RoomSheet`'s standard Close `RoomIconButton` (`contentDescription = "Close"`); no test referenced `saved_bookmarks_close_btn`.
