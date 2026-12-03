# Trailer shot list: Avatar: Bending Arts (version 2)

Files: `avatar_bending_arts_trailer_1080p.mp4` (1920x1080, 30 fps, H.264 + AAC, 50.7 MB) and
`avatar_bending_arts_trailer_720p.mp4` (34.8 MB). Length 76.8 s (shots 76.2 s plus a 0.5 s fade in).
Loudness -16.0 LUFS integrated.

## Changes from version 1

- Every take re-recorded on dev with the RigAttachment head fix (lane-anim-head). Checked at 10 fps over every
  shot: heads and limbs stay attached in every frame; no HUD, chat, debug text or arena markers.
- One outfit per element (trailer mode only, `ShowcaseStage.dressTrailerCaster`): fire = Imperial Firebender set,
  water = Water Tribe parka, earth = Earth Army bender set (helmet, chest, legs; the set has no boots), air = young
  airbender garb (shawl, trousers, boots), also on the glider take. Avatar State finale: Air Nomad monk robe and
  trousers (`dressTrailerMonk`). All rows PASS in `final-review/world.md` gear.
- Earth: new earth wave shot (`earth_wave_outward_surge`: a rolling wave of earth that throws both targets) and a
  lavabending shot (lava column: the hold variant of `lavabending`, which erupts under the target and burns it).
  The old earth wave ride shot (small at recorder distance) is out.
- Fire: new fireball barrage shot.
- Windup-only openers removed: every shot now starts at or just before the visible effect (v1 0:10 blazing ring
  windup, fire breathing, fire whip, ice prison, maelstrom, ice wall, earth wall, rock column, earthquake stomp,
  air blast, air ball, directed funnel, Avatar State). Crops widened so the caster stays in frame (rock column,
  lava, water spout).
- Card fades no longer dip to a fully black frame (fade floor in `build_trailer.py`); sound cues never start
  before their shot's cut.

Source: recorder takes made on lane-trailer-v2 with the trailer meadow (`AVATARBENDING_SHOWCASE_TRAILER=1`,
1920x1080, see `build_scripts/trailer/README.md`). The last column names the final-review row. Time codes are
from the shot list (cards included); a shot's "in" and "out" are seconds from the take's release tick.

