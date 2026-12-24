#!/bin/bash
# Usage, from the repo root: bash docs/rooms/screenshots/shoot.sh HomeShot 'ShotHarnessLight'
#   1: file here without .kt.txt (HomeShot or GalleryShot), 2: test class pattern (default: all in it)
# Renders in a temporary copy, so the test file never lands in the repo. Needs ANDROID_HOME.
set -e
here=$(cd "$(dirname "$0")" && pwd); root=$(git -C "$here" rev-parse --show-toplevel)
tree=$(mktemp -d); export SHOT_DIR="$root/build/shots"; rm -rf "$SHOT_DIR"; mkdir -p "$SHOT_DIR"
(cd "$root" && git ls-files -z --cached --others --exclude-standard | tar --null -T - -cf -) | tar -xf - -C "$tree"
[ -f "$root/local.properties" ] && cp "$root/local.properties" "$tree/"
# The host renderer has no shader input called uContent.eval in this form.
f="$tree/app/src/main/java/com/example/ui/components/OpticalGlassSurface.kt"
[ -f "$f" ] && perl -pi -e 's/uContent\.eval\(/sample(uContent, /g' "$f"
cp "$here/$1.kt.txt" "$tree/app/src/test/java/com/example/$1.kt"
default='*ShotHarness*'; [ "$1" = GalleryShot ] && default='*GalleryShot*'
cd "$tree"; bash ./gradlew --max-workers=2 testDebugUnitTest -I "$here/forks.gradle" --rerun --tests "${2:-$default}"
ls "$SHOT_DIR"/*.png; rm -rf "$tree"
