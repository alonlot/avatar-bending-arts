# Earth Gauntlet (#4), Plan 3B Task 8 (agent A, branch earth-b-a)

Ids: `avatarbending:earth_gauntlet` (NOVICE, 7 chi, 16 t, PRIMARY, usesCharge),
`avatarbending:earth_gauntlet_earth_etching` (NOVICE, MODIFIER, 4 chi, 20 t),
`avatarbending:earth_gauntlet_earth_writing` (NOVICE, SHIFT, 8 chi, 40 t).

## What each input does
- **L, gauntlet**: rock from the ground under the bender sheathes the right fist (a GAUNTLET
  `RockBindingConstruct` drawn ON the arm by `EarthGauntletLayer`, so it follows the clip's punch); on the strike beat
  (5 ticks, the release clip's full extension) the creature at arm's length (look ray within 3.5, else the nearest in a
  25 degree cone) takes 5 earth_bending damage (x jing release) and 1.5 knockback along the look. Resistance I for 3 s
  (ambient, no swirl). No net world edit. A whiff puffs grit off the knuckles.
- **Hold, both gauntlets**: from the 3rd tick of the hold grit climbs from the feet onto both fists and a dust ring
  pulses; from the 6th tick both fists carry the rock (GAUNTLETS, refreshed every tick; dropped if the hold is
  abandoned); release: 8 damage, 2.4 knockback, Resistance II, a crack decal and dust ring under the target.
- **R, earth etching**: the aimed stone (ray 6), or with a level look the first etchable stone 1-3 blocks ahead of the
  feet (EarthTargets-style level-look fallback), is carved without touching it: first etch = claim sigil
  (`EarthConversions.etch`, chiselled/polished form), second etch on a sigil = an armed `avatarbending:earth_glyph`
  owned by the etcher (`EarthGlyphs` SavedData). The glyph cuffs anyone but its maker who steps on it (vanilla
  `stepOn`, so sneaking past is safe) with Slab Shackles' rock cuffs (`SlabShackles.cuff`, 80 t), stays armed,
  disarms when broken/replaced. Three tracing strokes of dust, then the mark bites in with a crack decal + debris.
- **Shift, earth writing**: the offhand item's custom name, else the bender's name (upper-cased, max 12, unknown
  characters -> '?') is raised one block out of the ground in a 3x5 pebble font (`PebbleFont`), facing the writer,
  top line farthest, letter by letter (first letter after 4 ticks, then every 3), each pebble a material-conserving
  `raise`. Aimed floor within 12, else (level look) 3 blocks ahead.

## Files
New: `ability/earth/EarthGauntlet.java`, `EarthGauntletEarthEtching.java`, `EarthGauntletEarthWriting.java`,
`EarthGauntletVfx.java` (every particle + the VFX-toolkit specs: debris/dust sprites, camera shake on the punch, CRACK
decals for etching marks and the both-gauntlets impact), `EarthGauntletBootstrap.java`, `core/earth/PebbleFont.java`,
`block/earth/EarthGlyphBlock.java`, `world/earth/EarthGlyphs.java`, `client/earth/EarthGauntletLayer.java`,
blockstate + model `earth_glyph` (chiselled stone-brick sides, chiselled polished blackstone top),
`build_scripts/earth/generate_earth_gauntlet_clips.py` + 5 clips, `gametest/earth/EarthGauntletGameTests.java`
(batch `earth_gauntlet`, 8 tests), tests `PebbleFontTest` (5), `EarthGauntletDefinitionTest` (2).
Shared-file touches: `EarthAbilities.bootstrap` (1 hook line), `EarthBlocks` (EARTH_GLYPH, no item, no loot),
`EarthRenderers` (an `AddLayers` subscriber for the gauntlet layer), `RockBindingConstruct` (my own class: shapes
GAUNTLET/GAUNTLETS + client lookup), en_us.json earth block (12 keys), bendable.json (+earth_glyph),
`EarthConversions` ETCH table (+ smooth_stone -> chiselled stone bricks, one entry), `ShowcaseStage` (1 hook line +
private `earthGauntletStage`), `EarthAnimationClipsTest` (+ a Gauntlet test), `ChargeUsageTest` /
`ChargeReaderGuardTest` (+earth_gauntlet).

## Clips (horse()/bow stance from generate_earth_fists_clips.py)
- `earth_gauntlet_windup` 0.5 s: tiger-claw reach, ripped back to the ribs, torso cocked, short bow stance.
- `earth_gauntlet_charge_loop` 1.0 s loop: both fists chambered at the ribs, the stance squeezing lower, tremor.
- `earth_gauntlet_release` 0.8 s: short straight, elbow dropped (shoulder px down), other fist to the hip, at 0.25 s
  (= STRIKE_TICKS 5); impact hold, follow-through, recover.
- `earth_gauntlet_etching` 1.2 s: near-upright soft stance, head down, two fingers point at the ground and sweep across
  (arm yaw -26 -> +26), flick, recover.
- `earth_gauntlet_writing` 1.4 s: two long tracing lines, then both palms lift (raising the pebbles), recover.
Cues: `earth.earth_gauntlet.{windup,release,impact,loop}`.

## Rulings
- Ruling LB-A8: the hit lands on the release clip's strike beat (scheduled 5 ticks), not at packet arrival - the rock
  fist visibly connects - cost if wrong: 0.25 s of input latency on a melee art.
- Ruling LB-A9: the gauntlet rock is drawn by a player render layer on the animated arm part, fed by a construct the
  server spawns (synced, lives for the punch / the hold); the client keeps an entity-id -> construct map from the
  construct's own client tick - cost if wrong: another player's layer misses one frame on spawn.
- Ruling LB-A10: forgiving melee aim: look ray within 3.5, else nearest in a 25 degree cone within 4.1 (spec passive
  "lack of need for precision"); 6 blocks is out of reach (GameTest).
- Ruling LB-A11: etching and writing work on a level look (ray misses the floor within reach): etch the first etchable
  stone 1-3 ahead, write 3 ahead - the Earth Fists lesson (LB-2) applied to these inputs.
- Ruling LB-A12: smooth stone etches to chiselled stone bricks (added to the ETCH table): the most common built floor
  and the recorder's floor - cost if wrong: one table line.
- Ruling LB-A13: an offline glyph maker's trap still cuffs (binding + grit) but draws no rock (the construct needs a
  live owner) - cost if wrong: an invisible cuff in that rare case.
- Ruling LB-A14: showcase hook keyed by family: the line-of-fire marks become smooth stone; for L / hold the zombie
  dummy stands 2 blocks ahead (melee); for R the stone right ahead is pre-carved, so the take shows the arming etch
  (the first, sigil-carving etch is covered by the GameTest, not by a take).
- The LB-A3 workaround (empty cast-start spec) is gone: the engine now plays a variant's own clip
  (`AnimationBinding.animationIdFor`); the recording shows the etching and writing clips (and Slab Shackles' R clip).

## Fail-first (each shown red, then restored)
- Unit: `PebbleFontTest` (H's crossbar row blanked -> 2 red), `EarthGauntletDefinitionTest` (bootstrap line removed
  -> 2 red).
- GameTests, one mutation run (7 red as intended): owner check removed -> `earthGlyphCuffsAnyoneButItsMaker`; REACH 8
  -> `earthGauntletCannotReachPastMelee`; BOTH_DAMAGE = ONE -> `earthGauntletBothFistsHitHarder`; strike not scheduled
  -> `earthGauntletPunchesHardInMeleeOnTheStrikeBeat`; level-look fallback removed ->
  `earthEtchingALevelLookEtchesTheStoneAhead`; writing only row 0 -> `earthWritingRaisesTheTextInPebbles` (5 of 20).
  The same run exposed a test bug: the second etch was refused by the 20-tick cooldown (a detached test player never
  ticks cooldowns down) - fixed by clearing cooldowns in the test.
- Position independence: both families' GameTests build a sealed stone box (floor, walls, roof); a drop mutation in
  earth sinking turns the sinking test's "nothing drops" red (see report).

## Recording judgement (run/showcase/earth_gauntlet, after the recorder camera fix, new stage floor)
Evidence: `docs/superpowers/evidence/earth/earth_gauntlet_{primary_tap,primary_full,modifier_tap,shift_tap}{,_caster}.jpg`.
- Tap: a dirt rock mitt forms on the right fist in ~4 ticks, the bender lunges into a short bow stance and throws the
  straight; the zombie at 2 blocks is hit on the beat and thrown back several blocks with debris and a dust puff.
  Reads as an earth gauntlet punch.
- Full hold: grit visibly climbs from the floor onto both fists through the 1.8 s hold, the rock mitts are drawn on both
  chambered fists (behind the hips from this camera), the release punch launches the zombie into the back wall with a
  dust cloud and a crack under it. Weak: during the hold the mitts sit behind the body from the camera's angle; the grit
  swirl is dense.
- Etching (R): head down, arm pointing at the ground in a still upright stance; the pre-carved sigil in front of the
  feet turns into the dark armed glyph with a crack decal and debris. Weak: the sideways tracing sweep is hard to see
  from behind; the first etch (sigil) is not in a take.
- Writing (shift): crouched tracing, then lifted palms; the pebble text rises letter by letter 3-7 blocks ahead (dirt and
  stone blocks). Weak: from the fixed camera the letters cannot be read (flat on the floor, low angle, the right half
  close to the camera); the font and placement are verified by the GameTest, not by eye.
- Iterations: 2 recordings of Earth Gauntlet (1: purple Resistance swirls cluttered the caster, writing text too far
  out; 2: fixed). One earlier attempt crashed at start (another worktree rewrote the shared playerAnimator deobf jar
  while the game loaded: "not a player or library mixins failed"); a re-run was clean.
