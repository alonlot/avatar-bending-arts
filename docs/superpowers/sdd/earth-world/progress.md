# SDD ledger: earth world lane (Plan 3C)

Branch `lane-earth-world`, created from `origin/dev` 7b27c76 on 2026-11-30 (cloud session).
Plan: `docs/superpowers/plans/2026-09-18-phase-3-earth-c-world.md`. Spec: earth spec section 4.
Other earth lanes: `lane-earth` (3B abilities), `lane-earth-gear` (3D equipment).
Builder brief for structure agents: `structure-brief.md` (this folder).

## Drift check of Plan 3C against dev (2026-11-30)

| Plan says | dev has | Ruling |
|---|---|---|
| Task 2 creates `EarthBlocks` / `EarthItems` and adds two `register(modBus)` lines | stubs exist, registered once in `AvatarBending` | W-1 |
| Task 1 copies the rendering skill and render scripts from 1E | already on dev | W-2 |
| Windows paths, `heavy.py` memory lock | Linux container | W-3 |
| GameTests without `batch` | dev runs batch-per-class | W-4 |
| `helper.relativePos(cart.blockPosition())` in the chute tests | mirrors x/z in 1.20.1 | W-5 |
| `EarthItems.SCROLLS` built in a loop | `AbilityLangTest` scans literal `register*("name")` calls | W-6 |
| renders saved to `.superpowers/sdd/phase-3/renders/` | lane rules: evidence under `docs/superpowers/evidence/<lane>/` | W-7 |
| structure generators in the plan (run clean) | v0 renders do not read as Earth Kingdom | W-8 |
| `export_assets.py` default namespace | defaults to `hogwartsmagic` | W-9 |

