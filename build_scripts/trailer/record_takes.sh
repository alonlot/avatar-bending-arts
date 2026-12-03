#!/usr/bin/env bash
# Records every take the trailer shot list uses, with the trailer meadow (no test-arena markers),
# at 1920x1080. Takes land in run/showcase/. Then run make_shotlist.py and build_trailer.py.
# The in-game command line is limited to 256 characters, so abilities are recorded per element.
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/../.."
export AVATARBENDING_SHOWCASE_TRAILER=1 SHOWCASE_WIDTH=1920 SHOWCASE_HEIGHT=1080
# v3 (cinematic): TRAILER_V3=1 adds the per-element sets and the keyframed camera paths.
if [ "${TRAILER_V3:-0}" = "1" ]; then
  export AVATARBENDING_SHOWCASE_SET=element AVATARBENDING_SHOWCASE_CAMPATH="$PWD/build_scripts/trailer/campaths.json"
fi
REC=build_scripts/showcase/run_showcase.sh
# Ability takes: only the variants the shot list cuts from (family/variant_hold).
ONLY=""
for e in lightning/primary fire_stream/primary blazing_ring/primary jet_propulsion/primary fire_whip/primary \
         fire_breathing/modifier water_whip/primary water_shield/modifier water_spout/primary water_spout/shift \
         ice_prison/shift water_cloak/modifier earth_wall/primary rock_column/primary earthquake_stomp/primary \
         metalbending/primary earth_wave/primary earth_wave/modifier lavabending/primary sand_spout/primary fireball_barrage/primary air_scooter/primary tornado/primary \
         air_blast/primary air_ball/primary air_spout/primary directed_funnel/primary; do
  ONLY="$ONLY,${e}_tap,${e}_full"
done
export SHOWCASE_ONLY="${ONLY#,}" SHOWCASE_RENDER_DISTANCE=8
rc=0
for T in lightning,fire_stream,blazing_ring,jet_propulsion,fire_whip,fire_breathing,fireball_barrage \
         water_whip,water_shield,water_spout,ice_prison,water_cloak \
         earth_wall,rock_column,earthquake_stomp,metalbending,earth_wave,lavabending,sand_spout \
         air_scooter,tornado,air_blast,air_ball,air_spout,directed_funnel; do
  "$REC" "$T" || rc=1
done
unset SHOWCASE_ONLY
export SHOWCASE_RENDER_DISTANCE=12
"$REC" scene:trailer_view_omashu,scene:trailer_view_omashu_close,scene:trailer_view_summit_temple_close,scene:trailer_view_caldera_town,scene:trailer_view_earth_rumble,scene:water_view_agna_qela || rc=1
export SHOWCASE_RENDER_DISTANCE=8
"$REC" scene:avatar_state,scene:npc_fight,scene:npc_fight_water,scene:npc_teach || rc=1
"$REC" creature:flying_bison:ride || rc=1
"$REC" air_glider || rc=1
exit $rc
