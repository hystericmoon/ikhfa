# Checks: 3 — Reader and Mushaf page

Verified line by line against `docs/rooms/FEATURES.md` section 10, `docs/rooms/DESIGN.md`, and `docs/rooms/tasks/3-reader.md`.

## Header (slim QURAN room header)
- **Room tone & shape:** `ReaderRoomHeader` in `ReaderScreen.kt` uses `Room.QURAN` (`rememberRoomTone(Room.QURAN)` + `toneColors`), 32dp bottom corners, edge-to-edge status bar padding, 720dp max width on tablet.
- **Title & short status:** Surah transliteration (or active Mushaf page primary surah) + short 1-line status `"Juz N, page P"` (`R.string.reader_header_status`) so it stays on one line beside the 3 actions at 360dp. At large text (`fontScale >= 1.3f`), `ReaderHeaderBarRow` cleanly drops title + status onto its own line below the icons so names never truncate.
- **Back action:** `RoomIconButton(RoomIcons.Back)` (`reader_back_button`).
- **Three header actions:**
  1. Mushaf / List toggle: `RoomIconButton(RoomIcons.Tafsir, selected = isMushafMode)` (`reader_toggle_mushaf_btn`).
  2. Reading display (`Aa`): `RoomIconButton(RoomIcons.TextSize)` (`appearance_button`).
  3. More menu (`RoomMenu`, `reader_more_menu_btn`): Saved ayat (`reader_bookmarks_btn`) and Settings (`reader_settings_btn`).
- **Collapsing behaviour:** Collapses on scroll down (below top) and returns on scroll up via `NestedScrollConnection` (no per-frame ayah recomposition). Collapsed state shows the 48dp QURAN-toned `reader_collapsed_header_pill` (`RoomIcons.ChevronDown`, `cd_expand_reader_header`); tapping expands the header. Animations respect `rememberReducedMotion()`.

## Surah opening header (`SurahOpeningHeader`)
- Arabic surah name (`AmiriFontFamily`, RTL, `ar` locale), surah transliteration, surah meaning directly under the surah name, and metadata (`number · Meccan/Medinan · N ayat`).
- Compact action row (48dp touch targets):
  - **Mark surah** (`header_mark_surah_btn`) opens `MarkMemorizationSheet` (`RoomSheet`) with `mark_surah_not_started_item`, `mark_surah_memorizing_item`, `mark_surah_memorized_item`.
  - **Download audio** (`header_download_audio_btn`) shows `"N/N cached offline"` or `"Downloading N/N…"` and triggers offline surah download.
- Bismillah text untouched (`QuranScriptFormatter`, `rememberQuranDrawText`, `resolveArabicFontFamily`).

## Ayah-by-ayah list (`reader_ayah_list`, `AyahReaderItem`)
- **Quran text untouched:** Same `FlowRow`, `QuranScriptFormatter.formatDisplayWords`, `buildTajweedAnnotatedString`, `resolveArabicFontFamily`, font size, line height, and word spacing. Inline `GemNumber` at the end of the ayah shows `NOT_STARTED` / `LEARNING` / `KNOWN`.
- **Single-selection & playing lift:**
  - `ReaderViewModel.selectedAyah` (backed by `SavedStateHandle`) initializes to `initialAyah` on open so the target ayah starts lifted.
  - One ayah selected at a time; tapping it again closes it.
  - Playing audio lifts the playing ayah (with an accent outline) without stealing `selectedAyah`.
  - Action row (`ayah_actions_<n>`) is composed only for lifted ayat; list keys are stable (`"${it.surah}:${it.ayah}"`).
- **Word gestures:** Tapping a word in an ayah toggles ayah selection (lifts an unselected ayah, closes a selected one); long-pressing a word opens `WordInspectorSheet` for that exact word. `"Word details"` is also in the More sheet.
- **Lifted ayah card (surfaceContainer / surface chrome, radius 28dp) & 5 actions:**
  - `Play` (`play_ayah_<n>`)
  - `Mark` (`memorization_ayah_<n>`) -> opens 3-state `MarkMemorizationSheet` (`mark_ayah_not_started_item`, `mark_ayah_memorizing_item`, `mark_ayah_memorized_item`)
  - `Save` / `Saved` (`bookmark_ayah_<n>`) -> toggles bookmark with snackbar feedback
  - `Tafsir` (`tafsir_ayah_<n>`) -> opens `TafsirBottomSheet`
  - `More` (`more_ayah_<n>`) -> opens `AyahMoreSheet` (`RoomSheet`) with:
    - `Note` (`note_ayah_<n>`) -> `AyahNoteSheet`
    - `Compare voice` (`voice_compare_ayah_<n>`) -> `VoiceCompareSheet`
    - `Word details` (`word_details_ayah_<n>`) -> `WordInspectorSheet`
    - `N similar` (`mutashabihat_more_ayah_<n>`, shown only when `similarCount > 0`) -> `MutashabihatComparisonSheet`
    - `Copy` (`copy_ayah_<n>`) -> copies Arabic + translation + reference with snackbar
    - `Share` (`share_ayah_<n>`) -> Android share sheet
