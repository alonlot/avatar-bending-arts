#!/usr/bin/env bash
# Export every preview template and render the named tiled views (lane air-world).
#   build_scripts/air/render_views.sh <out_dir> <tiles_name> "<yaw> <pitch> <dist> <suffix>" ...
set -e
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
S="$ROOT/.claude/skills/rendering-minecraft-structures"
OUT="$1"; NAME="$2"; shift 2
python3 "$S/textured/export_assets.py" "$ROOT"/build/air_preview/*.nbt \
  --jar ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar \
  --mod "$ROOT/src/main/resources/assets/avatarbending" --mod-namespace avatarbending >/dev/null 2>&1
for v in "$@"; do
  set -- $v
  python3 "$ROOT/build_scripts/air/render_tiles.py" "$NAME" --out "$OUT" --yaw "$1" --pitch "$2" \
    --dist "$3" --suffix "$4" 2>&1 | tail -1
done
