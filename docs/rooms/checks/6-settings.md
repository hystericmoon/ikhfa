# Task 6 check: Settings, About, update banner

Line-by-line check against `docs/rooms/FEATURES.md` sections 14 and 17.

## Section 14, Settings

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Entry from Home and Reader, both routes | Unchanged (`shell/SettingsRoutes.kt`, same `SettingsScreen` signature) |
| Four tabs and their titles | One `RoomScaffold(Room.NEUTRAL)`, tabs Look / Reciting / Audio / App (`settings_tab_*`), swipeable; the header status line says the category name |
| `settings_list` | On the visible tab's list only |
| Mushaf & reading defaults card (`settings_open_display_sheet_card`) | Look: "Reading display" row with chevron |
| Theme System / Light / Dark | Look: three drawn scenes as a radio group (`theme_opt_<key>`), stacked at large text |
| Colour palettes, Deep and Soft | Look: two-tone gems, 11 options (`palette_opt_<key>`), name of the chosen one in the heading, Deep and Soft as labels |
| Wireframe app preview | Removed. The theme scenes use the chosen palette instead |
| App language | Look: two choices (`language_opt_en`, `language_opt_in`), stacked at large text |
| Default hide mode, six modes with examples | Reciting: six radio rows (`hide_mode_opt_`), the chosen one open with its drawn example. "Smart Fade" is now "Gradual hiding" |
| Hidden word style | Reciting: three radio options with samples (`conceal_opt_`) |
| Strictness | Reciting: radio rows (`strictness_opt_<key>`) |
| Hesitation threshold | Reciting: "Pause before a hint", slider with the value in words and minus / plus |
| Mistake feedback | Reciting: radio rows (`mistake_feedback_`) |
| Auto-scroll, audio whisper | Reciting: switch rows, same tags |
| Speech recognition engine | Reciting: two radio rows (`engine_opt_*`) |
| Stored audio total, folder note | Audio: heading and note |
| Wi-Fi only (`audio_mgr_wifi_only_switch`) | Audio: switch row |
| Active download (`audio_mgr_active_progress_card`): waiting, error, paused, downloading, Pause / Resume, Cancel | Audio: progress bar, status in words, two buttons |
| Reciters list (`reciter_opt_<id>`), storage and clear per reciter | Audio: chosen reciter as a row (`settings_reciter_row`) opening a sheet with the list |
| Whole Quran, by juz, by surah | Audio: three buttons |
| Juz grid (`audio_mgr_juz_<n>`) | Sheet |
| Surah list with search, cache state, clear | Sheet (`settings_surah_search`, `settings_surah_list`). Clearing one surah now asks first |
| Cached usage line and clear | Audio: line with a delete button; clearing asks first (`RoomDialog`) |
| Playback speed | Audio: five tiles (`speed_opt_<v>`) |
| Pause gap | Audio: four choices (`pause_opt_<v>`) with what the chosen one means |
| Translation Off and catalogue (`translation_opt_*`) | App: radio rows; more than six choices become one row opening a sheet |
| About this translation, check for translation updates, status, weekly note | App: same buttons and tags |
| Daily reminder, time, permission denied | App: switch (`daily_reminder_switch`), times as choices, message that says what to do |
| Updates: version, two switches, last checked, every status, action buttons | App: same tags |
| Backup export / import and status | App: same tags |
| About button (`settings_about_app_btn`) | App: "About Ikhfa and attributions" row |

## Section 17, Overlays

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| About dialog, all attribution text | `RoomSheet` with the mark on top (`about_content`); same texts, links open, version is the real version name; `about_close_button` |
| Update banner: available, downloading, ready, installing | Flat bar at the bottom, same tags, progress bar while downloading, announced politely. Sits above the Home search button, higher at large text. Close is now offered in all four states (before: only "available") |
| Glass tuner panel | Not part of this task, unchanged |

## Section 15, Reading display

## Section 16, Onboarding

## Could not place

- `settings_back_button`: `RoomScaffold`'s back button takes no tag. It is found by its spoken label "Back".
- The palette wireframe preview and its swipe caption are gone on purpose.
- Tapping Deep or Soft no longer picks the first palette of that group: they are labels now.

## Not checked

- Nothing was run on a device or emulator: TalkBack, real swiping, real links, real downloads, notification permission and file pickers.
- Contrast was judged by eye on the pictures, not measured.
- Only Ikhfa Indigo and Obsidian Gold were pictured, out of 11 palettes.
- "Gradual hiding" was not pictured on the Recite and Practice screens.
