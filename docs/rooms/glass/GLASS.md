# Liquid glass direction

State on 24 December 2026: mock-ups made, waiting for the owner's pick. No app code uses this yet.

The owner asked for Adwam's design system with Ikhfa's own touch, and liquid glass everywhere, like Adwam. This replaces the flat look in `../DESIGN.md`. The layouts, copy and behaviour of the rooms stay.

Pictures: `1-home.jpg`, `2-rooms.jpg`, `3-dark.jpg`, `4-reader-settings-solid.jpg`. Canvas: "Ikhfa on Adwam's design" (the owner's private artifact). Sources: `source/`.

## The look
- **Page:** base colour with two soft glows of the primary colour.
- **Art:** one large fluted-glass drawing per room, at the top of the page, behind the cards. It fades out at the bottom. The gold gem is the light source.
- **Cards:** see-through glass over the art. They frost it, bend it at the edge and let the gold through.
- **Controls:** round buttons, pills, the segmented control, search and floating bars are glass too.
- **Ikhfa's touch:** the nun drawing, the gem as marker, switch thumb and progress point, Indigo with gold as light only.
- **Reader:** glass on the controls only, with a calm lens. Never over the way Quran text is drawn, measured or coloured. The owner found the earlier reader glass too strong.

## Values used in the mock-ups
Tint alpha, blur (dp), lens height, lens amount.

| Part | Light | Dark |
|---|---|---|
| Card over art | near white .72, 6, 21, 26 | #181B30 .70, 6, 21, 26 |
| Main (indigo) card | #2E3A8C .78, 6, 21, 26 | #2F3A80 .74, 6, 21, 26 |
| Round button | white .62, 3, 9, 11 | #3C4478 .62, 3, 9, 11 |
| Search bar | white .60, 10, 21, 26 | #23284A .62, 10, 21, 26 |
| Reader bars | #FAFBFF .80, 12, 10, 8 | #20243C .80, 12, 10, 8 |
| Reader menu | #FAFBFF .84, 14, 14, 12 | #1E2238 .84, 14, 14, 12 |

In the app these colours must come from the theme, in all 11 palettes.

## Accessibility and speed
- Lowest text contrast measured against the pixels behind it is 4.6:1 in the Indigo mock-ups. The app needs a contrast test for every palette, as Adwam has.
- Text and icons on glass use `onSurface` and `onSurfaceVariant`, never the primary colour.
- Glass is solid on Android 11 and older, with Battery Saver, and when the owner's Glass switch is off. Android 12 gets blur without the lens.
- Blur and lens only on floating controls and on cards over art. Rows further down paint a tint and an edge. Adwam measured dropped frames when every card blurred while scrolling.

## Building it
- No new dependency. Start from `ui/components/OpticalGlassSurface.kt`, `IkhfaGlassChrome.kt`, `ReaderGlassBar.kt` and Haze, which are already here. So Task 7 must not delete them.
- Put the glass inside the `ui/room` parts, so every screen gets it without its own code.
- Draw the art off the main thread and cache it. It replaces `HomeCardArt.kt` and `RoomArt()`.
