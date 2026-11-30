# SDD ledger: air world (Plan 4C, lane `lane-air-world`)

Plan: `docs/superpowers/plans/2026-09-18-phase-4-air-world.md` (Tasks 1-14). Spec authority:
`docs/superpowers/specs/2026-09-17-air-nomads-design.md` sections 4, 5, 7, 8, 9, 10.
Branch `lane-air-world` from origin/dev 7b27c76 (2026-11-30). Coordinator:
session_01RfGAouYW6XPdgB7P1aKzJR. Lane `lane-air` owns 4A Tasks 8-12 and 4B.

## Drift check against dev 7b27c76 (2026-11-30)

The plan was written for the Windows worktree `phase-4-air` (base 5727180, HEAVY lock wrapper,
`C:/Users/alonl/...` paths). Global amendments, binding on every task:

| Plan text | On dev | Amendment |
|---|---|---|
| `HEAVY <args>` / `python C:/.../heavy.py P4 -- bash ./gradlew` | no lock wrapper in the cloud | run `./gradlew <args>` from the repo root; at most two Gradle processes in the container |
| worktree `C:/Users/alonl/avatar_wt/phase-4-air` | `/home/user/avatar-bending-arts` | use the repo root |
| `git merge master` checks | lanes merge `origin/dev` | merge `origin/dev` at the start of each block and before READY TO MERGE |
| trailer `Claude Opus 5` | LANE_RULES | `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` + `Claude-Session:` line of this session |
| Task 1 Step 1: copy skill + `render_flythrough.py` from the Hogwarts project | both already on dev (skill under `.claude/skills/rendering-minecraft-structures`, `build_scripts/render_flythrough.py`, `build_scripts/render_textured.py`) | skip the copy; `render_textured.py` patched to find `/opt/pw-browsers/chromium` with `--no-sandbox` (Linux container); `pip install playwright` (Python package only, browser is pre-installed) |
| Playwright + system Chrome | Chromium at `/opt/pw-browsers/chromium` | as above |
| Interfaces: `AirState.reduceAttachment(float)` | absent; `getAttachment()/setAttachment(float)` (clamped) | `AirAccess.reduceAttachment` = `setAttachment(getAttachment() - amount)` |
| Interfaces: `AirData.sync(ServerPlayer)` | it is `AirCapability.sync(ServerPlayer)` | `AirAccess.sync` calls `AirCapability.sync` |
| Interfaces: `item.air.SandVialItem` with `color()` | absent: vials are `AirLoreItem`s `AirItems.SAND_VIAL_{RED,YELLOW,BLUE,GREEN}` | `AirAccess.vialColor(ItemStack)` maps those four items to `DyeColor` RED/YELLOW/BLUE/GREEN; no new item class |
| Interfaces: block `avatarbending:moon_peach` | registered id is `avatarbending:moon_peach_crop` (`AirBlocks.MOON_PEACH_CROP`) | generators place `moon_peach_crop` |
| `AirState` tiers / tattoo / temple bar / gliding | present: `clearTier`, `isTierCleared`, `clearedTierCount`, `isTattooed/setTattooed`, `isTempleBarred/setTempleBarred`, `isGliding/setGliding` | none |
| `AirItems.ANOINTING_ROBE` | present (also `ANOINTING_HOOD`) | none |

Per-task drift (anchors in `AvatarBending.java`, `Net.java`, `en_us.json`, `ScrollItem`, `Abilities`,
`BenderState.learn`, `MasteryTier`, `AbilityGameTestSupport`) is scanned by each implementer before
the task and listed below.

### Per-task drift

| Task | Drift | Amendment |
|---|---|---|
| 2 | none: `core.MasteryTier {NOVICE, ADEPT, MASTER}` exists as the plan assumes; `ClientBoundaryTest` scans `core` (so `core/air/temple` is guarded) | none |
| 2 | plan says "5 classes, 30 tests"; the plan's own test code has 31 (TrialAttemptTest has 11) | none (count only) |
| 3 | `AirAccess` assumes `AirState.reduceAttachment`, `AirData.sync`, `item.air.SandVialItem` | per the global table: `setAttachment(getAttachment() - amount)`; `AirCapability.sync`; new `AirAccess.vialColor(ItemStack)` maps `AirItems.SAND_VIAL_{RED,YELLOW,BLUE,GREEN}` to `DyeColor`, `sandDyeId` uses it |
| 3 | `AirBlocks` has no `templeBlock` helper and no 4C section; `AirItems.ITEMS` / `AirBlocks.BLOCKS` already registered once in the 4A block of `AvatarBending` | appended the plan's section at the end of `AirBlocks` (helper registers the `BlockItem` in `AirItems.ITEMS`); no new registration line |
| 3 | `AirTestKit` builds its own channel-less player and a naive floor | delegates to `AbilityGameTestSupport.newNetworkedServerPlayer` (also registers fireball containment) and `buildFloor` (clears blocks left by earlier batches); WIDTH/DEPTH from it |
| 3 | dev rule (AbilityGameTestSupport "BATCHES"): every new GameTest class gets its own `batch` | `AirCourseGameTests` uses `batch = "aircourse"`; later 4C classes get their own batch names too |
| 3 | `en_us.json` air block ends at `item.avatarbending.pilgrim_leggings` (line 226), water keys follow | the 4C air-world keys are inserted right after it, one contiguous block |
| 4 | none in the touched APIs (`BlockStateProperties.LIT`, `LevelAccessor.scheduleTick`, `Vec3.dot/normalize`, `Block.use` 1.20.1 signature all compile as written) | `AirPracticeGameTests` gets `batch = "airpractice"`; lang keys appended after `message.avatarbending.air_trial.abandoned` |
| 5 | plan puts `AirBlockEntities.BLOCK_ENTITIES.register(modBus)` "after the existing `ModParticles` line" | LANE_RULES: registration lines only inside the element's block; added once (P-32) at the end of the Plan 4A air block in `AvatarBending` (after `AirItems.ITEMS.register`) |
| 5 | `BenderState.chi().spend(float)` returns boolean, `MasteryTier.allows` exists; `ClientBoundaryTest` scans `registry` and `entity` (top-level), not `block/air/entity` | none: `AirBlockEntities`, `SpinningBoard` and `GatePanelBlockEntity` reference no client type; client classes live in `client/air` (`AirClientSetup` MOD-bus, Dist.CLIENT, its own class) |
| 5 | `AirGatesGameTests` | `batch = "airgates"` |

