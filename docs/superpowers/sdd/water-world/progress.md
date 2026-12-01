# SDD ledger: lane-water-world (Plan 2C, the water world)

Branch `lane-water-world`, from `origin/dev` 7b27c76 (2026-11-30, cloud session, Linux container).
Plan: `docs/superpowers/plans/2026-09-18-phase-2-water-c-world.md` (16 tasks). Its section
"Amendments: lane-water-world drift check" (AM-1..AM-26) is authoritative over the task text.
Parallel lanes: `lane-water` (Plan D abilities), `lane-water-gear` (Plan B gear/sound). Coordinator:
session_01RfGAouYW6XPdgB7P1aKzJR.

## Drift check and self-review (2026-11-30)
Two read-only reviewers checked Tasks 1-8 and 9-16 against dev. Findings were folded into the plan as
AM-1..AM-26 plus global text fixes (no heavy.py, Linux paths, trailers, ledger path,
`--mod-namespace avatarbending`). Main findings: Plan C would have overwritten D's
`WaterGameTestSupport` (AM-1); `WaterBendingTarget` exists (AM-4); `WaterScrollItem extends
ScrollItem` breaks `FireScrollGameTests` (AM-8); 16 ability lang keys break `AbilityLangTest`
(AM-6); Plan B is absent so loot tables naming B items would not parse (AM-11); the rite had no
real-play path after D-R2 (AM-14) and was never installed into D's seam (AM-15); no batch names and
no clock restore (AM-2); five geometry bugs (AM-16..19); and the structures were far below the
owner's bar (AM-20..25).

## Rulings
- Ruling: WW-1 Plan C's test helpers live in a new `WaterWorldTestSupport`, not in D's
  `WaterGameTestSupport` - D's lane edits that file now; one owner per file avoids conflicts -
  cost if wrong: two small support classes.
- Ruling: WW-2 Plan C registrations go in holder classes (`WaterWorldBlocks/Items/Entities`) on the
  existing DeferredRegisters, loaded by one `WaterWorldRegistries.bootstrap()` line in
  `WaterRegistries.register` - Plan B appends to `WaterBlocks/WaterItems` in parallel; this keeps
  the two lanes' edits in different files and still registers each DeferredRegister once (P-32) -
  cost if wrong: field names to move after integration.
- Ruling: WW-3 an armed full-moon offering TEACHES phase_change at once; Plan D's counter only
  completes the rite (AM-14) - a client cannot cast an unlearned family's counter (D-R2) - cost if
  wrong: phase_change comes one step earlier than the spec's sequence.
- Ruling: WW-4 loot tables leave out Plan B items until Plan B's ids exist in `registry/*.java`; the
  generator detects them, so re-running it after B merges restores them (AM-11) - an unknown item id
  drops the whole table in 1.20.1 - cost if wrong: thin loot until B lands and the script is re-run.
- Ruling: WW-5 the structure geometry of Tasks 8-15 is replaced by the AM-20..25 briefs (mechanisms
  and test contracts kept) - the planned geometry was boxes on grids, below the owner's bar -
  cost if wrong: more build time; the GameTests are the safety net.
- Ruling: WW-S1 each template stays <= 112 x 112 horizontally (single-piece jigsaw, start-chunk
  corner, 8-chunk reference radius, 12-block beard) - cost if wrong: a city cut off at a chunk
  edge; Task 16's generate test catches it.
- Ruling: WW-6 the renderer finds Chromium through `CHROME_PATH`, the Windows path or
  `/opt/pw-browsers/chromium` (commit 3eb68e1, `render_textured.py`) - cost if wrong: none.

- Ruling: WW-7 (coordinator ruling N-5) lane-npc-avatar registers every `scroll_<family>` item
  (`registry/ElementScrolls`); this lane registers only `hama_scroll` and deletes its 12 water
  scroll models/textures (add/add). Loot names the NPC lane's ids and leaves them out until they
  exist (WW-4). `scroll_bloodbending` never appears in water loot (C-3); the coordinator was asked
  to drop it or route it through P-7 - cost if wrong: a second, consequence-free bloodbending source.

