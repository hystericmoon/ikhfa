# Ikhfa — Bento Home & Dynamic Contextual Navigation Spec

## Overview
Reconstruct Ikhfa's top-level navigation and home architecture from a Surah-first 4-tab layout into a calm **Bento Home** hub with **sticky branding + Settings**, **5 balanced Bento cards**, a **bottom-docked floating Search pill**, and **dynamic contextual bottom docks** inside each feature hub.

---

## 1. Visual Design System & Bento Card Craft

Build strictly on top of existing `IkhfaTheme` tokens (`Palettes603010.kt`, `IkhfaTypography`, `IkhfaShapes`, and `Haze` liquid glass in `IkhfaApp.kt`) so all 10 `60:30:10` Light & Dark palettes look intentional, balanced, and non-uniform.

### Sticky Top Bar (Home)
- **Surface:** `MaterialTheme.colorScheme.background` with a subtle `1.dp` bottom hairline (`outlineVariant.copy(alpha = 0.45f)`).
- **Left (Brand Anchor):** `38.dp` rounded-square badge (`RoundedCornerShape(12.dp)`, `primary` fill, `onPrimary` vector mark) + `Ikhfa · إخفاء` (`titleMedium`, `FontWeight.Bold`) + concise tagline (`labelMedium`, `onSurfaceVariant`).
- **Right (Settings Anchor):** `40.dp` circular surface (`surfaceContainerLow` fill, `1.dp` `outlineVariant` border, `onSurface` settings icon) wrapped in `minimumInteractiveComponentSize()` (`>= 48.dp` touch target).
- **No search input** in the top bar.

### Bento Grid Layout & Proportions
- **Columns:** `2` equal columns on phones (`maxWidth < 600.dp`), `3` equal columns on tablets (`maxWidth >= 600.dp`, centered `widthIn(max = 840.dp)`).
- **Grid Gaps:** `12.dp` horizontal and `12.dp` vertical spacing between all cards.
- **Outer Padding:** `16.dp` horizontal, `12.dp` top, `navBarsPadding + 96.dp` bottom clearance so cards scroll freely behind/above the floating Search pill.
- **Card Geometry:** `RoundedCornerShape(24.dp)` on all Bento tiles, `16.dp` internal padding (`18.dp` on Hero), `1.dp` border stroke.
- **Press Feedback:** Gentle scale-to-`0.97f` press response (honoring system animation preferences).

### 60:30:10 Color Role Assignment Across the 5 Bento Cards
Give the Bento grid clear visual hierarchy instead of five identical neutral cards:

1. **Quran & Mushaf (Hero, spans 2 cols on both Phone & Tablet):**
   - Container: `primaryContainer` · Border: `1.dp` `primary.copy(alpha = 0.45f)` · Content: `onPrimaryContainer`
   - Icon box (`40.dp`, `RoundedCornerShape(12.dp)`): `primary` fill, `onPrimary` icon
   - Live `Item` pill: `surfaceContainerLowest` fill, `onPrimaryContainer` text, `1.dp` `outlineVariant` border
   - Right CTA button: `Resume` pill (`RoundedCornerShape(14.dp)`, `primary` fill, `onPrimary` bold label + forward arrow)
2. **Memorization & Map (1 col — Secondary Tonal):**
   - Container: `secondaryContainer` · Border: `1.dp` `outlineVariant` · Content: `onSecondaryContainer`
   - Icon box (`40.dp`, `12.dp` radius): `surfaceContainerLowest` fill, `primary` icon
   - Live `Item` pill: `surfaceContainerLowest` fill, `onSecondaryContainer` text
3. **Practice & Recite (1 col — Quiet Neutral Surface):**
   - Container: `surfaceContainerLow` · Border: `1.dp` `outlineVariant` · Content: `onSurface`
   - Icon box (`40.dp`, `12.dp` radius): `primaryContainer` fill, `onPrimaryContainer` icon
   - Live `Item` pill: `surfaceContainerLowest` fill, `primary` text
