# Checks: 4 — Memorize, Map, Practice, Recite, Summary, Commute

Verified line by line against `docs/rooms/FEATURES.md` sections 5, 6, 7, 8, 9, `docs/rooms/DESIGN.md`, and `docs/rooms/tasks/4-memorize-practice.md`.

## 5. Memorization Hub & Map (`ui/memorization/*`)
- **Shell & header:** `MemorizationScreen` built on `RoomScaffold(Room.MEMORIZE, largeTitle = false)` with tabs `Today` (`memorize_tab_today`), `Plans` (`memorize_tab_plans`), `Weak spots` (`memorize_tab_weak`), `Map` (`memorize_tab_map`).
- **Signature (`JuzFlower`):** 30-petal `JuzFlower` (`memorize_juz_flower`, 272dp / 216dp at large text) using `JuzStrength` derived in `MemorizationViewModel` off the main thread (`flowOn(Dispatchers.Default)`), showing `"N / of 30 juz"` inside; tapping opens the `Map` tab.
- **Today tab (`memorization_screen_list`):**
  - **Due today:** Hero next due passage (`due_review_<surah>_<startAyah>`) in large type with 64dp `RoomPlayButton` + further due passages below as flat `RoomRow`s. When empty: `"You are caught up"` with `"Learn something new"` and `"Open the map"`.
  - **Daily goal (`daily_goal_shield_card`):** `"N of M <unit> today"` with Edit (`edit_daily_goal_btn`) opening `DailyGoalEditorSheet` (`RoomSheet`, `RoomChoice` unit + presets + `RoomTextField`). Progress renders via `GemDots` (max 10 gems, switches to `RoomProgress` bar past 10; handles 0 / partial / full / over via `goalGemModel`).
  - **This week & rest-day shield:** 7 real-activity day gems via `weekDayStates` (days before `firstActiveEpochDay` render as plain outlines, never missed; active = solid; rest day = outlined with gold inner gem), streak count, and rest-day row with `"Use rest day"` (`activate_streak_shield_btn`, ready/active/cooldown states).
  - **How it settles (`sabaq_sabqi_manzil_section`):** Flat `RoomRow`s for `New` (Sabaq, `ssm_sabaq_btn`), `Recent` (Sabqi, `ssm_sabqi_btn`), `Settled` (Manzil, `ssm_manzil_btn`) with growing gem in dotted circle (`SettlingTierMark`) and count.
- **Plans tab:** Flat `RoomRow`s with quota summary, progress hairline, delete `RoomIconButton`, `"Recite today"` `RoomButton`, header `+` (`add_pace_plan_btn`), empty `RoomEmpty`, and `CreatePacePlanDialog` rebuilt on `RoomSheet`.
- **Weak spots tab:** Keeps its list (`RoomRow` with Arabic weak words & slip counts) and `"Drill"` button, plus `RoomEmpty` when none.
- **Map tab (`MasteryMapScreen.kt`):**
  - `RoomLoading` while page tiles load.
  - 16-week activity chart (`consistency_heatmap_card`) with streak, stats summary, Less/More legend.
  - **Recent sessions** moved here under the activity chart as flat `RoomRow`s.
  - **604-page mastery grid** (`mastery_map_list`): shape-coded legend (`✓`, `!`, `•`), Juz filter strip (`All`, `Juz 1..30`), 6-column 48dp grid (`mastery_page_tile_<n>`), `PageDetailBottomSheet` rebuilt on `RoomSheet` (`mastery_sheet_read_btn`, `mastery_sheet_recite_btn`).
  - **Progress by juz** moved here under the activity chart & grid as flat `RoomRow`s with `GemNumber` and hairline progress.

## 6. Practice Hub (`ui/practice/PracticeHubScreen.kt`)
- **Full colour screen:** `RoomScaffold(Room.PRACTICE / Room.COMMUTE, fullColor = true, largeTitle = false)` with tabs `Recite` (`practice_tab_recite`), `Commute` (`practice_tab_commute`), `Salah` (`practice_tab_salah`).
- **Sentence setup:** One localized string resource per language (`practice_sentence_recite`, `practice_sentence_commute`) parsed by tested pure `parsePracticeSentence(template)` into wrapping word tokens and indivisible 48dp blank buttons (`disc` fill + 3dp underline):
  - Surah (`practice_pick_surah_btn`) -> `PracticeSurahPickerSheet` (`RoomSheet` + `RoomTextField` search + `RoomRow`s)
  - From / To ayah (`practice_range_from_btn`, `practice_range_to_btn`) -> `PracticeRangePickerSheet` (`RoomSheet` with `practice_range_full`, `practice_range_first_ten`, `practice_range_custom`, `practice_custom_from_input`, `practice_custom_to_input`)
  - Hide mode (`practice_hide_mode_btn`, Recite tab) -> `PracticeHideModeSheet` (`RoomSheet` with all 6 hide modes + `"Whisper hints"` `RoomSwitchRow`, persisted via `PracticeRoutes.kt`)
