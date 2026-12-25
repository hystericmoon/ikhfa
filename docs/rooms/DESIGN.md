# Rooms on glass: design spec for every screen (approved by the owner)
Pictures: `glass/1-home.jpg` to `4-reader-settings-solid.jpg`. Engineering: `glass/BUILD.md`. Parts and how to call them: `PARTS.md`. Everything the app does: `FEATURES.md`. NOTHING in that list may be lost: every feature, state and testTag used by tests stays reachable.
The flat mock-up (`mockup/`, `shots/`) came first. Use it for layout only; its surfaces are out of date.

## Idea
A Home card opens into its room: same drawing, one signature object. The page is a soft glow, the drawing hangs at the top, and glass cards lie over it. Places are tabs, actions are buttons. No dock, no navigation rail, no Material icons.
Ikhfa's own touch: the five drawings, the gem as marker, and gold as light only.

## Page and drawings
Page = theme background with two soft glows of the primary colour.

| Drawing | Rooms | Data it shows |
|---|---|---|
| Nun: the logo's letter with a large gem | Home's Today card, last onboarding page | none |
| Mushaf: one open book | Quran list, Settings, neutral rooms | none |
| Rosette: a flower of three layers | Memorize | 30 petals are the 30 juz, lit when memorized |
| Voice: five bars | Practice, Commute | none |
| Books: six plain spines | Hadith | the spines are the Six Books, gold when on the phone. The card or panel says it in words too |

No drawing: Search, the Recite session, reading display. The reader has its own chrome.
**One simple shape each, seen whole.** The fluted ribs follow the shape: rings round the nun and inside the bars, lines along the book's pages, rays in the flower, upright only on the spines. Never one straight grid over everything.
On a phone held upright a drawing ends under a card, never as a scrap in the gap between two.

A drawing scrolls with the page and is decoration to a screen reader. **Bare text never lies on a drawing.** Whatever a tab shows first goes in a card.

## Glass
| Role | For |
|---|---|
| CARD | Groups, rows, the title panel |
| HERO | One main card per screen at most, in the main colour |
| BUTTON | Round buttons, chips, choices not chosen |
| TRACK, THUMB | Tabs and radio rows: the bed and the chosen one |
| MAIN | The main action on a HERO card or a floating bar |
| FLOAT, FLOAT_HERO | Bars over moving content |
| CLEAR | Drawings only, never text |

- Glass over a picture shows a ready-made blurred copy. Only floating bars blur live.
- Android 13 and later bend the edge, older versions only frost. With the Glass switch off or Battery Saver on, every surface is solid and the layout is the same. Floating bars are also solid on Android 11 and older.
- Never put glass, tint or blur over Quran text.
- Do not nest a CARD in a CARD. Inside a card use BUTTON, TRACK or bare rows.

## Colour
Theme colours only, never raw hex, in all 11 palettes, light and dark. Read ink with `roomColors()`; it follows the glass it stands on. Tint strength is solved so text reaches 4.5:1 over the darkest and lightest thing a drawing can put behind it. Text on glass uses ink or muted; the accent is for text buttons and marks. Gold is decoration: never text, never the only sign of a state.

## Shapes, sizes, type
| Thing | Size |
|---|---|
| Card, group of rows, title panel | radius 28 |
| Home card | radius 38, at most 326 wide |
| Tab bed / chosen tab | radius 24 / 20, 48 high or more |
| Button | 52 high, radius 26 |
| Icon button | 40 round in a 48 target |
| Play | 64 round |
| Floating bar | 72 high, radius 36 |
| Row in a card | 72 high or more |
| Sheet | radius 32 on top |
| Page sides / inside a card | 16 / 20 |
| Content on a tablet | 720 wide, centred |

All heights are minimums. Nothing around text has a fixed height.
Type (`RoomType`, size/line): Title 36/40, Heading 20/26, RowTitle 18/23, Button 16/21, Body 15/22, Tab 15/20, Small 14/20, Action 13/18. Nothing smaller than 13.
**The gem** is a square rotated 33 degrees with 16% corners. It marks the chosen tab, the ayah or surah number (outline = not started, half filled = learning, solid = known), progress, the switch thumb and a slip. State is always shape plus spoken text.

## Header and scrolling
Icon row (back at the start, at most two or three actions at the end), then one glass panel: title, one status line, optional signature, tabs. On scroll it shrinks to one row with the title, and the tabs stay. Content fades out under it.
Tabs are text on a glass bed. When they do not fit they wrap onto more rows from 1.3x text, because a hidden tab is easy to miss, and scroll sideways at normal text and in short windows. Pages can be swiped except where a tab has its own sideways gesture.
Motion stops when the system's animations are off. Drawing is edge to edge; the scaffold handles all insets.

## Large text and short windows
From 1.3x text, choices take their own width, side-by-side buttons stack and bars may become two lines. No word is split. In a window shorter than 480dp, give the height to the content: bars go to one row and controls step aside.