| # | time | section | source take | cut | final-review row |
|---|---|---|---|---|---|
| 1 | 0:00.0 to 0:02.9 | COLD OPEN | `run/showcase/lightning/primary_full` | in -0.70 s to +0.90 s from release, speed 0.55, crop/push | fire.md lightning |
| 2 | 0:02.9 to 0:06.1 | Avatar: Bending Arts | card: title | "Avatar: Bending Arts" / "Master the four elements" | - |
| 3 | 0:06.1 to 0:07.3 | FIRE | card: section | "FIRE" | - |
| 4 | 0:07.3 to 0:09.2 | FIRE | `run/showcase/fire_stream/primary_full` | in -0.10 s to +1.80 s from release, crop/push | fire.md fire_stream |
| 5 | 0:09.2 to 0:10.5 | FIRE | `run/showcase/fireball_barrage/primary_tap` | in +0.10 s to +1.40 s from release, crop/push | fire.md fireball_barrage |
| 6 | 0:10.5 to 0:11.9 | FIRE | `run/showcase/blazing_ring/primary_tap` | in +0.35 s to +1.50 s from release, speed 0.80, crop/push | fire.md blazing_ring |
| 7 | 0:11.9 to 0:13.2 | FIRE | `run/showcase/fire_breathing/modifier_tap` | in +0.15 s to +1.40 s from release, crop/push | fire.md fire_breathing_wall |
| 8 | 0:13.2 to 0:14.0 | FIRE | `run/showcase/fire_whip/primary_full` | in +0.35 s to +1.00 s from release, speed 0.80, crop/push | fire.md fire_whip |
| 9 | 0:14.0 to 0:15.1 | FIRE | `run/showcase/jet_propulsion/primary_tap` | in +0.05 s to +1.10 s from release, crop/push | fire.md jet_propulsion |
| 10 | 0:15.1 to 0:16.3 | WATER | card: section | "WATER" | - |
| 11 | 0:16.3 to 0:17.4 | WATER | `run/showcase/water_whip/primary_full` | in -0.20 s to +0.90 s from release, crop/push | water.md water_whip |
| 12 | 0:17.4 to 0:19.0 | WATER | `run/showcase/water_cloak/modifier_tap` | in -0.10 s to +1.50 s from release, crop/push | water.md water_cloak_octopus |
| 13 | 0:19.0 to 0:20.4 | WATER | `run/showcase/ice_prison/shift_tap` | in +0.20 s to +1.60 s from release, crop/push | water.md ice_prison_line |
| 14 | 0:20.4 to 0:21.8 | WATER | `run/showcase/water_spout/shift_tap` | in +0.75 s to +2.20 s from release, crop/push | water.md water_spout_maelstrom |
| 15 | 0:21.8 to 0:23.7 | WATER | `run/showcase/water_spout/primary_full` | in +1.00 s to +2.90 s from release, crop/push | water.md water_spout |
| 16 | 0:23.7 to 0:24.9 | WATER | `run/showcase/water_shield/modifier_tap` | in +0.75 s to +1.90 s from release, crop/push | water.md water_shield_ice_wall |
| 17 | 0:24.9 to 0:26.1 | EARTH | card: section | "EARTH" | - |
| 18 | 0:26.1 to 0:27.5 | EARTH | `run/showcase/earth_wall/primary_full` | in +0.10 s to +1.50 s from release, crop/push | earth.md earth_wall |
| 19 | 0:27.5 to 0:28.5 | EARTH | `run/showcase/rock_column/primary_tap` | in +0.35 s to +1.40 s from release, crop/push | earth.md rock_column |
| 20 | 0:28.5 to 0:29.9 | EARTH | `run/showcase/earthquake_stomp/primary_full` | in +0.45 s to +1.80 s from release, crop/push | earth.md earthquake_stomp |
| 21 | 0:29.9 to 0:31.3 | EARTH | `run/showcase/metalbending/primary_full` | in -0.50 s to +0.90 s from release, crop/push | earth.md metalbending |
| 22 | 0:31.3 to 0:32.6 | EARTH | `run/showcase/earth_wave/modifier_tap` | in +0.25 s to +1.60 s from release, crop/push | earth.md earth_wave_outward_surge |
| 23 | 0:32.6 to 0:34.8 | EARTH | `run/showcase/lavabending/primary_full` | in +0.45 s to +2.60 s from release, crop/push | earth.md lavabending (lava column) |
| 24 | 0:34.8 to 0:36.7 | EARTH | `run/showcase/sand_spout/primary_full` | in +0.30 s to +2.20 s from release, crop/push | earth.md sand_spout |
| 25 | 0:36.7 to 0:37.9 | AIR | card: section | "AIR" | - |
| 26 | 0:37.9 to 0:38.6 | AIR | `run/showcase/air_blast/primary_full` | in +0.25 s to +1.00 s from release, crop/push | air.md air_blast |
| 27 | 0:38.6 to 0:40.0 | AIR | `run/showcase/air_scooter/primary_tap` | in +0.20 s to +1.60 s from release, crop/push | air.md air_scooter |
| 28 | 0:40.0 to 0:41.9 | AIR | `run/showcase/air_spout/primary_full` | in +0.80 s to +2.70 s from release, crop/push | air.md air_spout |
| 29 | 0:41.9 to 0:42.7 | AIR | `run/showcase/air_ball/primary_full` | in +0.40 s to +1.20 s from release, crop/push | air.md air_ball |
| 30 | 0:42.7 to 0:44.0 | AIR | `run/showcase/directed_funnel/primary_full` | in +0.45 s to +1.70 s from release, crop/push | air.md directed_funnel |
| 31 | 0:44.0 to 0:45.9 | AIR | `run/showcase/tornado/primary_tap` | in +0.60 s to +2.50 s from release, crop/push | air.md tornado |
| 32 | 0:45.9 to 0:47.5 | AIR | `run/showcase/gear_air/primary_glider` | in -5.50 s to -3.90 s from release, crop/push | world.md Airbender staff / glider |
| 33 | 0:47.5 to 0:48.8 | THE WORLD | card: section | "THE WORLD" | - |
| 34 | 0:48.8 to 0:50.8 | WORLD | `run/showcase/scene_trailer_view_omashu/primary_tap` | in -0.60 s to +1.40 s from release, crop/push | world.md Omashu |
| 35 | 0:50.8 to 0:52.4 | WORLD | `run/showcase/scene_trailer_view_omashu_close/primary_tap` | in -0.60 s to +1.00 s from release, crop/push | world.md Omashu |
| 36 | 0:52.4 to 0:54.6 | WORLD | `run/showcase/scene_trailer_view_summit_temple_close/primary_tap` | in -0.60 s to +1.60 s from release, crop/push | world.md Summit Air Temple |
| 37 | 0:54.6 to 0:56.6 | WORLD | `run/showcase/scene_trailer_view_caldera_town/primary_tap` | in -0.60 s to +1.40 s from release, crop/push | world.md Caldera Town |
| 38 | 0:56.6 to 0:58.4 | WORLD | `run/showcase/scene_trailer_view_earth_rumble/primary_tap` | in -0.60 s to +1.20 s from release, crop/push | world.md Earth Rumble arena |
| 39 | 0:58.4 to 1:00.4 | WORLD | `run/showcase/scene_water_view_agna_qela/primary_tap` | in -0.60 s to +1.40 s from release, crop/push | world.md Agna Qel'a |
| 40 | 1:00.4 to 1:02.8 | WORLD | `run/showcase/creature_flying_bison/primary_ride` | in -15.40 s to -13.00 s from release, crop/push | world.md Flying bison: look and ridden flight |
| 41 | 1:02.8 to 1:04.1 | WORLD | `run/showcase/scene_npc_teach/primary_tap` | in +2.10 s to +3.40 s from release, crop/push | world.md Teaching |
| 42 | 1:04.1 to 1:06.0 | WORLD | `run/showcase/scene_npc_fight_water/primary_tap` | in +0.90 s to +2.80 s from release, crop/push | world.md Water Tribe bender fight |
| 43 | 1:06.0 to 1:07.3 | WORLD | `run/showcase/scene_npc_fight/primary_tap` | in +2.10 s to +3.40 s from release, crop/push | world.md Fire Nation bender fight |
| 44 | 1:07.3 to 1:11.7 | FINALE | `run/showcase/scene_avatar_state/primary_tap` | in +0.10 s to +3.00 s from release, speed 0.65, crop/push | world.md Avatar State |
| 45 | 1:11.7 to 1:16.2 | Avatar: Bending Arts | card: end | "Avatar: Bending Arts" / "Forge 1.20.1" | - |

