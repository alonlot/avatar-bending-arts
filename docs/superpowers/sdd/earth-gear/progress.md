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

## RESUME POINT
M1 committed and pushed. Next: M2 = Task 1 remainder (sound layers + sounds.json), Task 2 (other ten armor sets + sculpted helmets), Task 3 (set effects), Task 4 (other nine weapons with 3D models).