## Rooms
HOME. Five tall cards you swipe: Today, Quran, Memorize, Practice, Hadith. The drawing fills the card, the words lie on a glass sheet over its lower edge. Neighbours peek in. Gems below show the place. Today is the main-colour card.
QURAN LIST. Status "Last read Al-Baqara 2:255". Actions: search, saved ayat, More (Listen queue, Reading display). Signature: the juz strip, 30 bars that act as ONE slider (TalkBack setProgress and "Juz 18"): tall solid = memorized, mid = started, short = untouched, current = gold with an ink outline and a label. Rows in one card: gem number, name, "The Cow, 286 ayat", Arabic name; the line under a row fills to the memorized share. A floating Continue bar goes back to the last ayah read. While something plays, the player takes its place. In a short window or from 1.3x text the player is one row with a thin progress line; a chevron opens the rest when the width is small.
READER. Glass on the controls only, calm. Actions: mushaf or list, Aa, More (saved ayat, settings). An ayah is Arabic and translation, nothing else. Tapping it lifts it and shows Play, Mark, Save, Tafsir, More. A quiet line under the translation shows "Saved", "Note", "3 similar". TalkBack: an ayah is one item with custom actions. Bottom bar: Play, Recite, Commute.
MUSHAF PAGE. The page is drawn exactly as printed. Controls are one quiet row that hides on tap. A page too short for 15 readable lines scrolls and shows a mark on its frame. In a window shorter than 480dp the page opens alone; a tap on the margin or on the round button brings the controls, which lie over the page and move no word.
MEMORIZE. Tabs Today, Plans, Weak spots, Map. The rosette shows the 30 juz, the status says how many. Today: next passage due, goal as gems (a bar past 10), the week with its rest day, and how things settle (New, Recent, Settled). Map: 604 pages and 16 weeks of activity.
PRACTICE. Tabs Recite, Salah, Commute. The setup is a sentence on the main-colour card: "Recite [Al-Mulk] from ayah [1] to [5] and hide [the next words]". Each blank is a 48dp button that opens a sheet. The Indonesian sentence is written naturally, as one string with placeholders.
RECITE SESSION. No drawing. The range is the title and opens a sheet. Words not said yet are covered with ink bars and announced as "hidden word". Never draw over visible Quran text; a slip gem sits in the clear space below the word. Bottom: status, live level, "Show a word", "Finish".
SUMMARY. The passage with its slips, accuracy in large type, one main button "Repeat the weak ayat", then details.
COMMUTE. It is not an audio player: it listens while you recite and whispers the next word. Full main colour. Half the height is one tap zone, "Tap or shake for the next word". Below it one large start and stop button with a live level.
HADITH. Tabs Six Books, Essentials, Saved, Topics. Each of the Six Books is one row that opens, downloads or cancels. Removing a book is in its menu and asks first.
SEARCH. The query is the title. Tabs All, Quran, Hadith, Notes, Topics. Each result is a card, source line first, the match bold on gold. Cards sit 8 from the edge with 12 inside, so Quran lines keep the width they had before the glass.
SETTINGS. Tabs Look, Reciting, Audio, App. Every group is one card with its heading inside. Look: theme as three drawn scenes, the Glass switch, 11 palettes as two-tone gems with their names, language, reading display.
READING DISPLAY. Full screen, no drawing. The preview shows the real reading surface in a plain frame, pinned while the options scroll; in a short window or at 200% text it scrolls away. Changes apply at once. Tabs Text, Page, Tajweed, Translation.
ONBOARDING. Five pages: a drawing, a card with one line over its lower edge, gems as page marks, Skip always visible. The last page asks for the microphone and the daily goal; both can be skipped. Words scroll above the buttons, never under them. In a wide window the drawing stands beside the words.
UPDATE BAR. One slim bar below the screen, not over it. The screen gives up that height and gets it back when the bar is closed.
SHEETS AND DIALOGS. One `RoomSheet`: title, close, main action pinned at the bottom. Only destructive or metered steps are a dialog.
EMPTY, LOADING, ERROR. One drawing or mark, one plain line, one action. Loading keeps the header, and shows nothing under 300 ms.

## Copy
Plain, short, sentence case. No em dashes, no hype, no "studio", "smart", "adaptive". English and Indonesian for every string. Islamic terms in brackets after the plain word.

## Accessibility floor
Text 4.5:1, shapes and state 3:1, targets 48dp, headings marked, tabs and switches with their roles, one spoken label per control, counts with plurals. Usable at 200% text and in landscape, no names cut off, Arabic right to left with locale ar.

## Shell contract
Routes live in `ui/shell`, one file per area. A hub takes `selectedTab` and `onSelectTab` and draws its tabs through `RoomScaffold`. Keep every testTag a test uses (`FEATURES.md` Part F). A test may change only when the specified behaviour changed.
