# SDD ledger: lane-earth-gear (Plan 3D, earth equipment)

Branch `lane-earth-gear`, from origin/dev 7b27c76 on 2026-11-30 (cloud session, Linux container).
Plan: `docs/superpowers/plans/2026-09-18-phase-3-earth-d-equipment.md`. Spec authority:
`docs/superpowers/specs/2026-09-17-earth-kingdom-design.md`.

## Drift check of Plan 3D against dev (2026-11-30)

| Plan assumption | On dev | Ruling |
|---|---|---|
| Worktree `C:\...\phase-3-earth`, Gradle through `heavy.py` | Linux container, branch `lane-earth-gear` | D-1: run `./gradlew` directly; at most 2 Gradle processes (LANE_RULES). |
| Order 3A -> 3C -> 3D -> 3B; `EarthItems`/`EarthBlocks` created by 3C | 3C not run; `EarthItems`, `EarthBlocks`, `EarthEntities`, `EarthSounds` are 3B Task 1 stubs (P-29) | D-2: extend the stubs in place, never a second `register(modBus)` line (P-32). |
| Task 1 creates `EarthSoundNames`, `EarthSoundLayers`, `EarthSounds` | already on dev with 3D's API (3B T1 stub): 93 names, `play`, `get`, `cue`, `hero`; no `sounds.json` entries; stub layer table | D-3: Task 1 shrinks to: named handles, the real `EarthSoundLayers` table, the `sounds.json` generator, subtitles, tests. |
| `EarthArmorEffects`, `SurveyorsChains` created by Task 3 / Task 5 | stubs on dev; `SurveyorsChains` is already Task 5's exact code | D-4: fill `EarthArmorEffects` in place; Task 5 adds only the item and entity. |
| Armor helper `earthArmorPiece("id", ...)` | `AbilityLangTest` scans `register\w*("id"` in `registry/*.java` for stale lang keys | D-5: the helper is named `registerArmor`, so every id stays visible to the scan. |
| ElevenLabs key file `C:\Users\alonl\eleven_key.txt` | env `ELEVENLABS_API_KEY`; proxy injects it (`ELEVENLABS_KEY_VIA_PROXY=1`) | D-6: Task 14's generator follows `build_scripts/generate_fire_sounds.py` on dev. |
| No GUI; verification = tests + structure renders | owner's bar (HANDOFF section 1): items must look like the show, verified by eye | D-7: every visual asset is rendered in the real client by `build_scripts/earth/gear_showcase.sh` (lane-built harness) and the contact sheet is read and committed under `docs/superpowers/evidence/earth-gear/`. |
| Deviation 1: flat textures only (no sculpted helmets) | owner wants "very good textures and models" | D-8: hand-held weapons get 3D box models (`forge:separate_transforms`: flat icon in GUI, 3D in hand). Sculpted helmets (conical helmet, Dai Li hat, straw hat) are scheduled as custom `HumanoidModel` layers in the armor milestone, not deferred. |
| Commit trailer "Sonnet 5.5 / Opus 5.5" by CONTROLLER_RULES | LANE_RULES trailers | D-9: `Co-Authored-By: Claude Opus 5.5` + this session's `Claude-Session:` line. |
| Task 13 appends to 3C's `loot_tables/chests/earth_*.json` | 3C (lane-earth-world) has not created them | D-10: Task 13 runs after lane-earth-world lands its loot tables; until then 3D items are creative-tab only. |
| Recorder on `origin/recorder` | does not exist yet | D-11: use the lane harness above; switch to the recorder when it is merged. |

## Rulings (this lane)