- **Quiet marker line under translation:** Shows quiet tappable links for `۩ Sajdah`, `Saved` (`ayah_marker_saved_<n>` -> opens `SavedBookmarksSheet`), `Note` (`ayah_marker_note_<n>` -> opens `AyahNoteSheet`), and `N similar` (`mutashabihat_pill_<n>` -> opens `MutashabihatComparisonSheet`).
- **TalkBack:** Each `ayah_item_<n>` exposes `stateDescription` (gem state, playing, selected) and `customActions` for Play, Mark, Save, Tafsir, Note, Compare voice, Word details, Similar ayat (when present), Copy, and Share; word gestures use `pointerInput` so individual words do not fragment TalkBack focus.
- **Footnotes, translation attribution & surah footer:**
  - `AyahLatinTransliterationBlock`, `AyahTranslationBlock` (with `footnote_btn_<ayah>_<n>` -> `FootnoteBottomSheet`), `SurahTranslationFooterCard` (-> `AboutTranslationSheet`).
  - `SurahFooterNavigation` rebuilt with `RoomButtonRow` (`prev_surah_button`, `next_surah_button`).

## Bottom bar (`reader_floating_toolbar`)
- **Idle state (`ReaderActionBar`):** `RoomPlayButton` (64dp, `toolbar_listen_btn`), `Recite` (`toolbar_recite_btn`), `Commute` (`toolbar_commute_btn`), plus RTL page arrows in Mushaf mode (`mushaf_next_page_btn` left, `mushaf_prev_page_btn` right). Stacks cleanly at large text (`fontScale >= 1.3f`).
- **Playing state (`ReaderListenBar`):** Renders `ListenPlayerBar` (Rooms style from Task 2).

## Mushaf page (`MushafPageView.kt` & `MushafLineAndPopover.kt`)
- **Pagers & spread:** Kept `mushaf_horizontal_pager` (RTL 604-page phone pager and 302-spread >= 600dp tablet spread `mushaf_two_page_spread`), `mushaf_15line_container`, `mushaf_page_list`, `MushafArtwork.kt` frames/banners/ornaments, and `MushafJustifiedTextLine` measurement/justification/Tajweed untouched.
- **One quiet control row (`MushafTopEditorialRibbon`):** Hides cleanly with the header on page tap; horizontally scrollable so nothing clips at 360dp or 160% text. Contains:
  - `"Page N"` / `"Pages a–b"` jump button (`mushaf_jump_page_btn`) -> opens `MushafJumpPageDialog` rebuilt on `RoomSheet` (`mushaf_jump_page_input`, `mushaf_jump_confirm_btn`). Tapping the header status in Mushaf mode also opens the jump sheet.
  - Sajdah indicator (`mushaf_sajdah_badge`) when present.
  - In 15-Line mode: `Recall` toggle (`mushaf_recall_toggle_btn`) with `mushaf_recall_active_hint` below when active.
  - In Flow mode: `Read` (`mushaf_anchor_read`), `Anchors` (`mushaf_anchor_highlight`), `Recall` (`mushaf_anchor_recall`) in the same quiet row, with `mushaf_anchor_helper_hint` below.
  - `15-Line` (`mushaf_style_15line`) / `Flow` (`mushaf_style_flow`) toggle.
- **Popover (`MushafAyahActionPopover`):** Rebuilt with `Room.QURAN` theme tone and `RoomIcons` (zero raw hex, zero Material icons), keeping `mushaf_ayah_floating_bar`, `mushaf_popover_bookmark`, `mushaf_popover_note`, `mushaf_popover_share`, `mushaf_popover_translate`, `mushaf_popover_play`.
- **Mushaf translation sheet (`MushafAyahTranslationSheet`):** Rebuilt on `RoomSheet` + `RoomButtonRow` + `RoomPlayButton` (`mushaf_sheet_play_btn`, `mushaf_sheet_inspect_word_btn`, `mushaf_sheet_tafsir_btn`).

## States & leftovers
- **Loading:** `RoomLoading` (header stays visible; Mushaf page placeholder also uses `RoomLoading`).
- **Error:** `RoomMark` + plain message + `RoomButton` (`reader_retry_button`).
- **Sheets opened (signatures preserved):** `SavedBookmarksSheet`, `AyahNoteSheet`, `TafsirBottomSheet`, `WordInspectorSheet`, `MutashabihatComparisonSheet`, `VoiceCompareSheet`, `FootnoteBottomSheet`, `AboutTranslationSheet`, `DisplaySettingsSheet`.
- **Unplaced items:** None. Every feature, state, and testTag from `FEATURES.md` section 10 is placed. `ReaderGlassBar.kt` is left unused for Task 7 clean-up so `ReaderGlassContrastTest` continues passing until clean-up.
