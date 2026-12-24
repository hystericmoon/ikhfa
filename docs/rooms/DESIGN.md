# Rooms: design spec for every inside screen (approved by the user)
Mock-up: mockup/mockup.html (open in a browser, press the controls), screenshots in shots/ (lt-a light, dk-a dark, k controls, parts.png the built parts). Every feature of the app today: FEATURES.md. NOTHING in that list may be lost: every feature, state and testTag used by tests stays reachable.

## Idea
A Home card opens into its room: same colour, same drawing, one signature object. Clean paper below. No glass cards, no paper-grain canvas, no dock, no Material icons on redesigned screens. Places are tabs, actions are buttons.

## Tones
Reuse homeCardTone() in ui/home/HomeCardTones.kt: Quran+Reader = QURAN, Memorize = MEMORIZE, Practice tabs Recite and Salah = PRACTICE, Commute = MEMORIZE (calm, dark), Hadith = HADITH. Neutral room (Recite session, Search, Settings, Onboarding) = surfaceContainer card / onBackground ink / primary main, shade and disc by the same formulas.
Content paper = colorScheme.background, ink onBackground, muted onSurfaceVariant, hairline = lerp(background, onBackground, .14).
Header button fill = lerp(card, ink, .09). "Lifted" surface (selected ayah, secondary button) = surfaceContainer. Never raw hex. Never alpha below .86 on text.