Ruling: W-1 3C extends the stubs `registry/EarthBlocks` and `registry/EarthItems` in place, each in a
"Plan 3C" section; `AvatarBending.java` is NOT touched (P-32: a second register line crashes
startup) - cost if wrong: none.
Ruling: W-2 The skill and `render_textured.py` / `render_flythrough.py` already on dev are used.
Both render scripts get one small change: `AVATAR_CHROME`, else `/opt/pw-browsers/chromium` when it
exists, else the old Windows Chrome / `channel='chrome'` logic. The plan's "never edit them" rule
was for byte-identical merging with 1E, which is already merged - cost if wrong: a trivial conflict
if another lane patches the same lines.
Ruling: W-3 Gradle runs directly (`./gradlew test`, `./gradlew runGameTestServer`), at most two
builds at once in this container, never two on the same build dir - cost if wrong: none.
Ruling: W-4 Every 3C GameTest class has its own batch (`earth_world_gate`, `earth_world_chute`,
`earth_world_awakening`, `earth_world_data`) - cost if wrong: none.
Ruling: W-5 Chute tests compare absolute block positions (`cart.blockPosition()` vs
`helper.absolutePos(...)`) - cost if wrong: none; the relative form failed for the wrong reason.
Ruling: W-6 The 14 scrolls are registered by literal `registerScroll("scroll_<family>", "<family>")`
calls (FireItems pattern) and `EarthItems.SCROLLS` is a map over those fields, so the lang scan
sees them - cost if wrong: none.
Ruling: W-7 Evidence JPEGs under `docs/superpowers/evidence/earth-world/`, work-in-progress PNGs
under `docs/superpowers/evidence/earth-world/wip/` (not committed) - cost if wrong: none.
Ruling: W-8 The plan's generators are the starting point only. Each structure is rebuilt for the
show's look (upturned-eave hip roofs, pagoda gatehouse, Ba Sing Se style battered wall and rings,
terraced Omashu spire, huge Earth Rumble cavern), larger where the limits allow (town <= 116,
Omashu and Earth Rumble <= 128 per axis). Template names, loot ids, gate rules (<= 96 per gate,
`audit_gates`) and the block ids stay as the plan fixed them - cost if wrong: worldgen JSON
`start_height` values must follow the new templates (checked by the data GameTests).
Ruling: W-10 Template height cap in `EarthWorldDataGameTests` raised from the plan's 96 to 128:
Omashu is a spire city about 111 high with `terrain_adaptation: none`; the world is 384 high, the
horizontal 128 limit (createReferences) is the one that matters and is unchanged - cost if wrong: none.
Ruling: W-11 The badgermole cavern moves from Plan 3D to this lane (coordinator ruling, 2026-11-30).
Ruling: W-12 Earth scrolls come from lane-npc-avatar's `ElementScrolls` (coordinator ruling);
`EarthItems.SCROLL_*` removed, loot tables already named the same ids.
Ruling: W-15 World sounds go into lane-earth's single catalog (coordinator rule): a new
`EarthSoundNames.WORLD` list (4 `earth.world.*` cues + the 6 `earth.gate.*` trial cues, moved out of
Plan 3D's MOMENTS because this lane owns the trial), generated once each through
`generate_earth_sounds.py` (10 cues, 108 credits, one test cue first), `sounds.json` entries with
subtitles, and `EarthSoundAssetsTest.requiredEvents` now includes WORLD. Gate open/close, chute
launch and awakening play them through `EarthSounds.play` over one vanilla layer - cost if wrong:
a merge conflict in lane-earth's catalog files (all edits are appends).
Ruling: W-16 Badgermole trial controller (bda3c98): beat 2 passes when the JingMeter is full AND
held full for 2400 ticks (`LISTEN_FULL_TICKS`; the meter alone fills in ~5 s and the spec says
"several minutes", "should not be softened"); only earth casts and melee attacks fail it (no
cross-element cast hook exists; projectiles not covered); trial progress is not persisted (a
restart starts over; the pass persists through the blind bandit flag + MASTER tier); only
earthbenders run a JingMeter, so only they can take the trial; teaching seismic sense is
lane-earth's listener on `BadgermoleLessonEvent` - cost if wrong: one constant / a follow-up hook.
Ruling: W-9 Always pass `--mod-namespace avatarbending` to `export_assets.py` - cost if wrong:
mod blocks render as missing.

## Status

| Task | State |
|---|---|
| 1 tooling, `earth_nbt.py` | DONE (extracted from the plan; render scripts patched, W-2) |
| 2 earthbent gate | DONE |
| 3 chute lift pad + tracker | DONE |
| 4 awakening stone | DONE |
| 5 scrolls + loot tables | DONE |
| 6 walled town | DONE 2 rounds, committed (112x48x112, evidence `walled_town_*.jpg`) |
| 7 Omashu | DONE 3 rounds, committed (122x118x124, conical, GRADE 24) |
| 8 Earth Rumble | DONE 2 rounds, committed (100x75x100, start_height -55) |
| worldgen JSON + biome tags | DONE for all four; structure-load GameTests for all four |
| badgermole cavern (W-11) | DONE 2 rounds (63x45x35 + 3 maze layouts, start_height -30) |
| cavern trial controller (W-16) | DONE bda3c98: beats 1-3, re-stamp, event; 9 GameTests, fail-first shown |

## Verification (2026-11-30)

- 28dac25 + 65fd7ff: `./gradlew test` 1493 tests, 0 failures. `runGameTestServer` 581/581 pass
  (567 dev baseline + 5 gate + 2 chute + 5 awakening + 2 data).
- Fail-first, one run with three mutations: gate opens only the hit block -> 3 gate tests red
  (whole gate, flood cap, stays-open); chute pad without the earthbender check ->
  `strikesAndNonEarthbendersDoNotLift` red; awakening `barefoot = true` -> `bootsPreventAwakening`
  red. Restored, tree clean.
- Shared-file touch: `FireScrollGameTests.everyScrollTeachesARegisteredFamilyRoot...` counted every
  ScrollItem as fire (27 vs 13 after the earth scrolls); it now checks a scroll when its item is a
  fire scroll or it teaches a fire ability (a mis-wired fire scroll is still counted).

## Ready for other lanes

Pushed and reported to the coordinator: `EarthBlocks.EARTHBENT_GATE`, `CHUTE_LIFT_PAD`,
`EARTH_AWAKENING_STONE`, `EarthItems.SCROLL_*` / `SCROLLS`, the three chest loot tables.

## NPC spawn points (for the NPC lane)

Each generator writes `docs/superpowers/sdd/earth-world/npc_spawns/<template>.json`: a list of
`{role, pos: [x, y, z], note}` in structure-local coordinates (feet position). To place an NPC in
the world, add the structure piece's origin and apply its rotation. Roles: see `structure-brief.md`.

## Evidence judgements

- Block swatch (`wip/earth_blocks_swatch_close.png`): the gate reads as one continuous stone slab
  with vertical draw-marks, clearly not stone bricks; the stripes repeat per block, a mild corduroy
  look. The awakening stone's carved emblem reads at a glance. The chute pad's chevron is hidden by
  the rail on top (expected).

## RESUME POINT

PAUSED by the coordinator (owner order), 2026-11-30 21:10. Tree clean at the pause; no agents or
builds running. On RESUME: (1) wire lane-earth-gear's reward helper into the trial PASSED step;
(2) check its BadgermoleEntity implements BadgermoleTrialActor and test beat 3 with it;
(3) wire creature markers when lane-creatures publishes CreatureSpawns; all coding via sonnet
sub-agents (LANE_RULES "Process").

Milestone 3 (9fd1ede + this note): cavern trial controller (bda3c98), world/trial sounds (08d8b75),
conical Omashu (ee0e35f), dev merged (49d0da9 era). `./gradlew test` green. `runGameTestServer`
833/835 in three runs: `WaterWorldEditGameTests.placedIceMeltsBackInAHotBiome` and
`FlyingBisonGameTests.aDrivenBisonTakesOffClimbsThenSinksAndLands` fail on this branch; on a
clean dev worktree the bison test (and BadgermoleGameTests.calmWearsOff) also fail and the ice test
passed; with this lane's trial GameTests disabled the ice test still fails, so not the trial
controller. Coordinator: both are being fixed by their owners. Open: wire lane-earth-gear's reward
helper into the trial PASSED step when it lands; coordinate BadgermoleEntity as the beat-3 actor.

Milestone 2 (60e1200, Omashu polish + dev with lane-earth 3B Tasks 3-5): test green, GameTests 688/688.
Milestone 1 reported READY TO MERGE (2026-11-30): Tasks 1-8 + badgermole cavern, dev merged
(2383e40). Verified: `./gradlew test` green (run 6); `runGameTestServer` 658/658 (run 7). Run 6
had one water-lane failure, `WaterCastPathGameTests.bloodbendingServerFlagRefusesEvenAtFullMoon`,
which passed in run 7 (flake, reported to the coordinator).
Omashu polish round done (see judgement). Open, in order: (2) wire creature markers to lane-creatures' CreatureSpawns
when it is on dev; (3) cavern trial controller / layout swaps (P-8) if the coordinator assigns
them; (4) world/block/ambient sound cues via lane-earth's catalog (coordinator rule), none yet.
- Omashu (round 2): east/west terraces now read as green roofs on every level (terrace-graded
  wall stone, dark band, buttresses, balconies, 246 vines); 20 pavilions between the chute legs so
  the chute runs through the city; terraced gardens and shrines on the south crag; a 15-cell
  palace pond (67..71, 56, 72..74) with a footbridge. Still weak: the lowest ring sits behind the
  9-high city wall, so from outside the base reads as a long plain wall; the south back is mostly
  cliff; plaza roofs are dense close up.
- Omashu (round 3, coordinator note "plateau with a tower"): rebuilt as 7 rings stepping in steadily
  to the summit palace; city wall lowered to 5 so the first ring shows above it; 86 houses, 73
  pavilions, a 16-pad chute with one leg per ring zig-zagging down the west flank. From the bridge
  it now reads as a cone of green roofs crowned by the palace pagoda (controller review of
  `omashu_bridge_approach.jpg`). Still weak: the straight avenue needs deep north rings, so from
  east/west the profile is a long north slope with a near-sheer ~35-block back (a wedge, not a
  symmetric cone); the top two rings carry few houses. Positions: gates (60,25,21)-(64,33,22),
  (60,39,45)-(64,47,46), (60,74,87)-(64,82,88); palace doors (59,74,93)-(60,76,94),
  (64,74,93)-(65,76,94); chests (68,74,99) (68,67,101) (40,25,29) (45,39,45); minecarts on
  S_top (51,73,86) and S_bottom (25,24,46); pond (66..71, 73, 84..85). The pad table is printed by
  `generate_omashu.py`.
