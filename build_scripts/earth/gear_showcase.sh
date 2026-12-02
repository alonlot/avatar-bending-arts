#!/usr/bin/env bash
# Renders screenshots of equipment in the real game client, headless.
#
#   build_scripts/earth/gear_showcase.sh <scene-file> <out-dir>
#
# Starts Xvfb :99 if needed, runs `./gradlew runClient` with the GearShowcase harness enabled
# (client/earth/dev/GearShowcase.java: fresh superflat creative world, scene directives, PNG shots),
# kills the client if the scene has not quit within GEAR_SHOWCASE_TIMEOUT seconds (default 900),
# then tiles every shot into <out-dir>/contact.jpg. The client log is <out-dir>/client.log.
set -euo pipefail

if [ $# -ne 2 ]; then
    echo "usage: $0 <scene-file> <out-dir>" >&2
    exit 2
fi
SCENE="$(realpath "$1")"
mkdir -p "$2"
OUT="$(realpath "$2")"
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
TIMEOUT="${GEAR_SHOWCASE_TIMEOUT:-900}"
[ -f "$SCENE" ] || { echo "scene not found: $SCENE" >&2; exit 2; }

rm -f "$OUT"/*.png "$OUT/contact.jpg"

if ! pgrep -f "Xvfb :99" >/dev/null; then
    # close every inherited fd (flock's lock fd) so the long-lived server cannot hold a caller's lock
    setsid Xvfb :99 -screen 0 1280x720x24 >/dev/null 2>&1 3<&- 4<&- 5<&- 6<&- 7<&- 8<&- 9<&- &
    sleep 2
fi

cd "$ROOT"
LOG="$OUT/client.log"
echo "gear_showcase: scene $SCENE -> $OUT (log $LOG, timeout ${TIMEOUT}s)"
start=$(date +%s)
DISPLAY=:99 LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe setsid ./gradlew runClient --console=plain \
    "-PgearShowcase=$SCENE" "-PgearShowcaseOut=$OUT" >"$LOG" 2>&1 &
pid=$!
timed_out=0
while kill -0 "$pid" 2>/dev/null; do
    if [ $(( $(date +%s) - start )) -ge "$TIMEOUT" ]; then
        echo "gear_showcase: timed out after ${TIMEOUT}s, killing the client" >&2
        timed_out=1
        kill -- "-$pid" 2>/dev/null || true
        pkill -f "avatarbending.gearShowcase=$SCENE" 2>/dev/null || true
        sleep 5
        kill -9 -- "-$pid" 2>/dev/null || true
        pkill -9 -f "avatarbending.gearShowcase=$SCENE" 2>/dev/null || true
        break
    fi
    sleep 5
done
wait "$pid" 2>/dev/null || true
echo "gear_showcase: client ran $(( $(date +%s) - start ))s"
grep -F "[GearShowcase]" "$LOG" | sed 's/^.*\[GearShowcase\] /  /' || true

shopt -s nullglob
shots=("$OUT"/*.png)
if [ ${#shots[@]} -eq 0 ]; then
    echo "gear_showcase: no shots were written (see $LOG)" >&2
    exit 1
fi

python3 - "$OUT" <<'PY'
import sys, os, math
from PIL import Image, ImageDraw, ImageFont
out = sys.argv[1]
names = sorted((f for f in os.listdir(out) if f.endswith(".png")),
               key=lambda f: os.path.getmtime(os.path.join(out, f)))
cols = 1 if len(names) == 1 else 2 if len(names) <= 4 else 3
tile_w = 1600 // cols
imgs = []
for n in names:
    im = Image.open(os.path.join(out, n)).convert("RGB")
    imgs.append((n[:-4], im.resize((tile_w, round(im.height * tile_w / im.width)))))
tile_h = max(im.height for _, im in imgs)
label_h = 24
rows = math.ceil(len(imgs) / cols)
sheet = Image.new("RGB", (tile_w * cols, (tile_h + label_h) * rows), (24, 24, 24))
draw = ImageDraw.Draw(sheet)
try:
    font = ImageFont.truetype("DejaVuSans.ttf", 16)
except OSError:
    font = ImageFont.load_default()
for i, (name, im) in enumerate(imgs):
    x, y = (i % cols) * tile_w, (i // cols) * (tile_h + label_h)
    draw.text((x + 6, y + 3), name, fill=(235, 235, 235), font=font)
    sheet.paste(im, (x, y + label_h))
sheet.save(os.path.join(out, "contact.jpg"), quality=80)
print(f"gear_showcase: {len(imgs)} shots -> {os.path.join(out, 'contact.jpg')} ({sheet.width}x{sheet.height})")
PY
[ "$timed_out" -eq 0 ] || exit 3
