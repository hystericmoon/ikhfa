# Where it stopped

# Helper B (memorization, practice, recite) - paused again
Worktree: <scratchpad>/wt-scr-b (branch glass-screens-b), WIP commit f211317. No uncommitted edits from the resume.

## State
- Compiles: YES (compileDebugKotlin successful on f211317, no errors).
- Tests: none finished. The run of MemorizePracticeReciteTest, HifzTrackingFixesTest, AppShellTest, RoomPartsTest
  was stopped at the pause before any result.
- Shots: BEFORE (c3048bc code) done: 147 PNGs in <scratchpad>/scrb/before/ (build successful).
  AFTER: not taken.

## Done in code
- All screens in the brief (details: commit diff). Strings: memorize_juz_status replaces two old keys.
- Harness docs/rooms/screenshots/MemorizePracticeShot.kt.txt rewritten; it works (baseline ran with it).

## Left
1. Run the related tests; fix. 2. Shoot after: gw.sh shoot MemorizePracticeShot '*MemorizePracticeShot*', copy build/shots to <scratchpad>/scrb/after.
3. Compare recite-session line breaks before/after. 4. Look at shots vs docs/rooms/glass/2-rooms.jpg, 3-dark.jpg; fix.
5. Whole suite once. 6. Report (brief's format).

## Decisions
- Status line "N of 30 juz memorized" (visible = spoken; "Open map" dropped with the tap).
- Due hero button "Recite now" (due_queue_review_btn). due_today_hero tag on card, due_review_* on button.
- Practice HERO heading = tab label (Recite / Commute). Room.PRACTICE for all tabs.
- Recite list keeps 20dp side padding so ayah line breaks stay; summary preview inner width unchanged.
- Weak-spot slip count colour passed through atLeast(4.5). Plan/juz progress use RoomProgress in `below`.

## Traps
- gw.sh shoot needs the class pattern.
- AppShellTest (411x891): practice_start_*_btn and daily_goal_shield_card must be on screen. If not, tighten card
  spacing first; do not weaken the test; report if not enough.
- Check by eye: control bar button stacking, heatmap empty cells, landscape recite height.

# The brief

You build screens in an Android Compose app. Your worktree: <scratchpad>/wt-scr-b (branch glass-screens-b). First read <scratchpad>/BRIEF-screens.md in full: it holds the goal, the decided design, limits, how to run builds and the report format. Follow it exactly.

Your screens: `ui/memorization`, `ui/practice`, `ui/recite` (ReciteScreen, SessionSummaryView, CommuteMurajaahScreen). Harness: MemorizePracticeShot (and any other covering these) in docs/rooms/screenshots. Tests: MemorizePracticeReciteTest, HifzTrackingFixesTest, AppShellTest, RoomPartsTest.

Decided for these screens:

MEMORIZE. `largeTitle = true`, drawing ROSETTE with `drawingState = DrawingState(juz = <the 30 juz strengths the flower uses now>)`. The drawing replaces the JuzFlower signature: 30 petals are the 30 juz. Status line under the title says how many juz are known, reusing the text now inside the flower; its spoken label must still carry the same information the flower gave to TalkBack. Tapping the flower opened the map: the Map tab already does that, so drop the tap. Keep `ui/room/JuzFlower` itself (not your file). Tabs as now.
 Today: due passage in a HERO GlassCard (label "Due today", passage as heading, line with what comes next, main button starts the review; keep tag due_today_hero). Other due passages: grouped rows. Nothing due: a normal card with the same text and buttons. Daily goal: one card (progress, week gems, rest day row; tag daily_goal_shield_card on the card). "How it settles": card or grouped rows under a heading.
 Plans, Weak spots: grouped rows with the heading inside the first card or in the panel; empty states in a card. Word chips on weak spots stay readable.
 Map: heatmap in a card; recent sessions as grouped rows; mosaic (legend, juz filter, page tiles) in a card; juz progress as grouped rows. Do not put one GlassCard per tile. Tile states keep their non-colour marks.

PRACTICE. Drop `fullColor`; `largeTitle = true`, drawing VOICE, title "Practice". The three tabs stay in the title panel. Recite tab: the fill-in sentence (practice_sentence_flow, its slots and pickers) in a normal card; then a HERO card with heading, hint and a wide main start button with the mic icon (replaces the big round start block; keep its tag and spoken label). Repeat target and whisper status stay in the first card. Commute tab: same shape with headphones icon. Salah tab: each preset is one card with its two rakah rows and the delete button; empty state in a card.

RECITE SESSION. Room NEUTRAL, no drawing (`drawing = null`). The ayat stay plain on the page: no glass over or behind Quran words beyond what is there, and no change to how words are drawn, sized or coloured. Banners become cards. The control bar becomes a glass card bar at the bottom with the same controls and tags. It must not cover the ayah being recited: keep it as `bottomBar` (takes its own room), not floating. Hide mode sheet, range sheet, surah picker: parts only.
 Summary: header plus score in the first card, passage preview in a card (Quran text unchanged), mistakes as grouped rows or cards, no dividers.

COMMUTE SESSION. Keep fullColor: it is used with eyes closed and big targets. Replace hand-made surfaces with glass on the room colour (the parts do this in full colour rooms); keep the peek zone, its size and tags.

Quran text rule: compare before and after screenshots of one recite session at the same size and confirm the ayah words have the same line breaks and positions relative to each other.
