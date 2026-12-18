# Ikhfa — Bento Home & Dynamic Contextual Navigation Spec

## Overview
Reconstruct Ikhfa's top-level navigation and home architecture from a Surah-first 4-tab layout into a calm **Bento Home** hub with **sticky branding + Settings**, **5 balanced Bento cards**, a **bottom-docked floating Search pill**, and **dynamic contextual bottom docks** inside each feature hub.

---

## 1. Home Screen (`ROUTE_HOME` — New `startDestination`)

### Sticky Top Bar
- **Left:** Ikhfa emblem icon + `Ikhfa · إخفاء` title & short subtitle (`Calm Quran & Hifz` / `Al-Qur'an & Hafalan`).
- **Right:** `Settings` icon button (pinned sticky on top row; opens the unified Settings & Style hub).
- **No top search bar** on Home.

### Bento Grid (`2 columns` on phone `< 600.dp`, `3 columns` on tablet `>= 600.dp`)
Every card uses the **`Icon + Live Item Badge + Title + Subtitle`** anatomy, backed by live repository/preference state (zero placeholder stats) and `>= 48.dp` tap targets:

| Card | Grid Span | Title | Subtitle | Live `Item` Source | Opens |
| :--- | :---: | :--- | :--- | :--- | :--- |
| **1. Quran & Mushaf** *(Hero)* | `2 cols` (Phone & Tablet) | Quran & Mushaf | 114 Surahs · 604-Page Mushaf · Audio Queue | Bookmark (`Last read: Surah · Ayah`) or `Start Al-Fatihah` + `Resume` CTA | Quran Hub (`ROUTE_SURAH_LIST` / `ROUTE_READER`) |
| **2. Memorization & Map** | `1 col` | Memorization | Daily Muraja'ah, Pace Plans & 604-Page Map | Due count & streak (`4 due · 7d streak` / `All caught up`) | Memorization Hub (`ROUTE_REVIEW`) |
| **3. Practice & Recite** | `1 col` | Practice & Recite | Recite Studio, Commute Mode & Salah Prep | Active hide mode & whisper status (`Smart Fade · Commute`) | Practice Hub |
| **4. Games & Test** | `1 col` | Games & Test | Juz 30 Surah Puzzle & Imam Test quiz | Earned Puzzle stars (`X / 111 ★`) | Games Hub (`ROUTE_SURAH_PUZZLE` / `ROUTE_IMAM_TEST`) |
| **5. Hadith Library** | `1 col` | Hadith Library | Authentic collection, Topics & Hadith Hifz | Offline/cached + bookmarked count | Hadith Hub (`ROUTE_HADITH`) |

> **Grid symmetry:** 2 + 1 + 1 + 1 + 1 fills Phone `2×3` and Tablet (`2+1`, `1+1+1`) with zero empty cells.

### Home Bottom Area (No Tab Bar on Home)
- Remove the 4-tab main navigation bar from Home (`ROUTE_HOME`).
- Dock a single **floating liquid-glass Search pill** (`Haze` blur + specular border matching `FloatingLiquidGlassBottomDock`) in the thumb zone at the bottom of Home.
- Tapping the Search pill navigates directly to `ROUTE_SEARCH` (`UnifiedSearchScreen`).

---

## 2. Dynamic Contextual Bottom Docks (Inner Hubs)

Inside each grouped feature hub, show a contextual `FloatingLiquidGlassBottomDock` on phone (`< 600.dp`) or `NavigationRail` on tablet (`>= 600.dp`) whose destinations adapt to that area (with Back always returning cleanly to `ROUTE_HOME`):

1. **Quran & Mushaf Hub**
   - Contextual tabs: **`Surahs`** · **`Resume / Mushaf`** · **`Audio Queue`** · **`Display Style`**
   - Remove the redundant TopBar search icon in `SurahListScreen` (keep the inline surah filter; cross-app search lives in `ROUTE_SEARCH`).
   - Full-screen `ReaderScreen` keeps its existing reading/listening toolbars unobstructed.