4. **Games & Test (1 col — 10% Accent Highlight):**
   - Container: `tertiaryContainer` · Border: `1.dp` `tertiary.copy(alpha = 0.45f)` · Content: `onTertiaryContainer`
   - Icon box (`40.dp`, `12.dp` radius): `tertiary` fill, `onTertiary` icon
   - Live `Item` pill: `surfaceContainerLowest` fill, `onTertiaryContainer` text
5. **Hadith Library (1 col — Quiet Neutral Surface):**
   - Container: `surfaceContainerLow` · Border: `1.dp` `outlineVariant` · Content: `onSurface`
   - Icon box (`40.dp`, `12.dp` radius): `primaryContainer` fill, `onPrimaryContainer` icon
   - Live `Item` pill: `surfaceContainerLowest` fill, `primary` text

> **Grid symmetry:** `2 + 1 + 1 + 1 + 1` fills Phone `2×3` and Tablet (`2+1`, `1+1+1`) with zero empty cells.

### Internal Card Anatomy (`Icon + Live Item + Title + Subtitle`)
- **Top row:** `40.dp` rounded-square icon badge (left) + pill-shaped `Live Item` badge (`RoundedCornerShape(999.dp)`, `labelMedium` semi-bold, single line with ellipsis, `maxWidth` safe for `font_scale = 1.3`) on the right.
- **Bottom block (`>= 14.dp` below top row):**
  - `Title`: `titleSmall` / `titleMedium` (`FontWeight.Bold`, max 2 lines)
  - `Subtitle`: `bodySmall` (`>= 12.sp`, `onSurfaceVariant` or container text at `0.85f` alpha, max 2 lines)

### Bottom-Docked Floating Liquid-Glass Search Pill (Home)
- **NO bottom navigation tabs on Home (`ROUTE_HOME`).**
- Render one floating liquid-glass Search pill anchored `BottomCenter` (`widthIn(max = 460.dp)`, `navigationBarsPadding()`, `padding(horizontal = 16.dp, vertical = 12.dp)`).
- Reuse `FloatingLiquidGlassBottomDock`'s exact `HazeStyle` (`blurRadius = 22.dp`, `noiseFactor = 0.04f`, `surfaceContainerLow` translucent tint, `RoundedCornerShape(999.dp)`, `1.dp` vertical specular white gradient border, `shadow(elevation = 12.dp)`).
- Inside pill: Search icon (`primary`) + concise prompt (`Search & filter Quran, Hadith, Notes…`, `bodySmall`, `onSurfaceVariant`, 1 line ellipsis) + right `Filter` badge (`primaryContainer` fill, `onPrimaryContainer` `labelMedium` bold text).
- Tapping opens `ROUTE_SEARCH` (`UnifiedSearchScreen`).

---

## 2. Dynamic Contextual Bottom Docks (Inner Hubs)

Inside each grouped feature hub, show a contextual `FloatingLiquidGlassBottomDock` on phone (`< 600.dp`) or `NavigationRail` on tablet (`>= 600.dp`) whose destinations adapt to that area (with Back always returning cleanly to `ROUTE_HOME`):

1. **Quran & Mushaf Hub**
   - Contextual tabs: **`Surahs`** · **`Resume / Mushaf`** · **`Audio Queue`** · **`Display Style`**
   - Remove the redundant TopBar search icon in `SurahListScreen` (keep the inline surah filter; cross-app search lives in `ROUTE_SEARCH`).
   - Full-screen `ReaderScreen` keeps its existing reading/listening toolbars unobstructed.
2. **Memorization & Map Hub**
   - Contextual tabs: **`Today`** *(Due Queue + Sabaq/Sabqi/Manzil)* · **`Plans`** *(Pace Plans + Daily Goal + Streak Shield)* · **`Weak Spots`** *(Mistake Heatmap + Recent Sessions + Juz Progress)* · **`Mastery Map`** *(604-Page Grid + 16-Week Heatmap)*
   - Remove the redundant 6-item `FloatingActionButtonMenu` and remove buried Puzzle/Imam cards from `MemorizationScreen`.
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
