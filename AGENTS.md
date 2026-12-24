# Ikhfa: rules for coding agents

Android app (Kotlin, Jetpack Compose) for memorizing the Quran, with hadith. Read `docs/HANDOFF.md` first: it says where the work stands and what comes next.

## Must hold
- The app is pulled into Google AI Studio. Do not change Gradle files, dependencies, signing, Firebase, the secrets plugin, `metadata.json` or `.env.example`.
- Never commit hadith data, keystores, `.env`, `local.properties` or the screenshot test files.
- Never alter Quran text, or how it is measured, justified and coloured, as part of a design change.
- Do not merge to `main` unless the owner asks: it starts the release build.
- Every string goes in both `values/strings.xml` and `values-in/strings.xml` (Indonesian). Read it with `lString()`.
- Never skip or weaken a test to get it to pass. Change one only when the specified behaviour changed.

## Design
- The owner's newest direction is liquid glass: read `docs/rooms/glass/GLASS.md`. It changes the look, not the layouts, of `docs/rooms/DESIGN.md`.
- `docs/rooms/DESIGN.md` is the approved design. The root `DESIGN.md` describes an older Home and is out of date.
- Build screens from the parts in `ui/room` (`docs/rooms/PARTS.md`), not from the glass components.
- Colours come from the theme, never raw hex. It must work in all 11 palettes, light and dark.
- Text contrast 4.5:1, shapes and state 3:1, touch targets 48dp, state never by colour alone, usable at 200% text, one spoken label per control.
- Copy is plain, short, sentence case, with no em dashes and no hype.

## Checks
```
./gradlew testDebugUnitTest
KEYSTORE_PATH=... STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew assembleRelease
```
Any throwaway keystore works for a local release build. Do not edit files while Gradle runs. Look at screenshots of what you changed (`docs/rooms/screenshots/README.md`).
