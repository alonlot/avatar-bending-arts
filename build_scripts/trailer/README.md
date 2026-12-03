# Trailer pipeline

1. Record takes: `build_scripts/trailer/record_takes.sh` (trailer meadow, 1920x1080; about 60 min). In trailer mode the caster wears the mod outfit of the take's element (`ShowcaseStage.dressTrailerCaster`).
   Under the hood (in-game, lockstep): `/bending showcase` writes `run/showcase/<family>/<variant>/frame_*.png` + `meta.json`.
   (See `build_scripts/showcase/make_media.py` for the take format.)
2. `python3 build_scripts/trailer/make_shotlist.py` writes `shotlist.json` (edit the generator, not the JSON). Shot times (`in`/`out`, sound `at`) are seconds relative to the take's release tick.
   `python3 build_scripts/trailer/find_sounds.py <ability_id>` lists candidate OGGs for an ability.
3. Build: `python3 build_scripts/trailer/build_trailer.py [--root run/showcase] [--out-dir "$PWD/run/trailer"]` (pass an absolute --out-dir)
   -> `run/trailer/trailer.mp4` (1080p30 H.264 + AAC 192k, mix normalised to -16 LUFS) and `trailer_720p.mp4`.
   Needs Pillow and ffmpeg/ffprobe. `--no-grade` skips the colour grade; `--keep-work` keeps intermediates.
4. Smoke test without takes: `python3 build_scripts/trailer/build_trailer.py --selftest` (writes to /tmp/trailer_selftest).

Stingers (`stingers/whoosh|drum_hit|riser|boom_end.mp3`) are generated once with ElevenLabs by `gen_stingers.py`
and committed/cached; the script never regenerates a file that exists. Delete a file deliberately to redo it.
The ambience bed is synthesised by ffmpeg (low brown-noise wind), no external music.

## v3 (cinematic) shotlist fields (all optional; absent = v2 behaviour)
- shot `"ramp": [[t_rel_release, speed], ...]`: speed ramp (smoothstep between points, held outside; replaces `speed`). Frames are picked by integrating 1/speed over output time (nearest source frame); sound `at` times map through the same integral. `make_shotlist.hero_ramp()` builds a typical one.
- shot `"grade": "fire|water|earth|air|story|avatar"` per-section grade (default stays the global `GRADE`; `--no-grade` disables all).
- shot `"flash_out": s`: white flash fading out over the first `s` seconds of the next item. Card `"dip": false`: no dip-to-black on/next to that card.
- top `"letterbox": 2.39`: black bars over the final frame (1920x803 picture area); cards place text inside the picture area.
- top `"music": [{"file", "at", "gain_db", "fade_in", "fade_out", "loop_to"}]`: files resolved in `music/` (or a path); `at`/`loop_to` are absolute trailer seconds; shorter clips loop with crossfades up to `loop_to`.
- top `"mute": [[start, end], ...]` (absolute s, optional `"mute_fade"`, default 0.2): all audio fades to silence over `mute_fade` before `start`, silent until `end`, back up after.
- `music/*.mp3` (bed_tension, drum_build, final_hit) come from `gen_music.py` (ElevenLabs, once; `manifest.json`).
