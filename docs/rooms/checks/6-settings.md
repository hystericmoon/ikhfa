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
| Update banner: available, downloading, ready, installing | One slim glass bar below the screen (`UpdateBannerLayout`), same tags. The screen gives up its height, so nothing is covered. Thin progress line while downloading, announced politely in the other states. Close in all four states (before: only "available") |
| Glass tuner panel | Removed: a developer panel nothing opened. New: the Glass switch in Look (`settings_glass_switch`), on by default |

## Section 15, Reading display

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Entry (reader Aa, Quran list menu, Settings card, Home glass tuner) | Unchanged callers of `showAppearanceSheet` |
| Close orb (`appearance_nav_close_button`) and Done (`appearance_close_button`) | One close button in the header, `appearance_close_button`. The second control and Done are gone; changes apply at once |
| Sticky live preview (`display_sticky_live_preview`) | `DisplayPreview`: last-read ayah, or 1:1-2, on the reading surface, at the real text size; scrolls inside when tall. In landscape or from 180% text it is the first item of the options |
| Latin sample (`display_preview_latin_sample`) and translation sample | Same tag; the real text of the previewed ayah, built-in sample if it cannot load. No translation line when translation is off |
| Three tabs | Four: Text (`display_tab_font_script`), Page (`display_tab_layout`), Tajweed (`display_tab_tajweed`, new), Translation (`display_tab_reading`) |
| Arabic font size, value, minus, slider, plus | Text tab stepper (`font_decrease_button`, `font_size_slider`, `font_increase_button`) |
| Mushaf edition carousel (`mushaf_edition_carousel`, `script_style_<key>`) | Text tab radio rows with a sample in the edition's script and font. The script badge is now part of the line under the name |
| `TAJWEED` script style | Shown as the Madani 1421 row, as before |
| Calligraphy font row (`custom_font_override_row`), Auto / Custom | "Change the font" row, "from this edition" / "your choice" |
| Use default (`custom_font_reset_btn`) | "Use the font of this edition", under the row when the font differs |
| Font cards (`font_family_carousel`, `font_card_<key>`) | Six radio rows with samples |
| Reading surface presets (`surface_preset_<key>`) | Page tab, four drawn pages, radio |
| 15-line switch (`sheet_mushaf_15line_switch`, tag now set) | Page tab switch row |
| Line height, word spacing sliders | Page tab steppers (`line_height_slider`, `word_spacing_slider`, `_minus`, `_plus`) |
| Ayah numeral style (`ayah_num_arabic_indic`, `ayah_num_western`) | Page tab choice |
| Translation font size slider | Moved to the Translation tab (`translation_size_slider`). Disabled only when translation and Latin letters are both off |
| Tajweed master switch (`sheet_tajweed_switch`) | Tajweed tab |
| Five rules, switch (`tajweed_rule_chip_<rule>`) | Rule rows. Shown but disabled while the master switch is off (before: hidden) |
| Info (`tajweed_rule_info_<rule>`), legend card (`tajweed_rule_legend_card`) | Same tags; long description and example phrase |
| Legend dots | Each row's sample word, with the colored letters named in its line. `TajweedLegendRow` had no caller and is removed |
| Latin, similar ayat, keep screen on switches | Translation tab, same tags |
| Translation settings shortcut (`sheet_translation_settings_shortcut`) | Translation tab row, same callback |

Unreachable combinations: none found. The preview no longer caps the Arabic size at 32 sp.

## Section 16, Onboarding

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Shown until completed | Unchanged (`IkhfaApp`) |
| Skip (`onboarding_skip_btn`) | Under the main button on every page |
| Three pages | Five: Read, Hide and recite (covered words demo), Memorize, Hadith, Set up |
| Privacy facts | Page 1: offline, no ads, progress saved on device. Page 5: listens only after you start reciting; by default audio goes to Google to be transcribed; on-phone recognition can be preferred |
| Allow microphone (`onboarding_allow_mic_btn`), granted state | Page 5; also says what happens without it, and if denied |
| Page indicator | Five gems, spoken "Page n of 5" (`onboarding_page_marks`) |
| Next / Start reading (`onboarding_primary_btn`) | Unchanged |
| Daily goal (new) | Page 5: 5, 10, 20 ayat or "No goal yet". Written once, on finish or skip, only when a number is picked |

"No goal yet" writes nothing, so the app's default of 10 ayat still applies: there is no stored "no goal".

## Could not place

- `settings_back_button`: `RoomScaffold`'s back button takes no tag. It is found by its spoken label "Back".
- The palette wireframe preview and its swipe caption are gone on purpose.
- Tapping Deep or Soft no longer picks the first palette of that group: they are labels now.

## Not checked

- Nothing was run on a device or emulator: TalkBack, real swiping, real links, real downloads, notification permission and file pickers.
- Contrast was judged by eye on the pictures, not measured.
- Only Ikhfa Indigo, Rose Quartz and Obsidian Gold were pictured, out of 11 palettes.
- "Gradual hiding" was not pictured on the Recite and Practice screens.