- Ruling: WW-8 (coordinator) Tui and La are this lane's koi entities (Task 5) with the
  harm -> eclipse listener; lane-creatures makes only ambient koi. Later reuse of its koi
  model means switching to its entity type and keying the listener on tag
  `avatarbending:oasis_spirits` - cost if wrong: two koi renderers.
- Creature spawn points (lane-creatures relay): `creature:koi_anchor` (oasis pond),
  `creature:polar_bear_dog` (Southern village), `creature:eel_hound` (city docks), in npc_points.json.

## NPC spawn points (for lane-npc-avatar and lane-creatures)
File: `docs/superpowers/sdd/water-world/npc_points.json`, keyed by structure name; each entry has
template-local `x, y, z` (a free foot cell), `role`, `facing`. Roles prefixed `creature:` are for
lane-creatures (`koi_anchor r=3` = circle centre and radius). Nothing is placed in the world for
them (P-3); convert to world coordinates with the structure piece's position and rotation.
- `agna_qela` (36): armory_warrior, canoe_bender x5, chief_arnook, creature:eel_hound x5, creature:koi_anchor, guard x11, healer x2, pakku, princess_yue x2, villager x7
- `banyan_grove_tree` (2): swamp_elder, swamp_villager
- `fire_nation_prison` (0): 
- `foggy_swamp_village` (16): skiff_poler x4, swamp_child, swamp_villager x11
- `southern_village_raided` (17): child x3, creature:polar_bear_dog x4, southern_elder, villager x6, warrior x3
- `southern_village_rebuilt` (28): child x2, creature:polar_bear_dog x5, southern_elder, villager x9, warrior x11

## Open items
- Plan B dependency: re-run `generate_water_loot.py` and re-render the structures with B blocks after
  B merges into dev; add Task 12's live ice-dodging marker test.
