# Lane earth-lava: Lavabending (earth spec ability 14) - progress

Branch `lane-earth-lava` (from origin/dev b369f3d1). Owner ruling: BUILD Lavabending (supersedes P-2).

## Design (lane plan, 2026-12-02)
Ids: root `avatarbending:lavabending` (L tap = lava disc, hold = lava column), R
`avatarbending:lavabending_lava_moat`, shift `avatarbending:lavabending_cool_to_stone`. Tier MASTER.
- Disc: three rock chips rise from the ground to the flat palm, melt and spin up (12 t), flicked sidearm at
  0.9 s. Flies flat and spinning; burns through wood and thin metal (tag `avatarbending:lava_disc_burnable`,
  up to 3 blocks, journaled edits, protection/mobGriefing respected); stops on anything else; fire + damage.
- Column (hold): the aimed ground glows while held; on release a molten column erupts there (height by
  charge), burns and lifts, then cools and is gone. Construct only, never blocks.
- Moat (R): kneel, both hands pushed into the earth; a ring (radius ~3) melts around the caster: ring
  cells are dug one deep (journaled) and drawn as molten rock; burns + slows who wades in; on expiry the
  cells become stone (through the journal, so TEMPORARY world-edit mode still restores the original).
- Cool to stone (shift): every lava construct within 8 blocks (ANY owner: Bolin turning Ghazan's lava)
  cools now; moat cells -> stone and anyone in them is stone-locked briefly; real lava blocks nearby ->
  stone/cobblestone (budgeted, journaled).

## Rulings
Ruling: L-1 `lavabending.writesRealLava` (default false) only affects the moat: its cells hold real lava
source blocks, journaled, and always end as stone (never leaves lava behind) - cost if wrong: a server
wanting real lava columns gets none.
Ruling: L-2 third gate enforced at CAST time (refusal unless the caster learned seismic_sense AND
metalbending, Avatar included) as well as by the teacher; the shared ScrollItem stays untouched - cost if
wrong: a scroll reader learns a family they cannot use until the two gates are passed (message says why).
Ruling: L-3 cool-to-stone cools other benders' lava constructs too (canon Bolin vs Ghazan) - cost if
wrong: a PvP counter some servers dislike.
Ruling: L-4 five sound cues: earth.lavabending.{windup,release,impact,loop} + earth.lavabending.cool
(wet crackle on phase change) - cost if wrong: one more generation later.

## Tasks
- T1 gameplay + JUnit + GameTests: done 17f0a462 (14 GameTests). Lane review: moat saves its cells and
  always settles to stone (real-lava sweep included); EarthEditSession.burnAway respects protection,
  mobGriefing, block entities, netherite. whenPlotHeld (shared) now uses a sequence: onEachTick crashed
  the server in the firebreathing batch once these tests were added.
- T2 clips + sounds: done 4653c045 (5 cues, first attempt each, 44 credits).
- T3 VFX + showcase profiles + release clip to 1.5 s + column cue timing - in progress
- G2 teacher on branch lane-earth-lava-teacher (worktree, no Gradle until T3 is done) - in progress
- T4 record, judge, fix (<= 3 rounds)
- Group 2: lavabending teacher in the Earth Rumble circuit

## Round 1 judgement (2ac4417a, contact sheets read by the lane)
- Disc: the flying disc is a big glowing ring and reads well. FAIL: the palm spin-up is a few pixels and
  the three chips are not visible; the plank wall shows no hole although the dummy behind burns.
- Column: tall, spiralling, crust creep and crumble with steam read well. FAIL: yellow-white and blooming,
  it reads as a fire pillar, not molten rock.
- Moat: kneel pose reads. FAIL: the ring shows as thin slits sunk in the dug cells, not a circle; the
  release shockwave is not seen.
- Cool to stone: grey shockwave and steam read; weak: cells vanish in 1-2 frames, no visible crusting.
Round 2 brief sent (palm disc, burn-through, lava colour, moat surface height, crust phase).

## Round 2 + 3 judgement (contact sheets read by the lane, 2026-12-02)
Round 2 = f5d9810f (WIP 1c05eb3e finished), round 3 = c6f28d8d. Evidence: lavabending_<take>_r2.jpg, _r3.jpg.
- Disc (primary_tap): PASS. Spinning molten ring on the flat palm before the flick; the plank wall is left with
  a burned, smoking slot; the dummy behind burns. Weak: the three rising chips are still small (r3 raised them
  to radius 0.24, not re-judged closely).
- Column (primary_full): PASS, weak. Orange-red, LIQUID, no longer a white-hot fire pillar; crust climbs, goes
  black and crumbles to steam. r3 crust blotches show only faintly; the body stays translucent (target visible).
- Moat (modifier_tap): r2 FAIL (yellow-white bloom over the dirt texture). r3 PASS: opaque orange-red molten
  cells with dark veins, the ring around the kneeling caster reads as lava; wading dummy burns.
- Cool to stone (shift_tap): PASS. Grey shockwave, cells crust red then dark over ~0.3 s, steam.
Burn-through root cause (round 1, no hole seen): NOT proven by reading (mobGriefing and edit mode default on;
blocks are tested before creatures). Most likely a 1x1 tunnel in the top plank layer that the camera did not
show. Fixed in effect by the blade-wide hole (bladeNeighbours) and the showcase lavaWorldRules guard.

## Open findings
- Fixed (859b8b17): WildCreatureGameTests.theCatOwlSleepsOnItsPerchByDayAndFliesAtNight failed in two full runs
  after 17f0a462, passes alone and on clean dev. Not touched; watch it.

## Open findings (round limit reached)
- Column body translucent, crust blotches faint; disc chips small. Next pass, if any: make the column body
  opaque like the r3 moat cells.

## Resume point (2026-12-02, after round 3)
State of `lane-earth-lava` (pushed): gameplay 17f0a462, clips+sounds 4653c045, VFX r1 2ac4417a, owl test fix
859b8b17, dev merge 6a368dbc, VFX r2 f5d9810f, VFX r3 c6f28d8d, evidence + this file after it.
Ability family (step 3) is done: READY sent for it once the full runs below were green.
`./gradlew test` 2624/0 on c6f28d8d; runGameTestServer: 1549/0 on f5d9810f (owl test passes), re-run on c6f28d8d.

Next: Group 2, teacher: branch `lane-earth-lava-teacher` (1eb559fc, pushed, based on 17f0a462) - lavabending
master "Master Ostrin Kell" placed by a `lava_master` marker in the Earth Rumble arena
(npc_settlements/earth_earth_rumble.json point (56,7,83)), NpcTeaching gate via LavabendingLesson,
5 JUnit + 5 GameTests. NEVER compiled. Lane review of its diff: logic sound (the master teaches only
lavabending, distinct refusal keys, ordinary masters also apply the gate). Check: NpcCasterProxy.body() exists;
the alcove point lands on air over a floor in the built .nbt; record order of SettlementMarkers.Template/Point
in the GameTests. Merge into lane-earth-lava, build, test, then READY.
