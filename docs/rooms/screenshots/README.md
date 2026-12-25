# Screenshots without a phone

`bash docs/rooms/screenshots/shoot.sh HomeShot` draws the real Home; `GalleryShot` draws every shared part. `QuranTextShot` draws Quran text in the real reader, with tajweed and the font of your choice. PNGs land in `build/shots/`. Copy one of the two files to make a harness for a new screen.

The files end in `.txt` so they are never compiled into the app or its tests. Do not move them into `app/`.
The renderer cannot draw the glass shader, blur or a real launcher mask, and it says nothing about speed or touch.
In `GalleryShot`, glass is forced to FROST (or SOLID) with `LocalGlassTier`, and stand-in drawings come in through `LocalPictureOverride`.
