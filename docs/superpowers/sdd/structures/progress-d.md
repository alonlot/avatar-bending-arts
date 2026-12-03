# Lane settlements-d: progress

Branch `lane-settlements-d` (from origin/dev f63417f4). One group: Caldera Town and the Sun Warrior ruins.
Coding and renders by sub-agents (sonnet); renders judged by the lane. Evidence: `docs/superpowers/evidence/world/<place>_r3_*.jpg`
(round 1 of this lane) and `_r4_*.jpg` (round 2). Rows updated in `docs/superpowers/sdd/final-review/world.md`.

## Results (2026-12-02, max 2 render rounds per place)
- Caldera Town: WEAK -> PASS. 65x44x65 (was 41x17x41). Crater rim with magma seams, 4 terraces up to the palace (the academy:
  chest, brazier, portrait, flame mural kept), red hip roofs with gold ridge lines and pale-gold upturned flicks, no gold cubes on
  hips (script asserts). Open polish: plaza pillar on the axis in front of the stair; flat maroon roof fields; rim path hard to see.
- Sun Warrior ruins: WEAK (near PASS). 96x29x61 (height added on top). All 104 functional blocks identical, y<=7 unchanged (dragon
  rite of Ran and Shaw, caves, altar, pads, pedestal, loot, trap). Serpent dragon murals (red Ran, gold Shaw), green terraced plaza,
  ziggurat crown, peak strata + pool. Open: the twin peaks are not mountain spires; dragons fill half of their panels; ziggurat low.

## Resume point
- Next tasks, in order: Sun Warrior peaks as tall rock spires over a water basin (template height, keep caves/altar/bridge fixed),
  dragons scaled to fill their panels, a higher ziggurat; Caldera polish (move the plaza pillar off the axis, roof tile texture
  variation, a visible rim path).
- Render tip: the textured viewer draws grass_block black (no tint); substitute moss_block in a scratch copy of the nbt for renders.
  Export assets to a private dir and use a private port per agent if two agents render at once.
- Gates at fa921670: `./gradlew test` green (2724 passed), `runGameTestServer` green (All 1568 required tests passed), no flakes.
- No WIP branches.

## Lane settlements-d, second run (2026-12-03): the three rows that stayed WEAK
Branch `lane-settlements-d` restarted from origin/dev e7d478cc. Rule for this run: no colour tweaks, a real change to
layout, scale, silhouette or key landmark. Coding by sonnet sub-agents, renders judged by the lane, at most 2 render rounds.
- Southern village, raided: WEAK -> PASS (borderline). Template 104x34x64 (size pins in WaterStructureTemplateGameTests,
  WaterWorldgenGameTests and the WaterScenes camera updated); lane moved east (lane_x0 89); a full Fire Navy ship with its bow
  and ramp through the snow wall. Evidence world/southern_village_raided_d2_*.jpg. Open: blunt boxy hull from above, ramp
  reads as a stair, grey/black patchwork of ash and burnt rings, stepped tent cones.
- Sun Warrior ruins: WEAK (near PASS). Six-tier pyramid with a temple house, jungle margin, dark volcanic peaks; functional
  blocks and y<=7 identical. Evidence world/sun_warrior_ruins_d1_*.jpg. Open: mural pylons hide the pyramid tiers from the
  front; large grey courtyard; pyramid small beside the peaks.
- Badgermole cavern: WEAK (closer). Grey rock, green crystals, lined bored tunnels, a glowing lovers' grotto past the
  threshold (emitters allowed only outside the sweep box). Evidence world/badgermole_cavern_d1_*.jpg. Open: crystals are
  floating noisy cubes, calcite confetti, tunnels read as tiled square corridors.

## Resume point
- Next: Sun Warrior: move/lower the mural pylons so the stepped faces show, pave less. Badgermole: grow the crystals from
  surfaces as tapered spires, drop calcite specks, a rounder bore (needs MAZE_HEIGHT > 4, a pinned contract). Raided village:
  a pointed raked prow and a flat ramp plate.
- Render tip: blackstone/deepslate vanish on the renderer's near-black background; use a light background in a private copy.
