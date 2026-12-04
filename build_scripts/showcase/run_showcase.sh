#!/usr/bin/env bash
# Ability recorder, unattended: records every take of <target> and builds the media.
#
#   build_scripts/showcase/run_showcase.sh [target]
#
# target: all | an element (fire) | an ability id (avatarbending:fire_fists, or fire_fists; a
# variant id records only that variant) | a comma list of those. Default: all.
#
# Starts Xvfb on $SHOWCASE_DISPLAY (default :97) unless something already serves that display,
# writes run-showcase/options.txt, runs `./gradlew runShowcase -Pshowcase=<target>` with software
# GL (the client opens or creates the superflat world "showcase", runs /bending showcase <target>,
# records to run/showcase/ and quits), then runs make_media.py on the takes of this run.
# Exit code: 0 when every take recorded and the media were built, non-zero otherwise.
#
# Environment:
#   SHOWCASE_DISPLAY      X display (default :97)
#   SHOWCASE_TIMEOUT      seconds before the game is killed (default 7200)
#   SHOWCASE_GRADLE_LOCK  if set, gradle runs under `flock $SHOWCASE_GRADLE_LOCK` (shared machines)
#   SHOWCASE_WIDTH / SHOWCASE_HEIGHT   window size (default 1280x720)
#   SHOWCASE_LOCKSTEP     true (default) | false (wall-clock capture, for measuring)
#   SHOWCASE_FPT          frames rendered per game tick under lockstep (default 3)
#   SHOWCASE_CAMERA       camera override "rx,uy,fz,lookRx,lookUy,lookFz,vfov" (caster frame)
#   SHOWCASE_HITSTOP      hit-stop ticks 0-3 for the run (default 2 when the target names a duel, else the player config)
#   SHOWCASE_SKIP_MEDIA   1 to skip make_media.py
#   SHOWCASE_RENDER_DISTANCE  client render distance in chunks (default 6); simulationDistance follows as
#                         min(it, 12) when it is above 6, else stays 5 (scenes may still raise it themselves)
#   AVATARBENDING_SHOWCASE_TRAILER=1  trailer look: grass meadow arena with plants and trees instead of the
#                         test lab (scale marks, rim, pillars); AVATARBENDING_SHOWCASE_NIGHT=1 stages midnight
#   AVATARBENDING_SHOWCASE_SET=element  (with TRAILER=1) per-element sets and light: fire dusk, water snow, earth canyon, air temple
#   AVATARBENDING_SHOWCASE_CAMPATH=file.json  keyframed camera per take, see build_scripts/trailer/campaths_example.json
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
TARGET="${1:-all}"
DISP="${SHOWCASE_DISPLAY:-:97}"
TIMEOUT="${SHOWCASE_TIMEOUT:-7200}"
WIDTH="${SHOWCASE_WIDTH:-1280}"
HEIGHT="${SHOWCASE_HEIGHT:-720}"
OUT="$ROOT/run/showcase"
GAME_DIR="$ROOT/run-showcase"
LOG_DIR="$OUT/_logs"
mkdir -p "$OUT" "$GAME_DIR" "$LOG_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/run-$STAMP.log"

say() { echo "[run_showcase] $*"; }

XVFB_PID=""
GAME_PGID=""
cleanup() {
    if [ -n "$GAME_PGID" ] && kill -0 "$GAME_PGID" 2>/dev/null; then
        kill -TERM -- "-$GAME_PGID" 2>/dev/null; sleep 5; kill -KILL -- "-$GAME_PGID" 2>/dev/null
    fi
    if [ -n "$XVFB_PID" ]; then kill "$XVFB_PID" 2>/dev/null; fi
}
trap cleanup EXIT

# --- X server -----------------------------------------------------------------------------------
DNUM="${DISP#:}"
if [ -S "/tmp/.X11-unix/X$DNUM" ] && [ -f "/tmp/.X$DNUM-lock" ] && kill -0 "$(tr -d ' ' < "/tmp/.X$DNUM-lock")" 2>/dev/null; then
    say "display $DISP already served (pid $(tr -d ' ' < "/tmp/.X$DNUM-lock")); reusing it"
else
    rm -f "/tmp/.X$DNUM-lock" "/tmp/.X11-unix/X$DNUM"
    Xvfb "$DISP" -screen 0 1920x1080x24 -nolisten tcp >"$LOG_DIR/xvfb-$STAMP.log" 2>&1 &
    XVFB_PID=$!
    for _ in $(seq 1 50); do [ -S "/tmp/.X11-unix/X$DNUM" ] && break; sleep 0.1; done
    if ! kill -0 "$XVFB_PID" 2>/dev/null; then say "Xvfb failed to start on $DISP"; exit 3; fi
    say "started Xvfb on $DISP (pid $XVFB_PID)"
fi