- Ruling G-1: the war hammer also gets +1.0 `generic.attack_knockback` (a heavy blunt head throws a target back, as Gow's hammers do) — earth spec 6 names the hammer, not its numbers — cost if wrong: one attribute line.
- Ruling G-2: the meteorite lockpick only works on iron doors and iron trapdoors and needs a learned metalbender (plan Task 6 ruling); a wooden door is untouched — cost if wrong: one condition.
- Ruling G-4 (LANE_RULES sound ownership, merged from dev after M1): `lane-earth` owns the earth sound catalog (`EarthSounds`, `EarthSoundLayers`, `sounds.json` earth entries, generator, manifest) and every ability cue. Plan 3D Task 1 (ability-cue layers and primaries) and the six ability hero cues of Task 14 move to `lane-earth`. This lane adds only its own item / badgermole / gate cues (`earth.item.*`, `earth.lesson.*`, `earth.badgermole.*`, `earth.gate.*`, heroes `badgermole_rumble`, `neutral_jing_gate`) INTO that catalog after merging `lane-earth` and checking its manifest — cost if wrong: two lanes regenerating the same cue.
- Ruling G-3: milestone 1 registers only the Si Wong set of the 39 armor pieces (the piece 3B needs); the other ten sets come in the armor milestone with their own art — cost if wrong: none (ids unchanged).

## Milestones

### M1 — the four items Plan 3B waits on (2026-11-30)
- `WAR_HAMMER` (`EarthMeleeWeaponItem`: 7 + iron 2 damage, -3.2 speed, +0.5 reach, +1 knockback; 3D hand model, flat icon).
- `SI_WONG_SANDBENDER_HELMET` (+ chest, leggings, boots; material `avatarbending:si_wong_sandbender`); `EarthArmorEffects.immuneToDustBlind(Player)` is real: true only with the helmet in the head slot.
- `METAL_CABLE_SPOOL` (stacks to 16, tooltip; the grapple is Plan 3B's), `METEORITE_INGOT` (metalbender lockpick on iron doors / trapdoors, `earth.item.lockpick` sound), `EARTH_KINGDOM_COIN`.
- `EarthArmorMaterials` (all 11 materials), `MetalbendingEligibility` (+JUnit), `EarthBenders`, `EarthEquipmentTestSupport`, `EarthGearGameTests` (9 tests, batch `earth_gear`).
- Scripts: `earth_pixels.py`, `generate_earth_weapon_textures.py`, `generate_earth_metal_textures.py`, `generate_earth_armor_textures.py`, `earth_gear_lang.py`.
- Harness: `client/earth/dev/GearShowcase.java` (inert unless `-Davatarbending.gearShowcase`), `build_scripts/earth/gear_showcase.sh`, scenes under `build_scripts/earth/scenes/`.
- Verified: `./gradlew test` 1483 green; `runGameTestServer` 576/576 green. Fail-first: making the head-wrap check also accept a held helmet turned `theSandbenderHeadWrapIsImmuneToDustBlindness` red; letting any earthbender use the lockpick turned `meteoriteIsJustMetalToANonMetalbender` red; exactly those 2 failed; sources restored.
- Evidence: `docs/superpowers/evidence/earth-gear/m1_priority_items.jpg` (in-game, read). Judgement: the
  icons read clearly in item frames and the hotbar (banded iron hammer with green grip, wooden cable
  reel, near-black meteorite ingot with flecks, square-holed copper coin, sandbender wrap with
  goggles). Worn, the Si Wong set reads as a desert sandbender: wrapped head, brass goggles, tan robe
  with green sash, dark trousers, shin wraps. The hammer's 3D model sits with the grip in the fist in
  third person (fixed after the first render showed the fist on mid-shaft) and reads as a heavy
  banded hammer in first person. Weak points: the head wrap is a flat box (no sculpted folds), the
  first-person hammer still fills the right edge of the view.

### M2 weapons — Plan 3D Task 4, the other nine melee weapons (2026-11-30)
- `HAMMER_AND_CHAIN` (8 dmg, -3.4 speed, +2.0 reach), `METEOR_HAMMER` (5, -2.8, +2.5), `KAMA` (a real `HoeItem`: tills soil), `EARTH_ARMY_AXE` (`AxeItem`), `EARTH_ARMY_SPEAR` (+1.0 reach), `EARTH_ARMY_POLEARM` (+1.5), `EARTH_KINGDOM_DADAO` (7, -2.9), `HOOK_SWORD` (`HookSwordItem`), `KYOSHI_KATANA` (`SwordItem`); stats and ids exactly as the plan (fire owns `dadao` / `spear`). Reach is `forge:entity_reach` through `EarthMeleeWeaponItem`.
- `core/earth/EarthEquipmentRules` with ALL of Task 3 Step 2's constants and methods (the armor work uses the rest) + `EarthEquipmentRulesTest` (5 JUnit). `world/earth/EarthWeaponEvents`: a hook sword in each hand adds a transient +1.5 `entity_reach` modifier each server tick, removed when either is put away.
- Art (`generate_earth_weapon_textures.py`, war hammer untouched): nine 16x16 icons painted on an integer diagonal grid (t = x - y along, s = x + y across) so every shaft and edge is an unbroken staircase; 1px outline, light from the top left. Nine 3D hand models (`forge:separate_transforms`, flat icon in gui/fixed) built from one shared 32x32 parts atlas (`earth_weapon_parts.png`). Models are mirrored so edges and heads sit on -x like vanilla tools (forward in third person, toward the screen centre in first person); the third-person transform tilts each weapon up (15-40 degrees) with the translation solved so the fist stays on the grip the war hammer was fitted to; first-person scale 0.4 (0.32 for long weapons).
- Ruling G-5: the hammer and chain and the meteor hammer are modelled as held mid-swing (rigid chain / S-curved rope ending in the hammer or weight), so they read as long in hand; a swinging chain needs a custom renderer — cost if wrong: a BEWLR later.
- Tests: `EarthWeaponGameTests` (batch `earth_weapons`, 8): reach of every weapon applied to a real player as `EarthGearGameTests.wield` does; chained hammer heavier and slower than the meteor hammer which flies furthest; real tool classes; dadao vs katana; durability per blow; hook swords paired -> +1.5 via the real `updateHookSwordReach`, single -> none, applied once, removed when one is put away; a hook sword does not hook onto a katana or dadao; the kama tills dirt (not stone) through `useOn`. `./gradlew test` 1488 green; `runGameTestServer` 590/590 green.
- Fail-first: `hookSwordReachBonus` returning 0 -> JUnit `hookSwordsExtendReachOnlyWhenPaired` red. One GameTest run with the reach modifier dropped from `EarthMeleeWeaponItem` + the kama registered as a `SwordItem` (+ the rules break) -> `longWeaponsCarryRealEntityReach`, `theChainedHammerOutweighs...`, `theWarHammerHits...` (earth_gear), `theKamaTillsSoil`, `earthArmyIssueUsesTheRealToolClasses`, `hookSwordsExtendReach...` red (6). Removal branch of `updateHookSwordReach` disabled alone -> exactly `hookSwordsExtendReachOnlyWhenHookedTogether` red ("putting one sword away ..."). Sources restored.
- Open finding: `FlameChargeGameTests.theDashKeepsPushingAlongTheLineFadingThenEnds` ("the dash is running, elapsed 0": the construct never ticked in 4 ticks) failed in 2 of 6 full GameTest runs on identical Java, at load average 7-16 on this 4-core box; fire-lane code, untouched here. A second timing flake next to the known `theWallLightsALineOfFire`.
- Evidence: `docs/superpowers/evidence/earth-gear/m2_weapons.jpg` (in game, read; cropped and tiled from the `build_scripts/earth/scenes/earth_gear_weapons.txt` shots). Judgement: in item frames all nine icons are told apart at a glance — leaf-bladed spear with green tassel, broad guandao blade, banded sledge on a chain with a hand ring, two iron weights on a rope, crescent-bit axe, sickle kama, broad clipped dadao with ring pommel, hook sword with its crook and crescent guard, slim katana with gold tsuba and green hilt. In hand every weapon sits with the fist on its grip (stands, the player in third person, first person), the long weapons read as long (the polearm and spear reach well above the player's head), the hook swords read unmistakably as a hooked pair, and the Kyoshi katana shows its pale-diamond green wrap. Weak points: the meteor hammer's weights are bevelled cubes, the hammer and chain is rigid (no swing), the katana is straight (a 22.5-degree element kink looked like a bent blade, so the sori was dropped for a kissaki), the dadao's ring pommel is square, and the spear and polearm icons share a palette and differ mainly by head shape.

## RESUME POINT
M1 committed and pushed. Next: M2 = Task 1 remainder (sound layers + sounds.json), Task 2 (other ten armor sets + sculpted helmets), Task 3 (set effects), Task 4 (other nine weapons with 3D models).
Task 4 done (M2 weapons above, committed on a worktree branch, not pushed); `EarthEquipmentRules` is complete for Task 3.
