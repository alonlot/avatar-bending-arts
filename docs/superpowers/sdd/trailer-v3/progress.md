# lane-trailer-v2 / v3 progress

Branch `lane-trailer-v2`. v2 READY sent (75ba4860). v3 = v2 made cinematic (coordinator brief 2026-12-03 14:22Z).

## v3 plan
- T1 recorder (Java, env-gated): keyframed moving camera per take (`AVATARBENDING_SHOWCASE_CAMPATH` JSON),
  per-element trailer sets and time of day (fire sunset, water snow/ice/sea, earth canyon, air cliff above clouds).
- T2 post (python): per-shot speed ramps, per-section colour grade, 2.39:1 letterbox, music bed track, match cuts.
- T3 music: at most 3 ElevenLabs clips (drone bed 22 s, war-drum build 22 s, final hit with tail), cached, never regenerated.
- T4 story scenes (Java, env-gated scene ids): village at dawn, Fire Nation raid, defence (earth wall, water whip,
  air blast), Avatar State climax.
- T5 record, cut 90-120 s, 10 fps check, at most 3 render rounds, READY.

## Resume point (2026-12-03 18:42Z)
T1 + T2/T3 started.
v3 rendered (2 rounds): 105.3 s, 1080p 53.9 MB, 720p 30.7 MB, -16.0 LUFS. Weak spots listed in docs/trailer/SHOTLIST.md. Next if wanted: re-record maelstrom, earth framing, glider, Avatar face close-up; wipe air-set peaks before the world views.
