# Building the liquid glass

The owner picked the tall swipe cards and asked for the glass in the app (25 December 2026). Look: `GLASS.md` and its pictures. This file is the engineering design. Layouts, copy and behaviour of the rooms stay; the surface changes.

## The main idea: glass over a picture does not blur live
A page's picture never changes while it is on screen, so its blurred version is made once, with the drawing. A card draws the part of that small blurred picture that lies behind it, then its tint, then its rim. That costs about as much as a flat card and works on every Android version. On Android 13+ a shader also bends the picture at the card's edge.

Live blur (`ui/components/OpticalGlassSurface.kt` with a recorded layer) is only for bars that float over moving content: the reader's bars and a room's floating bottom bar.

## Packages
- `ui/art`: draws the five drawings (`RoomDrawing`), in every palette. Port of `source/art.js`. Each level has a `Flute` (`Flutes.kt`): the rib a point lies in and the way across it, so `Painter.ribs()` bends the light along the shape. Data drives them: 30 petals are the 30 juz, six spines are the Six Books.
- `ui/glass`: `GlassScene` (what is behind), `GlassRole` and `glassColors()` (tint, rim, text colours), `Modifier.glass()`, `GlassTier`.
- `ui/room`: the parts. They use `ui/glass`; screens do not call it directly except for a one-off card.

## Tiers
| Tier | When | What |
|---|---|---|
| LENS | Android 13+ | Bent and frosted |
| FROST | older | Frosted, no bend |
| SOLID | Glass switched off in Settings, or Battery Saver | Opaque theme colour, thin edge, same layout |

Live bars on Android 11 and older have no blur, so they are solid.

## Contrast rule
`glassColors()` starts from the tint strengths in `GLASS.md` and raises each one until the text on it reaches 4.5:1 over the darkest and lightest colours a drawing can put behind it (`drawingExtremes`). So contrast holds in all 11 palettes by construction, and a test checks it.
Bare text never lies on a drawing. Whatever a tab shows first goes in a card.
