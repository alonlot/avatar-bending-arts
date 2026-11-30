#!/usr/bin/env bash
# In-game evidence photos for gear (dev only): runs the client headless with a scene file
# (see verification/gearphoto/GearPhoto.java for the scene language) and copies the screenshots.
#
#   build_scripts/water/gear_photo.sh SCENE_FILE OUT_DIR
#
# Counts as ONE Gradle build for the "two builds at once" rule.
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SCENE="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
OUT="$2"
DISP="${GEARPHOTO_DISPLAY:-:98}"
mkdir -p "$OUT" "$ROOT/run"
DNUM="${DISP#:}"
if ! [ -S "/tmp/.X11-unix/X$DNUM" ]; then
    Xvfb "$DISP" -screen 0 1600x900x24 -nolisten tcp >/dev/null 2>&1 &
    XVFB=$!
    trap 'kill $XVFB 2>/dev/null' EXIT
    sleep 1
fi
OPTS="$ROOT/run/options.txt"
touch "$OPTS"
for kv in "pauseOnLostFocus:false" "guiScale:2" "renderDistance:6" "fov:0.0" "onboardAccessibility:false" "tutorialStep:none" "skipMultiplayerWarning:true"; do
    k="${kv%%:*}"; grep -v "^$k:" "$OPTS" > "$OPTS.tmp"; mv "$OPTS.tmp" "$OPTS"; echo "$kv" >> "$OPTS"
done
rm -rf "$ROOT/run/screenshots"
cd "$ROOT"
JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Davatarbending.gearphoto=$SCENE" DISPLAY="$DISP" \
    LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe \
    timeout "${GEARPHOTO_TIMEOUT:-1500}" ./gradlew runClient --console=plain -q > "$OUT/_client.log" 2>&1
echo "client exit $?"
cp "$ROOT"/run/screenshots/*.png "$OUT"/ 2>/dev/null
ls "$OUT"
