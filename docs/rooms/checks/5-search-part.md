# Task 5 Verification: Search

Line-by-line check against `docs/rooms/FEATURES.md` section 2.

## Section 2: Unified Search (`ui/search/*`, `ui/shell/HadithRoutes.kt`)

| Feature / State in FEATURES.md | Where it lives now |
|---|---|
| Top bar "Search & Topics" and back (`unified_search_back_btn`) | Neutral `RoomScaffold`; back button and the title "Search" sit in `titleContent`. Pressing the title brings the query field back after scrolling |
| Search field (`unified_search_input`) | Large `RoomTextField` in the header. Focus and keyboard on first visit with a blank query only; keyboard Search key hides it. Placeholder is now short ("Word or 2:255"); the longer examples stay in the no-results hint |
| Scope tabs (`search_scope_{all,quran,hadith,notes,topics}`) | Room tabs with Tab role and selection; no swiping (one scope in state at a time) |
| `search_scope_row` tag | **Not placed**: the scaffold's tab row takes no modifier. No test used it |
| Filters button with count (`search_filter_button`) | Header action; number shown and spoken "Filters, N active"; only in All, Quran and Hadith |
| Removable active filters (`search_facets_row`, `search_active_*`) | `RoomChip`s above the results. The row is there only when a filter is on |
| Indexing | `RoomLoading`, header stays |
| Searching with nothing to show yet | `RoomLoading` labelled "Searching" |
| Curated topics (`topic_card_<id>`) | Flat rows: title, subtitle, ayah count, expanded or collapsed spoken; preview ayat inline in the Quran result style |
| Topics query that matches no topic | "No results" (before: a bare heading) |
| Facet browse line | Quiet line above the results |
| No results, with "Clear all" when filtered | `RoomEmpty` |
| Notes empty | `RoomEmpty` "No notes yet" with its hint |
| Quran hits, Read and Recite, juz | Flat result: "Al-Baqara 2:153, juz 2", Arabic drawn as before, translation. Tap reads; mic button and custom actions recite (`search_quran_hit_<s>_<a>`, `search_recite_<s>_<a>`) |
| Hadith hits (`search_hadith_hit_<id>`) | One node: title, "source, grade", snippet |
| Six Books hits and "See all" (`search_books_see_all`) | Heading with action, then `HadithEntryCard` (unchanged signature) |
| Note hits | "Your note on Al-Mulk 67:2" and the note; tap reads (`search_note_hit_<s>_<a>`) |
| Section headings with counts | "Quran (N)" and so on, marked as headings |
| Filter sheet (`search_filter_sheet`, `search_filter_sheet_content`) | `RoomSheet` "Filters"; scope labels when both apply |
| Juz All + 1 to 30 (`search_facet_juz*`) | "All" bar and a grid of 48dp radio cells; selected is filled, ringed and bold |
| Revealed, Memorization, Collection, Grade (`search_facet_*`) | Wrapping radio buttons, filled and ticked (private `SearchChoice`, because `RoomChoice` broke "Medinan" across two lines) |
| Offline only (`search_facet_offline`) | `RoomSwitchRow` |
| "Clear all", "Show N results" (`search_clear_filters_btn`, `search_filter_show`) | Pinned `RoomButtonRow` |

## New
- Match marks: `SearchHighlights.kt`. Translation, hadith and note text get a gold wash and bold. On Quran text the wash and underline are painted behind the unchanged text, placed by word position.
- No books downloaded: a line and "Open Six Books" (`search_no_books`, `search_open_six_books`) in the Hadith scope, and under All beside other results (not on the All no-results screen).
- `QuranSearchHit.matchWords` added so marks can be mapped. Search behaviour is unchanged.

## Private parts that could move to `ui/room`
`SearchFilterButton` (icon button with a number), `SearchChoice`, `SearchHeading` (heading with a tagged action), the placeholder colour override (on a room colour `muted` equals `ink`, so placeholders look typed).