# --- options.txt (merged: keys below win, anything else the file has is kept) --------------------
python3 - "$GAME_DIR/options.txt" "${SHOWCASE_RENDER_DISTANCE:-6}" <<'PY'
import sys, os
path = sys.argv[1]
rd = int(sys.argv[2])
want = {
    "pauseOnLostFocus": "false", "onboardAccessibility": "false", "tutorialStep": "none",
    "skipMultiplayerWarning": "true", "joinedFirstServer": "true", "narrator": "0",
    "soundCategory_master": "0.0", "renderDistance": str(rd), "simulationDistance": str(min(rd, 12) if rd > 6 else 5),
    "guiScale": "2", "maxFps": "260", "enableVsync": "false", "bobView": "false",
    "graphicsMode": "1", "renderClouds": "\"false\"", "particles": "0", "autoJump": "false",
    "toggleCrouch": "false", "toggleSprint": "false", "fullscreen": "false",
    "hideServerAddress": "true", "realmsNotifications": "false",
}
lines, seen = [], set()
if os.path.exists(path):
    for line in open(path, encoding="utf-8"):
        key = line.split(":", 1)[0]
        if key in want:
            lines.append(f"{key}:{want[key]}\n"); seen.add(key)
        else:
            lines.append(line if line.endswith("\n") else line + "\n")
for k, v in want.items():
    if k not in seen:
        lines.append(f"{k}:{v}\n")
open(path, "w", encoding="utf-8").writelines(lines)
PY

# --- the game -----------------------------------------------------------------------------------
rm -f "$OUT/_status.json"
GRADLE=(./gradlew runShowcase "-Pshowcase=$TARGET" "-PshowcaseWidth=$WIDTH" "-PshowcaseHeight=$HEIGHT"
        "-PshowcaseLockstep=${SHOWCASE_LOCKSTEP:-true}" "-PshowcaseFpt=${SHOWCASE_FPT:-3}"
        --console=plain --max-workers=2)
if [ -n "${SHOWCASE_CAMERA:-}" ]; then GRADLE+=("-PshowcaseCamera=$SHOWCASE_CAMERA"); fi
if [ -n "${SHOWCASE_ONLY:-}" ]; then GRADLE+=("-PshowcaseOnly=$SHOWCASE_ONLY"); fi # e.g. air_blades/primary_tap,breath_of_wind/primary_full
# Hit-stop (client config hitStopTicks, default 0 for players) is 2 ticks for duel recordings only; SHOWCASE_HITSTOP overrides.
HITSTOP="${SHOWCASE_HITSTOP:-}"
if [ -z "$HITSTOP" ]; then case "$TARGET" in *duel*) HITSTOP=2 ;; esac; fi
if [ -n "$HITSTOP" ]; then GRADLE+=("-PshowcaseHitStop=$HITSTOP"); fi
if [ -n "${SHOWCASE_GRADLE_LOCK:-}" ]; then GRADLE=(flock "$SHOWCASE_GRADLE_LOCK" "${GRADLE[@]}"); fi

say "target=$TARGET display=$DISP window=${WIDTH}x$HEIGHT log=$LOG"
START=$(date +%s)
(
    cd "$ROOT" || exit 1
    export DISPLAY="$DISP" LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe
    exec setsid "${GRADLE[@]}"
) >"$LOG" 2>&1 &
GAME_PGID=$!
while kill -0 "$GAME_PGID" 2>/dev/null; do
    if [ $(( $(date +%s) - START )) -gt "$TIMEOUT" ]; then
        say "timed out after ${TIMEOUT}s; killing the game"
        kill -TERM -- "-$GAME_PGID" 2>/dev/null; sleep 10; kill -KILL -- "-$GAME_PGID" 2>/dev/null
        break
    fi
    sleep 5
done
wait "$GAME_PGID"; GAME_RC=$?
GAME_PGID=""
say "game exited with $GAME_RC after $(( $(date +%s) - START ))s"
grep -E '\[showcase\]' "$LOG" | sed 's/^/    /' | tail -n 200

if [ ! -f "$OUT/_status.json" ]; then
    say "FAILED: no $OUT/_status.json (the run did not finish; see $LOG)"
    exit 4
fi
STATUS_OK=$(python3 -c 'import json,sys; print("yes" if json.load(open(sys.argv[1]))["ok"] else "no")' "$OUT/_status.json")
cp "$OUT/_status.json" "$LOG_DIR/status-$STAMP.json"

MEDIA_RC=0
if [ "${SHOWCASE_SKIP_MEDIA:-0}" != "1" ]; then
    python3 "$ROOT/build_scripts/showcase/make_media.py" "$OUT" --status "$OUT/_status.json"
    MEDIA_RC=$?
fi

if [ "$STATUS_OK" != "yes" ]; then say "FAILED: some takes did not record (see $OUT/_status.json)"; exit 5; fi
if [ "$MEDIA_RC" != "0" ]; then say "FAILED: make_media.py exited $MEDIA_RC"; exit 6; fi
say "done: $OUT"
exit 0