- **"Or repeat":** Offers due review (`practice_quick_due_card`) first, else last read (`practice_quick_last_read_card`), else most recent session.
- **Start button:** 104dp rounded-38dp button (`practice_start_recite_btn` / `practice_start_commute_btn`) with `RoomIcons.Mic` / `RoomIcons.Listen`, plain title and subtitle.
- **Salah tab:** Prayer presets list, each with title + delete button + two `RoomRow`s (`First rak'ah` / `Second rak'ah` using localized `salah_rakah_1_short` / `salah_rakah_2_short`, zero hard-coded `"R1"`/`"R2"`) with `"Start"`, `+` (`add_salah_preset_btn`), and `CreateSalahPresetDialog` rebuilt on `RoomSheet`.

## 7. Recite Session (`ui/recite/ReciteScreen.kt`)
- **`ReciteViewModel` & aligner untouched.**
- **Header:** `RoomScaffold(Room.NEUTRAL, largeTitle = false)` with range title button (`recite_range_button` -> `AyahRangePickerSheet` on `RoomSheet`), hide-mode label underneath (`recite_hide_mode_btn` -> `ReciteHideModeSheet` with all 6 hide modes `hide_mode_<key>`, Smart Fade levels 1–5, and whisper toggle), More menu (`recite_hands_free_btn`, `recite_reset_button`), and Close (`recite_back_button`).
- **Words on paper (`recite_word_list`):**
  - Covered words (`hidden_word_<idx>`) are rounded ink bars (next/cursor in primary, others in lifted/disc; respects Pill / Underline / Ghost / First letter). `clearAndSetSemantics` announces only `"Hidden word"` (`recite_word_hidden_cd`) and never places hidden Quran text into semantics or logs.
  - Visible words (`recite_word_<idx>`, `recite_word_text_<idx>`) keep clean Quran text with Tajweed when enabled and NEVER draw over the text; slip gems (`slip_gem_<idx>`) sit in a dedicated 12dp clear space separated by 4dp below the text bounds.
  - Inline `GemNumber` marks each ayah end.
  - Peek hint (`recite_peek_hint`) shows as one quiet line once per session (dismissed on first peek).
  - Gemini fallback notice (`recite_gemini_fallback_banner`) and recognition/permission error banner stay reachable.
- **Bottom bar (`ReciteControlBar`):** Status line (`"N words said, M slips"`), live waveform bars (respecting `rememberReducedMotion()`), Start/Stop (`recite_start_stop_button`), `"Show a word"` (`recite_show_word_button`), and `"Finish"` (`recite_finish_button`).
- **Loading & error:** `RoomLoading`, `RoomError` (`recite_load_error`), plus `FootnoteBottomSheet` and `AboutTranslationSheet`.

## 8. Session Summary (`ui/recite/SessionSummaryView.kt`)
- `buildTasmiShareReport` untouched (`TasmiShareReportTest` passes unchanged).
- Large accuracy display (`summary_accuracy_value`), duration & hints, Tasmi' share button (`summary_share_tasmi_btn`).
- Passage preview with non-overlapping slip gems below words.
- Main CTA `"Repeat the weak ayat"` (`summary_repeat_weak_btn`, configures weak ayah range), `"Continue ayat a–b"` (`summary_continue_remaining_btn`), `"Next fade level"` (`summary_next_fade_btn`).
- Word count pills (`summary_counts_row`), flat mistake rows (`mistake_ayah_card_<n>`, `jump_to_ayah_<n>`, optional `AyahTranslationBlock`), footer `RoomButtonRow` (`summary_practice_again_btn`, `summary_back_to_reader_btn`).

## 9. Commute Mode (`ui/recite/CommuteMurajaahScreen.kt`)
- Rebuilt strictly per the corrected paragraph in `DESIGN.md`: full dark `Room.COMMUTE` (`RoomScaffold(Room.COMMUTE, fullColor = true, largeTitle = false)`).
- All 13 hard-coded `Color(0x...)` literals, `PaperGrainBackground`, `OpticalGlassSurface`, Material icons, and previous/next buttons removed.
- Upper area (`weight(1.25f)`, >= half height): one giant peek zone (`commute_peek_zone`) showing last whispered word in 46sp RTL Arabic and `"Tap or shake for the next word"`.
- Lower area: one 132dp-high Start/Stop button (`commute_mic_orb`) with live audio-level ring while listening, error/permission banner (`commute_error_banner`), progress caption `"Ayah N, M of T words"` or `"Passage complete"` + `"Practice again"` (`commute_practice_again_btn`).
- Header actions: Whisper (`commute_whisper_btn`), More menu (`commute_toggle_shake`, `commute_reset_btn`).

## Unplaced items
- None. Every feature, state, and testTag from `FEATURES.md` sections 5–9 is placed.