## Shapes, sizes, type
Header bottom corners 32. Primary button 56 high, radius 20. Icon button 48 square, radius 17. Large play 64, radius 24. Sheets radius 32 on top. Screen gutter 20. Title headlineLarge/displaySmall bold (38sp in the mock-up; use a RoomTitle style: 36sp/40sp, Bold, -0.8sp). Section heading 20sp Bold. Minimum text 13sp, normally 14 or more. Shapes RoundedCornerShape.
The GEM: a square rotated 33 degrees with 16% corner radius (the logo's dot). It marks: selected tab (9dp under the label), ayah/surah number (28dp, outline = not started, lower half filled at 34% primary = learning, solid primary = known; number upright inside; grows with font scale), progress dots, switch thumb, slip marker. State is always shape + spoken text, never colour alone.
Outline gem stroke 1.8dp, lerp(background, primary, .78).

## Header behaviour
Expanded: icon row (back at start, at most two actions at end), title, one status line, optional art (about 172dp, end side, below the icon row, never under text), optional signature strip, tabs. On scroll it collapses to one 64dp row: back, title at 18sp, actions, with tabs still visible. Read scroll offset only in layout/graphicsLayer lambdas. Animations respect Settings.Global.ANIMATOR_DURATION_SCALE = 0. Edge to edge: header paints behind the status bar.
Tabs: text only, min 48x52dp, scroll sideways when they do not fit, role Tab with selected state. Tab contents sit in a HorizontalPager so you can also swipe between them (except where a tab contains its own horizontal gesture).
Tablet (>= 600dp): same rooms; header art larger, content max width 720dp centred, no NavigationRail.

## Rooms
QURAN LIST. Status "Last read Al-Baqara 2:255" (tapping it resumes). Actions: search surahs (header field appears in place of the title), saved ayat. Overflow of the old dock: Queue = third action "Listen queue" in a small "More" menu with Reading display. Signature: juz strip = 30 bars in one row acting as ONE slider (drag or tap; TalkBack setProgress and "Juz 18" state): tall solid = all memorized, mid = started, short = untouched, current = gold with ink outline and label below. Dragging scrolls the list to that juz; scrolling the list moves the marker. Rows: gem number, name 18sp bold, "The Cow, 286 ayat" (Meccan/Medinan stays in the spoken label and on long rows' second line), Arabic name at end; the hairline under a row fills 3dp in primary to the memorized share. No cards. Queue-select mode and mini player restyled, same features.
READER. Slim QURAN header: name + "The Sovereignty, juz 29", actions mushaf/list toggle, Aa (display). Saved ayat and settings go in the More menu. Ayah = Arabic, translation, nothing else. Tapping an ayah lifts it (surfaceContainer, radius 28) and shows five labelled actions: Play, Mark, Save, Tafsir, More. More sheet: Note, Compare voice, Word details, Similar ayat (with count, only if any), Copy, Share. An ayah with a note, bookmark or similar ayat shows a small quiet marker line under the translation ("Saved", "Note", "3 similar") that opens it. On opening the reader the target ayah is lifted. TalkBack: an ayah is one item; all actions are also customActions. Bottom bar: Play (64), Recite, Commute. Expanded listen player restyled. Mark surah and download audio live in a compact row under the surah opening.
MUSHAF PAGE. Same header. Frame and ornaments take the palette (they do today; keep). Page, Recall, 15-line/Flow controls restyled as one quiet row that hides with the header on tap.
MEMORIZE. Header centre: the 30-petal flower from the Home art (272dp), "7 / of 30 juz" inside; it is a button to the Map tab. Tabs Today, Plans, Weak spots, Map. Today: next due passage in large type with a 64dp play; further due passages below as rows; goal line "6 of 10 ayat today" as gems (max 10 gems, else a bar) with Edit; "This week" 7 gems with streak count and the rest-day shield as an outlined gem plus "Use rest day"; "How it settles": New (sabaq), Recent (sabqi), Settled (manzil) rows with a growing gem in a dotted circle and count. Map: 604 page dots and the 16-week activity chart, restyled.
PRACTICE. Full PRACTICE colour screen. The setup is a sentence at 30-33sp: "Recite [Al-Mulk] from ayah [1] to [5] and hide [the next words]". Each blank is a 48dp button (disc fill, 3dp underline) opening a sheet picker. Indonesian sentence is written naturally, not word for word, and the string is ONE resource with placeholders so order can differ. Under it "Or repeat Yaseen 1–12" (last real session, if any). 104dp mic button, radius 38, "Start reciting".
RECITE SESSION. Neutral header with the range as a title button (opens the range sheet) and close. Words not said yet are covered: rounded ink bars (disc colour), the next word in primary, revealed right to left as recognised. NEVER draw over or restyle visible Quran text; the slip gem sits in the clear space below the word. All existing hide modes, feedback styles, tajweed, and permission/error states stay. Covered words are announced as "hidden word", never read out. Bottom: status line, live level, "Show a word", "Finish".
SUMMARY. The passage with slip gems in place, accuracy in large type, one main button "Repeat the weak ayat", then details.
COMMUTE (the mock-up is WRONG here: this is not an audio player). The feature listens while the user recites and whispers the next word. Full dark MEMORIZE-tone room. Upper area, at least half the height, is ONE big peek zone: "Tap or shake for the next word", the last whispered word in very large Arabic type. Under it one 132dp-high start/stop button (mic, "Start" / "Listening"), a live level around it while listening, then "Ayah 3, 12 of 48 words". Shake, whisper and reset are header/More actions. Error, permission and "Passage complete" states stay. No previous/next.
HADITH. Signature: the six books as a stack of spines (54dp high, width varies slightly, gold bands), tapping one slides it out 18dp with an outline and shows name, Arabic name, count and Download / Open under the stack. Tabs Six Books, Essentials, Saved, Topics. Books already downloaded say so.
SEARCH. The query is the headline (26sp, 3dp underline). Tabs All, Quran, Hadith, Notes, Topics. Results are flat, source line first, match marked with gold at 34% over paper plus bold.
SETTINGS. Tabs Look, Reciting, Audio, App. Theme = three drawn scenes; palettes = 11 two-tone gems, 48dp targets, selected name written above; gem switch; sliders restyled. READING DISPLAY: see tasks/6-settings.md.
ONBOARDING. The five drawings, one line each, then the goal question.
SHEETS AND DIALOGS. One RoomSheet: paper, 32 top radius, title at start, close at end, main action pinned at the bottom. Form dialogs become sheets; only destructive or metered confirmations stay dialogs (RoomDialog, radius 32).
EMPTY / LOADING / ERROR. Mark or room drawing, one plain line, one action. Loading keeps the header and shows the mark, no spinner under 300 ms.

## Copy
Plain, short, sentence case, no em dash, no "studio", "smart", "adaptive", "no-guilt". EN and ID for every string. Keep the Islamic terms in brackets after the plain word.

## Accessibility floor
4.5:1 text, 3:1 shapes and state, 48dp targets, headings marked, tabs and switches with correct roles, everything usable at 200% font and in landscape, no truncation of names, RTL Arabic text with locale ar.

## Shell contract
Applies after tasks/1-shell.md. The dock and rail are gone. Each hub screen takes selectedTab and onSelectTab and draws its own tabs through RoomScaffold. Routes live in ui/shell/, one file per area: edit only your own. Add strings only next to your own feature's block. Do not edit ui/room or ui/home: if a part is missing or wrong, write a private one in your package and note it, so it can be lifted into ui/room later.
Glass, paper-grain and dock code: just stop using it in your files. Do not delete shared files; the final clean-up does that.
Keep every testTag that a test uses (FEATURES.md Part F) and carry the other tags over to the equivalent new control. Tests that assert the old look may be updated; tests that assert behaviour may not.
Keep ViewModels as they are unless the brief needs new data; new data derives from existing flows, off the main thread.
