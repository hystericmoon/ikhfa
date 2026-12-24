# Rooms parts, `com.example.ui.room` (every part takes its colours from the ground it stands on)
Scaffold: `RoomScaffold(Room.QURAN, title, onBack, status=, onStatusClick=, actions={}, art={ RoomArt(Room.QURAN) }, signature={}, tabs=listOf(RoomTab("Surahs","tag")), selectedTab=t, onTabSelected={t=it}, bottomBar={}) { tab -> LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp)) {} }`
  Options: `largeTitle=false` (title in icon row: Reader, Memorize, Practice, Search), `titleContent={}` (search field / range button), `fullColor=true`, `swipeable=false`, `headerVisible=false`, `headerState.expand()/collapse()`. It handles all insets; no dock, no extra padding.
Tone: `val tone = rememberRoomTone(Room.HADITH)` (card, ink, main, disc, shade, gold); in a room `LocalRoomTone.current`; `roomColors()` (ink, muted, accent, lifted, hairline, outline, gold); `roomPaper()`; `RoomType.Title/Heading/RowTitle/Body/Small`
Icons: `Icon(RoomIcons.Tafsir, label)`; Back Search Save SaveFilled Play Pause Stop Next Previous Mic Tafsir Note Edit Voice TextSize Listen Queue Eye Check Salah Map Download Settings Close More Add Repeat Delete Share Copy Calendar Filter Info ChevronDown ChevronEnd
Gem number: `GemNumber(12, GemState.LEARNING)`; `gemStateLabel(state)` for spokenLabel text
Gem dots: `GemDots(filled = 6, total = 10)` (a bar past 10; `label=` to reword speech)
Gem: `Gem(28.dp, color, second = gold, ring = ink)` (decorative; `GemShape` to clip; `DrawScope.drawGem(color, center, side, stroke)`)
Switch row: `RoomSwitchRow("Card motion", on, { on = it }, supporting = "Pictures drift")`; bare `GemSwitch(on, onChange)`
Button: `RoomButton("Finish", onClick, Modifier.fillMaxWidth(), RoomButtonStyle.PRIMARY, icon = RoomIcons.Check, loading = false, enabled = true)` (SECONDARY, TEXT)
Buttons side by side: `RoomButtonRow(Modifier.padding(20.dp), leading = { RoomPlayButton(...) }) { RoomButton(..); RoomButton(..) }` (stacks at large text; use it, not Row+weight)
Icon button: `RoomIconButton(RoomIcons.Save, "Saved ayat", onClick, selected = null)`
Play: `RoomPlayButton(playing, onClick, "Play", loading = false)`
Choice: `RoomChoice(listOf("English","Indonesia"), selected, { i -> }, testTags = listOf("lang_en","lang_id"))`
Slider: `RoomSlider(speed, { speed = it }, label = "Speed", valueRange = 0.5f..2f, steps = 5, valueText = "1x")`
Text field: `RoomTextField(q, { q = it }, placeholder = "Search", large = true, leadingIcon = RoomIcons.Search, onClear = { q = "" }, focusRequester = fr)` (label=, error=)
Row: `RoomRow("Al-Baqara", onClick = {}, supporting = "The Cow, 286 ayat", leading = { GemNumber(2, state) }, trailing = { Arabic }, progress = .4f)` (checked=, spokenLabel=, onLongClick=, below={})
Heading: `RoomHeading("This week", actionLabel = "Edit", onAction = {})` (brings its own top space)
Menu: `RoomMenu(listOf(RoomMenuItem("Listen queue", RoomIcons.Queue, "queue_tag") { open() }))`
Chip: `RoomChip("Juz 29", onRemove = {})`;  Progress: `RoomProgress(0.4f, label = "40 percent")`
Tabs alone (in a sheet): `RoomTabs(tabs, selected, { })`
Sheet: `RoomSheet(onDismiss, "Choose a range", scrollable = true, action = { RoomButton("Start", go, Modifier.fillMaxWidth()) }) { content }`
Dialog (destructive or metered only): `RoomDialog(onDismiss, "Delete download?", "Delete", onDelete, text = "4 MB.", destructive = true)`
States: `RoomEmpty("Nothing saved yet", actionLabel = "Open Quran", onAction = {})`; `RoomLoading()`; `RoomError("Could not load.", onRetry = {})`; `RoomMark(size = 96.dp)`
Juz strip: `JuzStrip(juzStrengths, current = juz, onJuzChange = { scrollToJuz(it) })` (in `signature`; testTag "juz_strip")
Juz flower: `JuzFlower(juzStrengths, Modifier.size(272.dp)) { Column { ... } }` (30-petal flower with empty centre ring; shares geometry with Home art)
Motion: `rememberReducedMotion()`