## What 4C needs from 4A Tasks 8-12 (lane-air)

| 4A task | 4C use | Hard dependency? |
|---|---|---|
| 8 body passives (air cushion) | the hanging temple's drop is survivable thanks to the cushion (gameplay only) | no |
| 9 hypersensitivity (`SAirCuePacket`, Net id 9) | none; 4C adds no packets | no (Net is append-only; ids shift at merge, harmless) |
| 10-11 glider physics / staff | `AirState.isGliding` (exists); glider landing platform is a structure | no |
| 12 tattoo renderer, head styles, commands | the anointing sets `tattooed=true` (field exists); the arrows on the model are 4A's renderer | no (visual reward appears once lane-air lands Task 12) |

Conclusion: every 4C task can be built now. Merge-conflict surface with lane-air: `AirBlocks`,
`AirItems` (append-only sections), `AvatarBending.java` air block, `en_us.json` air block,
`sounds.json`. Keep 4C appends in their own clearly marked section.

## Rulings (lane)

- Ruling R-AW-ORDER: structures (Tasks 1, 11, 12) are built in parallel with the Java tasks 2-10,
  by the lane controller, because they are the visual centre of 4C and need render iterations;
  Java blocks they place are referenced by id, and R-MANIFEST's GameTest proves the ids register.
  Cost if wrong: a template re-generation when a Java property name changes.
- Ruling R-AW-TESTKIT: `AirTestKit` keeps the plan's API (`floor/player/airbender/bender/clearTiers/
  use/inside/stepOn/hit`) but its floor and player delegate to `AbilityGameTestSupport` (one copy of
  the channel-less-player recipe, plot clearing between batches, fireball containment). Cost if
  wrong: none; a test needing a bare player can still build one.
- Ruling R-AW-BATCH: each 4C GameTest class has its own batch (`aircourse`, `airpractice`,
  `airgates`; later classes follow `air<topic>`), per the dev BATCHES rule. Cost if wrong: none.
- Ruling R-AW-VIALS: `AirAccess.vialColor` returns null (and `sandDyeId` -1) for any item that is
  not one of 4A's four vials; no new item class. Cost if wrong: one mapping line per new vial.
- Ruling R-AW-BREAKIT: Task 2's six JUnit "break it" mutations were applied together in one run
  (they touch independent guards); exactly the six named tests went red, then all green after
  restore. GameTest "break it" steps were not run per task (controller instruction: one
  runGameTestServer at the end of Task 5). Cost if wrong: a GameTest guard that cannot fail goes
  unnoticed until review re-runs the break-it list.

## NPC spawn points (for lane-npc-avatar)

(filled in when the temples are final)

## RESUME POINT

- 2026-11-30: branch created and pushed; drift check done (above). Next: Task 1 air_nbt + summit
  structure (controller); Java Tasks 2-5 (implementer agent).
- 2026-11-30: Task 2 (pure rules, `core/air/temple`) done on the implementer branch: 31 JUnit
  green; all six "break it" guards proved red (applied together, exactly the six named tests
  failed) then restored green; `./gradlew build` green (1511 JUnit, 0 failures).
- 2026-11-30: Task 3 (AirAccess, TempleSfx, AirTrialTracker, course blocks trial_mat / trial_hazard /
  trial_checkpoint / air_ambience, textures, AirTestKit, AirCourseGameTests) done on the implementer
  branch; `./gradlew build` green. GameTests and their "break it" steps not run per task (one
  runGameTestServer at the end of Task 5).
- 2026-11-30: Task 4 (meditation_mat[zephyr], bagua_centre, straw_burner[lit], straw_bundle[burning],
  AirPracticeGameTests) done on the implementer branch; `./gradlew build` green.
- 2026-11-30: Task 5 (gate_panel + GatePanelBlockEntity/SpinningBoard BER, GateCourse,
  AirBlockEntities registered once in the air block, TrialMatBlock spins the gates on a GATES start,
  AirGatesGameTests) done on the implementer branch; `./gradlew build` green (1511 JUnit, 0
  failures); one `./gradlew runGameTestServer`: "All 585 required tests passed" (batches aircourse 7,
  airpractice 6, airgates 5 ran; the known fire flake did not fire this run). GameTest "break it"
  steps of Tasks 3-5 not yet run. Not seen in game: the BER-drawn gate boards and block textures
  (no client run). Next: Tasks 6-10.