2. **Memorization & Map Hub**
   - Contextual tabs: **`Today`** *(Due Queue + Sabaq/Sabqi/Manzil)* · **`Plans`** *(Pace Plans + Daily Goal + Streak Shield)* · **`Weak Spots`** *(Mistake Heatmap + Recent Sessions + Juz Progress)* · **`Mastery Map`** *(604-Page Grid + 16-Week Heatmap)*
   - Remove the redundant 6-item `FloatingActionButtonMenu` and remove buried Games/Imam cards from `MemorizationScreen`.
   - Keep `IkhfaWidgetProvider` (`EXTRA_OPEN_REVIEW`) deep-linking cleanly into Memorization `Today` with Back returning to `ROUTE_HOME`.
3. **Practice & Recite Hub**
   - Groups all 3 oral recitation workflows: **`Recite Studio`** · **`Commute Mode`** *(eyes-closed OLED + shake-to-peek)* · **`Salah Prep`** *(Rak'ah 1 & 2 presets)*
   - Provide quick Surah/range launch inside Practice so users don't have to detour through the Surah list first.
4. **Games & Test Hub**
   - Contextual tabs: **`Surah Puzzle (Juz 30)`** · **`Imam Test`**
   - Automatically hides the dock during active puzzle/recite gameplay so touch targets stay clean.
5. **Hadith Hub**
   - Contextual tabs: **`Library`** · **`Saved`** *(Bookmarks)* · **`Topics`** *(Category & Filter picker)*
   - Keep `HadithHifzSheet` intact inside Hadith detail.
6. **Settings & Style Hub** *(opened from sticky top-right Settings icon)*
   - Contextual tabs: **`Style & Profiles`** *(1-Tap Study Profiles, Theme, 60:30:10 Palettes, Language, Mushaf defaults)* · **`Recitation`** *(Hide Modes, Concealment, Strictness, Whisper, Gemini/Offline engine)* · **`Offline Audio`** *(Reciters, Speed, Pause Gap, Whole-Quran/Juz/Surah Storage Manager)* · **`System`** *(Translations, Daily Reminder, Local JSON Backup/Restore, App Updates, About)*

---

## 3. Super-Advanced Search & Filter (`ROUTE_SEARCH` / `UnifiedSearchScreen`)

- Opened directly from the bottom Search pill on Home.
- Supports multi-facet filtering across the whole app:
  - **Scope:** `All` · `Quran` · `Hadith` · `Notes` · `Topics`
  - **Quran Filters:** `Juz (1–30)` · `Meccan / Medinan` · `Memorization Status (Memorized / Learning / Weak Spots)`
  - **Hadith Filters:** `Collection (Bukhari / Muslim)` · `Grade (Sahih / Hasan)` · `Offline Only`
- **Bug Fix:** Tapping a Hadith result in `UnifiedSearchScreen` must navigate straight to that Hadith and open its `HadithDetailSheet` (instead of only switching to the Hadith tab).

---

## 4. Protected Invariants & Localization

- **Zero broken core features:** Keep all repositories, Room DAOs, `SpacedRepetition`, `EveryAyahAudioPlayer`, `AudioDownloadManager`, `GeminiRecognitionEngine`, `OnDeviceRecognitionEngine`, `TajweedCoachEngine`, 10 `60:30:10` palettes (`Palettes603010.kt`), 5 Mushaf editions, 6 bundled Arabic fonts, `metadata.json`, `signingConfigs`, `applicationId`, `compileSdk = 36.1`, and `firebase_applet_config.xml` untouched.
- **Bilingual EN / ID (`values/strings.xml` + `values-in/strings.xml`):** Add all new Home Bento titles, subtitles, live badges, Search pill copy, and dynamic dock labels in both English and natural Indonesian (concise 1–3 word dock labels tested at `360.dp` width and `font_scale = 1.3`).
- **Verification:** Run `./gradlew testDebugUnitTest` and verify navigation, Back behavior, Light/Dark across palettes, and compact/tablet layouts.
