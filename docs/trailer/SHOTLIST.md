# Trailer shot list: Avatar: Bending Arts (version 3, cinematic)

Files: `avatar_bending_arts_trailer_1080p.mp4` (1920x1080 with a 2.39:1 letterbox, 30 fps, H.264 + AAC, 53.9 MB)
and `avatar_bending_arts_trailer_720p.mp4` (30.7 MB). Length 105.3 s. Loudness -16.0 LUFS integrated.

## What changed from version 2

- Filmed, not demoed: every ability take has a keyframed moving camera (push-in on the windup, orbit or crane on
  the release, low angle for big moves): `build_scripts/trailer/make_campaths.py` -> `campaths.json`, read by the
  recorder through `AVATARBENDING_SHOWCASE_CAMPATH` (`showcase/client/CameraPaths.java`).
- Place and light per element (`AVATARBENDING_SHOWCASE_SET=element`, `showcase/TrailerSets.java`): fire on scorched
  ground at dusk with campfires, water on snow and ice with falling snow, earth in a layered rock canyon, air on a
  temple terrace with snow peaks behind.
- Speed ramps (real speed into the impact, 0.35x-0.5x slow motion, back to real speed), a colour grade per element
  (fire warm, water cool, earth green-brown, air pale blue, story desaturated), 2.39:1 letterbox.
- New story sequence (25.6 s, after the world section): card "WHEN FIRE COMES", an Earth Kingdom town, a Fire
  Nation line marches in and sets the town alight, an earthbender's wall stops the fire, a waterbender and an
  airbender strike back, the Avatar rises in the Avatar State and throws the line back, white flash, silence,
  end card. Scenes: `showcase/StoryScenes.java` (scene:story_*), cameras in `campaths_story.json`.
- Music bed under the story: 3 ElevenLabs clips generated once (`build_scripts/trailer/music/`, `gen_music.py`):
  bed_tension, drum_build, final_hit. The 4 stingers are unchanged.
- Cut from v2: the separate Avatar State finale (replaced by the story climax), Omashu close-up, the NPC teach and
  NPC fight shots (replaced by the story), section cards shortened.

## Known weak spots (honest)

- Story light reads as day, not dawn; the town opener is a top-down view.
- Avatar close-up shows the Avatar from behind (glowing tattoos and wind, but not the eyes).
- Earth section: with the letterbox and low cameras the caster sits at the left edge in some shots.
- Water maelstrom opens on about 1 s of the caster standing before the whirlpool forms.
- Leftover snow peaks from the air set show at the edge of the Omashu, Summit Temple and Earth Rumble views.
- Fire dusk sky is blue-grey (vanilla sky), warmth comes from the grade.

Checks: 10 fps frames over every shot and a 1-frame-per-2-s overview, looked at by the lane: no detached heads
or limbs, no HUD, chat, debug text or arena markers, no black frames inside the picture area (the first frame
fades in from dark and the last frames fade out).