- `counterCompletesArmedRite` (D's deferred test) is written by whichever lane merges second.

## Milestone log
- M1 (Tasks 1-2) DONE: dee7c1e (NBT writer + npc_point helpers, arena, WaterWorldTestSupport),
  e3a067d (carved ice x3, totem pole, moon gate arc; art for every Plan C block/item; holder
  registration WW-2). 1480 unit, 569/569 GameTests. RED-proofs: melt check, arena size, decor loot.
  Plan bugs fixed: totem end-grain texture overwrote the owl; moon gate arc boxes were mirrored and
  not circular. Evidence `evidence/water-world/task2_blocks.jpg`, judged by the controller: totems
  and moon gate read well; carved ice shows a faint lighter tile edge (minor, open). Not reported to
  the coordinator alone: dev moved while M2 ran in the tree; M1+M2 are reported together.
- M2 (Tasks 3-7) DONE: e781738 (Pakku's drill), 816e74d (healing hut), c076819 (Spirit Oasis
  offering/blessing/rite installed in D's WaterPlanHooks seam, Tui and La, koi eclipse), b65132a
  (canal lock, WaterBendingTarget notified-not-edited through WaterWorldEdit.applyWater), fba9582
  (hama_scroll only, N-5; config-gated loot condition; six loot tables). RED-proofs reported for
  every key test. Merged ww-mech2, ww-villages (structures pass 2) and origin/dev (3d5702c);
  loot regenerated with ElementScrolls ids (Plan B ids still left out). Verified on the merge:
  `./gradlew test` 1630/0 failures, `runGameTestServer` "All 704 required tests passed".
  Finding for lane-water: `WaterCastPathGameTests.theRiteAllowanceOnlyAdmitsTheCounterWhileArmed`
  calls `setRite(null)` without restoring the previous rite, so the real rite is inert for the rest
  of a GameTest run (our tests do not depend on the live hook).
- M3 (structures): villages accepted at pass 2 (merged); city pass 2 running on ww-city.
- M4 (Tasks 8-16) DONE: 63f3dd9 (worldgen JSON for all six structures; Southern pool raided 3 :
  rebuilt 1; exclusions southern->agna_qela 10, banyan->swamp village 6, prison->caldera_town 4),
  f679f3e (swamp elder: SwampElderRules + seat, 16 emeralds after phase_change, refuses
  bloodbenders), 11e0bb3 (every template at its contract size and counts; lock, drill, healing
  trial and oasis offering/no-freeze run in the real pieces; every water template loads by id),
  a1e9557 (Structure.generate assembles every structure at far chunks, ground layer on the natural
  top block; every chest names a loaded table). The jigsaw test found the Southern village sunk one
  block: start_height -4 -> -3 (no .nbt change). Controller fix: `BloodbendingSwitch` test override,
  because Forge's config file watcher reloaded `bloodbending.enabled` mid-test once.
  The same race can hit lane-water's `WaterCastPathGameTests` (it also flips WaterConfig).

## Structure review log (controller reads every contact sheet)
- ww-villages pass 1 (17d048d): prison accepted (black keep, red bands, beam-hung cages, Hama cell).
  Swamp accepted (stilt huts among mangroves, routed boardwalks to the fire-pit platform; weak: leaf
  roofs read as bushes). Banyan: grove under one canopy, but flat table-top crown, identical
  straight pillars, chamber reads as a brown cave -> pass 2. Raided: tents read as stepped mounds,
  grey igloos, stray-block noise -> pass 2. Rebuilt: reads as a European castle (merlons, square
  towers) -> redo in Water Tribe language, pass 2.
- ww-villages pass 2 (ad4db89), ACCEPTED: rebuilt now a white/blue ice town with round spired
  towers, curved smooth-topped wall, bone-ribbed arched gates, domes and vaulted halls, readable
  plaza emblem (weak: heavy blue bands on towers, lumpy small domes). Raided: steep hide cones with
  skirt bands and crossed poles, white igloos, clutter removed (weak: chunky stair texture).
  Banyan: domed irregular crown with emergent masses, tapered leaning mixed-bark prop roots (weak:
  chamber upper part still solid wood). Swamp: five huts got woven root cone roofs.
  Sizes: raided 64x24x64, rebuilt 80x28x80, swamp 72x30x72, banyan 96x52x96, prison 27x14x21;
  Southern start_height -4.
- ww-city pass 1 (0ec176a): city 112x92x112 ACCEPTED as base - from the bay it reads as Agna
  Qel'a: sheer white wall with buttresses, recessed arches, spired towers and a large carved
  emblem over the blue-ice water gate; tiers curving up to a five-tier spired pyramid palace
  with a 24-step grand stair and totems; jagged ice cliffs on the flanks. Weak: merlons on the
  wall top, spike field a narrow fringe (bay 13 deep), thin canals, sparse middle tiers, speckly
  snow caps. Palace accepted (weak: plain upper tiers, cauldrons read as lumps). School and huts
  accepted. Canal lock piece = plan geometry. Spirit Oasis FAILS: small garden box under a flat
  blue cliff slab -> pass 2 (sculpted cove, wide waterfall, dense garden, rock works, arched
  bridge). The full city crashes the stock renderer (Chrome heap); the agent used a tiled
  renderer (not committed).
- ww-city pass 2 (a60b1db), ACCEPTED and merged (527c917): Spirit Oasis rewritten as a lush
  cove (cliff wraps three sides with planted terraces and ice drips, 3-wide waterfall into a plunge
  pool and round koi pond, arched calcite moon bridge, cherries, bamboo, boulders, moon gate in a
  white wall onto the palace terrace; weak: a few stray floating leaf blocks, tall cliff vs a
  14-deep garden). Wall top smooth (no merlons). Spike field: three staggered rows across the bay
  (15 deep), 41 spikes leaning outward. Sizes and contracts: `structure-contracts.md`.

## Final verification (2026-11-30, after merging origin/dev)
`./gradlew test` 1800 tests, 0 failures. `runGameTestServer`: run 1 failed lane-water's
`bloodbendingServerFlagRefusesEvenAtFullMoon` (Forge's config watcher reloaded
avatarbending-water-server.toml in the same second; the race BloodbendingSwitch fixed for Plan C's
tests); runs 2-3 failed lane-creatures' `aDrivenBisonTakesOffClimbsThenSinksAndLands` deterministically
(plain origin/dev: 799/799 green, so the plot shift from our added tests exposed a one-column
surface sample; fixed by clearing the flight volume in that test); run 4 "All 823 required tests
passed". The fire flake did not show.

## Position-independence audit (new LANE_RULES section, 2026-11-30)
c40788e2: every Plan C test that uses its plot calls `WaterWorldTestSupport.seal` (a stone shell
just outside the bounds, falling blocks discarded; `sealedArena` also clears the empty arena's
interior; real pieces are never cleared). Oasis koi count bounded to the plot (it could count a
neighbouring oasis's koi). Config only via `BloodbendingSwitch`. Verified: water tests green on two
runs and on a run with 30 dummy tests shifting every plot; the only failure in all runs is the earth
lane's `BadgermoleGameTests.calmWearsOff`, which fails the same way on clean origin/dev. Unit 1956/0.

## In-game check (recorder scenes, merged a0d19650)
`showcase/WaterScenes` adds scene:water_healing, water_drill, water_rite, water_lock and
water_view_<structure> for all six structures (driving the real trial code). Controller read the
sheets (`evidence/water-world/ingame/`): the city in game matches its textured render (emblem wall,
spike field, palace); the oasis reads well at night. Findings: (1) bay/canal water reaches the
template edge and floods out on land -> containment fix (sonnet, lane-water-world); (2) trial and
rite moments read weakly (thin lit-target ring, no awakening effect, static rite, small dark koi,
subtle lock rise, dim hut) -> VFX polish (sonnet, worktree ww-vfx); (3) swamp skiffs and ice-dodging
markers absent until Plan B lands; (4) on the flat recorder world the city's lowest two layers are
cut (start_height -5 below y -64; worldgen in real terrain is tested OK); (5) the sheet header
prints the default ability id for scenes.

## 2026-12-01 work block (session_01RfGAowXwAkj49WvCirHKLA)
- Water containment (WIP 4a11400a finished, 2691b823): every water .nbt has 0 uncontained cells
  (agna_qela 55->0, southern_village_raided 178->0, rebuilt 200->0; the committed agna_qela.nbt was
  stale). agna_qela.py and southern_village.py now call `assert_water_contained`. Evidence
  `evidence/water-world/water_containment.jpg`. Judgement: the village sea edge is a natural ice/snow
  floe rim; the blue-ice caps on the tier-4 pipes are a small visible change (light tops on navy
  pipes), acceptable; the cliff-fall seal is invisible. Rebuilt village not rendered.
- Trial/rite VFX (WIP 6775d361 finished on ww-vfx, 09a1bafc, merged 2a3a9dc9): WaterWorldVfxTest builds
  every spec; offering pillar only when ARMED. Sheets `evidence/water-world/ingame/water_*_vfx.jpg`.
  Lead judgement: drill PASS (clear shell on each target), rite PASS (pillar, player visible),
  healing PASS (orb follows the chi map, large translucent bubble), lock marginal PASS after round 3
  (spray and mist along the chamber and rings at the caster read; the surge ribbons do not).
- Ruling: WW-7 the lock bend stays as spray + rings after 3 rounds - cost if wrong: one more polish task.
- Tests at 41ca3b39 (dev merged): unit 2459/0, GameTests all 1472 required passed.

## RESUME POINT (2026-12-01, after READY TO MERGE of 41ca3b39)
Done: containment and trial/rite VFX finished, merged, tested, reported READY.
Open findings (no task in flight, no WIP branches; ww-vfx and lane-water-world-vfx-wip are merged
and may be deleted):
1. Lock VFX: the gate surge ribbons are not visible at recorder distance (WaterWorldVfx lock specs);
   a water-wave mesh along the chamber would make it read as a surge.
2. Koi trails (Tui white / La black) were never in frame in any scene: record a koi close-up
   (scene with SpiritKoi near the camera) and judge the glow.
3. Recorder sheet titles for scene takes read "fire_fists" (label quirk, recorder lane).
4. Southern village rebuilt containment rim not rendered (raided one was).
Next step for a fresh session: merge origin/dev, then items 1-2 (one sonnet implementer, max 3
record rounds), test, READY.