Note on review rows: `lavabending` has no row in `final-review/earth.md` (that file predates lavabending). The lava
column take was judged on its contact sheet (`docs/superpowers/evidence/earth/lavabending_primary_full_r3.jpg`)
and in this trailer's 10 fps frames.

## Audio

- Per-shot cues: the mod's own sounds from `src/main/resources/assets/avatarbending/sounds/`, placed at the
  release time of each take (see `sounds` per shot in `build_scripts/trailer/shotlist.json`). No voice lines.
- Ambience: a quiet synthesised wind bed (brown noise, low-pass, slow swell) at about -30 dB.
- Stingers: the 4 existing ElevenLabs clips in `build_scripts/trailer/stingers/` (none regenerated, none added).
- `drum_hit` at shot 1 +1.2 s, -4 dB
- `riser` at shot 2 -2.6 s, -10 dB
- `whoosh` at shot 3 -0.3 s, -8 dB
- `whoosh` at shot 10 -0.3 s, -8 dB
- `whoosh` at shot 17 -0.3 s, -8 dB
- `whoosh` at shot 25 -0.3 s, -8 dB
- `whoosh` at shot 33 -0.3 s, -8 dB
- `riser` at shot 44 -3.0 s, -9 dB
- `boom_end` at shot 44 +0.6 s, -3 dB
- `drum_hit` at shot 45 +0.0 s, -5 dB
- Mix: normalised to -16 LUFS integrated with a limiter at -1 dBFS. No music, no audio from the show.

## Rebuild

```bash
build_scripts/trailer/record_takes.sh          # about 60 min
python3 build_scripts/trailer/make_shotlist.py
python3 build_scripts/trailer/build_trailer.py --out-dir "$PWD/run/trailer"
```