| # | time | section | source take | cut | grade | final-review row / story beat |
|---|---|---|---|---|---|---|
| 1 | 0:00.0 to 0:02.9 | COLD OPEN | `run/showcase/lightning/primary_full` | in -0.70 to +0.90 s, speed 0.55 | fire | fire.md lightning |
| 2 | 0:02.9 to 0:05.9 | Avatar: Bending Arts | card: title | "Avatar: Bending Arts" / "Master the four elements" | - | - |
| 3 | 0:05.9 to 0:07.0 | FIRE | card: section | "FIRE" | - | - |
| 4 | 0:07.0 to 0:10.1 | FIRE | `run/showcase/fire_stream/primary_full` | in -0.60 to +1.50 s, ramp (slow motion at impact) | fire | fire.md fire_stream |
| 5 | 0:10.1 to 0:12.4 | FIRE | `run/showcase/fireball_barrage/primary_tap` | in +0.10 to +1.30 s, ramp (slow motion at impact) | fire | fire.md fireball_barrage |
| 6 | 0:12.4 to 0:14.6 | FIRE | `run/showcase/fire_breathing/modifier_tap` | in +0.15 to +1.30 s, ramp (slow motion at impact) | fire | fire.md fire_breathing_wall |
| 7 | 0:14.6 to 0:16.0 | FIRE | `run/showcase/fire_whip/primary_full` | in +0.35 to +1.00 s, ramp (slow motion at impact) | fire | fire.md fire_whip |
| 8 | 0:16.0 to 0:17.1 | FIRE | `run/showcase/jet_propulsion/primary_tap` | in +0.05 to +1.10 s, real speed | fire | fire.md jet_propulsion |
| 9 | 0:17.1 to 0:19.4 | FIRE | `run/showcase/blazing_ring/primary_tap` | in +0.30 to +1.40 s, ramp (slow motion at impact) | fire | fire.md blazing_ring |
| 10 | 0:19.4 to 0:20.5 | WATER | card: section | "WATER" | - | - |
| 11 | 0:20.5 to 0:21.4 | WATER | `run/showcase/water_spout/shift_tap` | in +1.70 to +2.60 s, real speed | water | water.md water_spout_maelstrom |
| 12 | 0:21.4 to 0:23.3 | WATER | `run/showcase/water_whip/primary_full` | in -0.30 to +1.00 s, ramp (slow motion at impact) | water | water.md water_whip |
| 13 | 0:23.3 to 0:25.8 | WATER | `run/showcase/water_cloak/modifier_tap` | in +0.00 to +1.40 s, ramp (slow motion at impact) | water | water.md water_cloak_octopus |
| 14 | 0:25.8 to 0:28.1 | WATER | `run/showcase/ice_prison/shift_tap` | in +0.20 to +1.50 s, ramp (slow motion at impact) | water | water.md ice_prison_line |
| 15 | 0:28.1 to 0:29.8 | WATER | `run/showcase/water_spout/primary_full` | in +1.00 to +2.70 s, real speed | water | water.md water_spout |
| 16 | 0:29.8 to 0:31.7 | WATER | `run/showcase/water_shield/modifier_tap` | in +0.70 to +1.80 s, ramp (slow motion at impact) | water | water.md water_shield_ice_wall |
| 17 | 0:31.7 to 0:32.8 | EARTH | card: section | "EARTH" | - | - |
| 18 | 0:32.8 to 0:35.2 | EARTH | `run/showcase/earth_wall/primary_full` | in +0.00 to +1.40 s, ramp (slow motion at impact) | earth | earth.md earth_wall |
| 19 | 0:35.2 to 0:37.3 | EARTH | `run/showcase/rock_column/primary_tap` | in +0.30 to +1.30 s, ramp (slow motion at impact) | earth | earth.md rock_column |
| 20 | 0:37.3 to 0:39.5 | EARTH | `run/showcase/earthquake_stomp/primary_full` | in +0.45 to +1.60 s, ramp (slow motion at impact) | earth | earth.md earthquake_stomp |
| 21 | 0:39.5 to 0:41.4 | EARTH | `run/showcase/metalbending/primary_full` | in -0.30 to +0.90 s, ramp (slow motion at impact) | earth | earth.md metalbending |
| 22 | 0:41.4 to 0:43.9 | EARTH | `run/showcase/earth_wave/modifier_tap` | in +0.25 to +1.50 s, ramp (slow motion at impact) | earth | earth.md earth_wave_outward_surge |
| 23 | 0:43.9 to 0:47.4 | EARTH | `run/showcase/lavabending/primary_full` | in +0.40 to +2.40 s, ramp (slow motion at impact) | earth | earth.md lavabending (lava column) |
| 24 | 0:47.4 to 0:49.0 | EARTH | `run/showcase/sand_spout/primary_full` | in +0.40 to +2.00 s, real speed | earth | earth.md sand_spout |
| 25 | 0:49.0 to 0:50.1 | AIR | card: section | "AIR" | - | - |
| 26 | 0:50.1 to 0:51.9 | AIR | `run/showcase/air_blast/primary_full` | in +0.20 to +1.10 s, ramp (slow motion at impact) | air | air.md air_blast |
| 27 | 0:51.9 to 0:53.2 | AIR | `run/showcase/air_scooter/primary_tap` | in +0.20 to +1.50 s, real speed | air | air.md air_scooter |
| 28 | 0:53.2 to 0:54.9 | AIR | `run/showcase/air_ball/primary_full` | in +0.40 to +1.30 s, ramp (slow motion at impact) | air | air.md air_ball |
| 29 | 0:54.9 to 0:56.5 | AIR | `run/showcase/air_spout/primary_full` | in +0.80 to +2.40 s, real speed | air | air.md air_spout |
| 30 | 0:56.5 to 0:58.7 | AIR | `run/showcase/directed_funnel/primary_full` | in +0.45 to +1.60 s, ramp (slow motion at impact) | air | air.md directed_funnel |
| 31 | 0:58.7 to 1:01.3 | AIR | `run/showcase/tornado/primary_tap` | in +0.60 to +2.40 s, ramp (slow motion at impact) | air | air.md tornado |
| 32 | 1:01.3 to 1:02.8 | AIR | `run/showcase/gear_air/primary_glider` | in -5.50 to -4.00 s, real speed | air | world.md Airbender staff / glider |
| 33 | 1:02.8 to 1:04.0 | THE WORLD | card: section | "THE WORLD" | - | - |
| 34 | 1:04.0 to 1:05.8 | WORLD | `run/showcase/scene_trailer_view_omashu/primary_tap` | in -0.60 to +1.20 s, real speed | earth | world.md Omashu |
| 35 | 1:05.8 to 1:07.6 | WORLD | `run/showcase/scene_trailer_view_summit_temple_close/primary_tap` | in -0.60 to +1.20 s, real speed | air | world.md Summit Air Temple |
| 36 | 1:07.6 to 1:09.4 | WORLD | `run/showcase/scene_trailer_view_caldera_town/primary_tap` | in -0.60 to +1.20 s, real speed | fire | world.md Caldera Town |
| 37 | 1:09.4 to 1:11.0 | WORLD | `run/showcase/scene_trailer_view_earth_rumble/primary_tap` | in -0.60 to +1.00 s, real speed | earth | world.md Earth Rumble arena |
| 38 | 1:11.0 to 1:12.8 | WORLD | `run/showcase/scene_water_view_agna_qela/primary_tap` | in -0.60 to +1.20 s, real speed | water | world.md Agna Qel'a |
| 39 | 1:12.8 to 1:15.0 | WORLD | `run/showcase/creature_flying_bison/primary_ride` | in -15.40 to -13.20 s, real speed | air | world.md Flying bison: look and ridden flight |
| 40 | 1:15.0 to 1:16.6 | WHEN FIRE COMES | card: section | "WHEN FIRE COMES" | - | - |
| 41 | 1:16.6 to 1:20.2 | STORY | `run/showcase/scene_story_dawn/primary_tap` | in +2.40 to +6.00 s, real speed | story | story: town (walled_town) |
| 42 | 1:20.2 to 1:23.6 | STORY | `run/showcase/scene_story_raid/primary_tap` | in +0.30 to +3.70 s, real speed | story | story: Fire Nation line marches in |
| 43 | 1:23.6 to 1:25.5 | STORY | `run/showcase/scene_story_raid/primary_tap` | in +3.60 to +4.90 s, ramp (slow motion at impact) | story | story: the raid sets the town alight |
| 44 | 1:25.5 to 1:27.5 | STORY | `run/showcase/scene_story_raid/primary_tap` | in +5.00 to +7.00 s, real speed | story | story: roofs burn |
| 45 | 1:27.5 to 1:30.2 | STORY | `run/showcase/scene_story_defend_earth/primary_tap` | in +1.00 to +2.90 s, ramp (slow motion at impact) | story | story: an earthbender's wall stops the fire |
| 46 | 1:30.2 to 1:31.3 | STORY | `run/showcase/scene_story_defend_water/primary_tap` | in +1.00 to +2.10 s, real speed | story | story: a waterbender strikes back |
| 47 | 1:31.3 to 1:33.0 | STORY | `run/showcase/scene_story_defend_air/primary_tap` | in +0.60 to +2.30 s, real speed | story | story: an airbender blasts the line |
| 48 | 1:33.0 to 1:34.9 | STORY | `run/showcase/scene_story_avatar/primary_tap` | in -0.20 to +1.10 s, speed 0.70 | story | world.md Avatar State (story climax) |
| 49 | 1:34.9 to 1:38.6 | STORY | `run/showcase/scene_story_avatar/primary_tap` | in +1.30 to +3.80 s, ramp (slow motion at impact) | story | story: the Avatar throws the line back |
| 50 | 1:38.6 to 1:40.1 | STORY | `run/showcase/scene_story_avatar/primary_tap` | in +3.90 to +5.40 s, real speed | story | story: aftermath, the Avatar in the wind sphere |
| 51 | 1:40.1 to 1:44.6 | Avatar: Bending Arts | card: end | "Avatar: Bending Arts" / "Forge 1.20.1" | - | - |

## Rebuild

```bash
TRAILER_V3=1 build_scripts/trailer/record_takes.sh        # ability, world and creature takes (about 70 min)
AVATARBENDING_SHOWCASE_TRAILER=1 AVATARBENDING_SHOWCASE_CAMPATH=$PWD/build_scripts/trailer/campaths_story.json \
  SHOWCASE_WIDTH=1280 SHOWCASE_HEIGHT=720 SHOWCASE_RENDER_DISTANCE=12 build_scripts/showcase/run_showcase.sh \
  scene:story_dawn,scene:story_raid,scene:story_defend_earth,scene:story_defend_water,scene:story_defend_air,scene:story_avatar
python3 build_scripts/trailer/make_shotlist_v3.py
python3 build_scripts/trailer/build_trailer.py --out-dir "$PWD/run/trailer"
# size cap (60 MB): two-pass re-encode at 3.9 Mbit/s (1080p) and 2.2 Mbit/s (720p), audio copied
```
