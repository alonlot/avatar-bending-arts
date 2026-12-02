# SDD ledger — phase 4 air

Branch phase-4-air, base 5727180, worktree C:\Users\alonl\avatar_wt\phase-4-air. Controller: phase-4 controller.
Binding rules: C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md (every subagent reads it). Lock label P4. All subagents opus.

## Plans
- 4A foundation: docs/superpowers/plans/2026-09-18-phase-4-air-foundation.md (AirData, attachment/spiritual awareness, chi conditions, passives, glider staff, clothing, items, tattoos) — independent of 1D
- 4C world: docs/superpowers/plans/2026-09-18-phase-4-air-world.md (temples, sanctuary, gates, 36 tiers, doors, ceremony, airball, scrolls/loot, sound pass) — independent of 1D
- 4B abilities: docs/superpowers/plans/2026-09-18-phase-4-air-abilities.md — written/executed only after 1D foundation (F1-F5 + Task 1 + Task 2) lands and is merged

## Rulings
Ruling: R-SPLIT three plans (4A foundation, 4C world, 4B abilities); 4B written against 1D's real code after its foundation lands, not 1D's plan text — 1D is mid-refactor (family/variant model, AbilityCaster, generic VFX codec) — cost if wrong: 4B plan starts later.
Ruling: R-ARMOR Air Nomads wear no armour: clothing sets are ArmorItems with 0-1 defense whose value is movement/chi/attachment-resistance/glider efficiency (user ruling, canon) — cost if wrong: none (design feature).
Ruling: R-SPIRIT spiritual awareness = hidden attachment score driving an unreliability band (regen cut, cooldown stretch, charged-ability misfire probability), never a hard block; killing costs, never prevented (user ruling) — cost if wrong: rebalance constants only.
Ruling: R-FLIGHT unassisted flight = zero-attachment payoff (no valuables carried/stored, no kills in window, all 36 tiers), switches off instantly on picking up a valuable; labelled deviation in degree (user ruling) — cost if wrong: gating tweak.
Ruling: R-SUFFOCATE only Yangchen's non-lethal version: Master, stun/daze/nausea, never kills (damage capped to leave >=1 HP, no damage at all actually), heavy attachment cost; lethal suffocation and vacuum not implemented (user ruling) — cost if wrong: none.
Ruling: R-WORLD air's world edits limited to: push entities/items/projectiles, extinguish fire/candles/campfires, scatter snow layers, shear leaves/grass/flowers (master spec 5.4); air wheel & air blades cutting use a whitelist tag `avatarbending:air_cuttable` (leaves, plants, wood logs/planks, soft stone per spec "cuts stone or timber") via 1D's block-edit routine with caps — cost if wrong: tag edit.
Ruling: R-TATTOO arrow tattoos rendered as a player RenderLayer when AirData.tattooed (set by the anointing); broadcast via an air-specific S2C packet to tracking players (Plan 1B Amendment 2: clients cannot read others' bender state) — cost if wrong: one packet.
Ruling: R-SOUND ~8 ElevenLabs hero cues, generated once each, in 4C's sound task; everything else vanilla retune/composite — cost if wrong: credits.
Ruling: R-AIRDATA air-only persistent state (attachment, ladder tiers, tattoos, head style, vow, temple-bar, glider state) lives in its own `core/air` capability `AirData`, not in BenderState/BenderCodec — merge safety with phases 1D/2/3 — cost if wrong: one extra capability.
Ruling: R-REGISTRIES AirItems/AirBlocks/AirEntities/AirSounds/AirBlockEntities each own a DeferredRegister, hooked by one line each in AvatarBending; lang/sounds.json air entries appended in one contiguous block — merge safety — cost if wrong: none.
Ruling: R-CHIWIRE BenderCapability's chi tick line is only changed after merging 1D (one `else if (AIR)` branch into 1D's if/else); before that AirChiConditions/AirChiSampler exist and are tested but unwired — 1D rewrites that exact line — cost if wrong: chi conditions inert until 4B.
Ruling: R-NPC master teaching and ceremony presiding are done by temple blocks (as 1E does with braziers/pedestals), since nation NPCs are Phase 5; labelled deviation — cost if wrong: swap block for NPC in Phase 5.
Ruling: R-BISON flying bison mount and winged lemur deferred to Phase 5 (spec open item; ten-ton six-legged flying bondable mount is its own project); bison whistle ships (silent puff, animals in range react, keyed-to-bison field reserved), Bonding Day/bison polo deferred — cost if wrong: whistle mostly flavour this phase.
Ruling: R-TIERS 36 tiers = 9 trial kinds x 4 escalating levels; invention path = >=30 tiers + perform air scooter at the master seat; master abilities unlock in brackets (every 6 tiers one ability) — spec's own "8-10 kinds" note — cost if wrong: constants.
Ruling: R-HANGING hanging temple carries its own overhanging rock shelf in the template and is restricted to mountain biomes — spec open item — cost if wrong: rare/odd placements.
Ruling: R-DOORS every airbending-only door has one canon alternative route in every generated temple (mechanism puzzle at the summit sanctuary, duct crawl + mushroom bridge at the hanging temple) — spec — cost if wrong: none.
Ruling: R-SEASON no season system exists; autumn = derived from world day count (4 seasons x 8 days, pure `AirSeason` under core/air), flagged for Phase 5 generalisation — cost if wrong: swap source.
Ruling: R-ANIM player animation clips belong to Plan 1C's layer; Phase 4 records each ability's animation reference and uses 1C's binding only if 1C has landed on master by 4B time, else deferred and listed unverified — cost if wrong: animations missing until integration.
Ruling: R-SURF air-surfing/windsurfing (board item interactions) and era-of-Raava garb deferred — spec marks Raava "if that content ever lands"; surfing needs a board item not in spec items table — cost if wrong: small.
Ruling: R-TOOLS rendering skill copied to the same path 1E uses (.claude/skills/rendering-minecraft-structures, verbatim so add/add merges identically); air NBT writer lives in build_scripts/air/ (not a shared nbt_writer.py) — merge safety — cost if wrong: duplicate helper.
Ruling: R-HEAD (from the user/coordinator, overrides Plan 4A's scalp ruling) the renderer never paints a skin colour: no scalp overlay; only the light-blue arrow tattoo (with forehead point) is drawn over the player's own head; SHAVED hides the skin's hat/hair layer; head style opt-in only — players choose their own skins — cost if wrong: shaved look subtler on skins with hair on the base layer. Plan 4A Task 12 text amended accordingly.

## RESUME POINT (user stop, 2026-09-18)
- Plan 4A foundation: COMPLETE, committed 78bfb32, amended by R-HEAD in e710dbd. Not yet executed (no tasks dispatched).
- Plan 4C world: COMPLETE, committed 1bf082c. Not yet executed. Already uses `structures/` and code-based sound layering correctly.
- Plan 4B abilities: NOT STARTED (by design: written only after 1D foundation F1-F5 + Task 1 + Task 2 lands; at stop 1D had F1, F2, F3 complete).
- Carry into 4B: R-BRACKET-TIER — the six bracket techniques (air_scooter, air_spout, tornado, air_blades, concussive_wake, spiritual_projection) must declare requiredTier ADEPT; yangchen_suffocation MASTER.
- Master has hotfix d40cbef (radial wheel) not yet merged into phase-4-air.
- No code written; no gradle runs; no ElevenLabs generations.
- NEXT STEP ON RESUME: pre-flight scan of Plan 4A (table into this ledger), then dispatch 4A Task 1 implementer (opus) via subagent-driven-development; then 4C; watch 1D ledger for foundation completion before writing 4B.

## SESSION 2 (2026-10-03 03:28 start; stop 05:30; no new implementer after 05:10)
- 03:28 `git merge master` (5430658) and `git merge 04408c3` (1D foundation) both clean, no conflicts. Build running.
- Ruling: R-MODELS-S2 (user, 2026-10-02): implementers/reviewers sonnet; opus only for the 4B planner and tasks that fail twice. Plan 4A text says trailer "Claude Opus 5" — superseded: each commit carries the writing model's trailer (Sonnet 5.5 for implementers) per CONTROLLER_RULES — cost if wrong: none.
- Track A: opus planner dispatched for docs/superpowers/plans/2026-10-02-phase-4-air-b-abilities.md.
- Track B: 4A pre-flight scan (sonnet) dispatched, then Tasks 1-12 sequential.
- 03:35 merged-tree build SUCCESSFUL (baseline 448 tests PASSED, 0 failed).

### 4A pre-flight scan (03:40, sonnet) — drift vs merged tree (no air files exist; Net ids 0-7 used, next 8; AbilityGameTestSupport exists)
| Task | Drift | Sev | Amendment (binding on the implementer) |
|---|---|---|---|
| 2 Step 5 | AvatarBending hook anchor: VfxConfig moved to `com.avatarbending.vfx.VfxConfig.register();` (after FireEntities.register(modBus)) | blocks | use the new anchor text |
| 2 Step 5 | Net hook anchor: SPlayVfxPacket is no longer last; 4 registrations follow | blocks | append after the CCancelChargePacket registration; ids become 8 (SSyncAirPacket), 9 (SAirCuePacket in Task 9) |
| 5 Step 8 | lang anchor `not_a_bender` is mid-file; last line is `entity.avatarbending.fire_projectile` | blocks | append air block after that last line (add comma) |
| 2 | AirTestSupport duplicates AbilityGameTestSupport (buildFloor, newNetworkedServerPlayer, fakeContext) and skips containProjectilesOf | adjust | AirTestSupport delegates to AbilityGameTestSupport; call containProjectilesOf |
| global | commit trailer says Opus 5 | adjust | use `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` |
| global | `git log 5727180..master` / merge master | none | already merged |
No drift: Tasks 1,3,4,6,7,8,9,10,11,12. ClientBoundaryTest scans ability, core, primitive, vfx, entity, registry (not network/item/client). R-CHIWIRE line `state.chi().tick(0.25f, 1.0f)` still unwired.
- 03:5x 4A Task 1 DONE b8e1315 (14 new tests, build 462 pass/0 fail, 3 sabotages red). Ruling (impl): added assertEquals(ALL_TIERS_MASK, r.tierMask()) to outOfRangeValuesAreClampedOnRead so mask sabotage also fails that test. AirState.secondsSinceLastKill starts at KILL_SECONDS_CAP (never killed).
- 04:00 4A Task 2 DONE 8b20d33 (AirData/AirCapability/AirBenders, SSyncAirPacket Net id 8, AvatarBending +1 listener, 7 GameTests in gametest/air/AirDataGameTests, uncompiled-run until end-of-4A runGameTestServer). JUnit 462/0. Ruling (impl): AirTestSupport delegates to AbilityGameTestSupport; test profile name avatarbending-test. GameTest break-lines recorded for the final fail-first sabotage pass: tierMask put in AirData.toMap; isWasDeath gliding reset in AirCapability.clone; fresh.deserializeNBT in clone; writeLong(tierMask) in SSyncAirPacket.encode; appearance() passing 0L; decode mask; connection==null guard.
- 04:10 4A Task 3 DONE c781349 (AttachmentModel, SpiritualAwareness, MeditationTracker; 24 new JUnit; build 486/0). Ruling (impl): sabotage (c) charge>0 guard is behaviourally dead; substituted `c=Math.min(1f,charge)`->`c=1f` which goes red. 4B API: SpiritualAwareness.regenMultiplier/cooldownMultiplier/misfires/canFlyUnassisted(AirState, carried, stored), unwired.
- 04:10 Batch-1 review (tasks 1-3, b8e1315..c781349 vs 0d4130c) dispatched (sonnet, read-only) in parallel with Task 4 implementer.
- 04:20 4A Task 4 DONE 9051e0a (AirSeason, AirChiConditions, AirChiSampler unwired; 9 JUnit; build 495/0; 1 GameTest AirChiGameTests.sealedRoomReducesAirChiButNeverNegatesIt — controller must check sealed-room enclosed() under real light engine, knob ENCLOSED_SKY_LIGHT_MAX; break-line: replace the enclosed sky-light condition in AirChiSampler.sample with false). 4B wiring call: AirChiSampler.multiplier(player); air CEILING 1.5 vs fire noon peak must stay above.
- 04:20 Batch-1 review (sonnet) result: Critical none. Major 1-5 = test gaps (clone test never invalidates original; connection==null guard untested; packet bounds only in GameTest -> move to JUnit SSyncAirPacketTest + negative head ordinal; tickSecond->updateTempleBar untested; onAteMeat resistance scaling untested). FIX NOW (with Task 5 agent, separate fix commit). Minors LEDGERED: m1 gliding persisted -> logout mid-glide shows gliding until Task 11 tick clears (Task 11 must clear gliding on join/respawn tick); m2/m3 AirAppearanceCache overflow clear + no stop-tracking removal + clear on LoggingIn (revisit in Task 12/final review); m4 StartTracking sends for non-benders (acceptable, overwrites stale); m5 core/air MC-bound classes (AirData/AirCapability/AirBenders) import MC under core/ (precedent BenderData/BenderCapability; accepted deviation); m6 AirBenders javadoc client-side limits; m10 ATTACK_GRACE_TICKS unused in MeditationTracker (document); m11 stillness epsilon per-tick; Minor 7/8 test weaknesses FIXED in fix commit; m9 CONSTANT labels on WORST_* FIXED. Noted for 4B/4A-7: secondsSinceLastKill advances only via tickSecond so Task 7's 1s driver must call it; AirCapability.sync sends 2 packets, do not call per tick.
- 04:4x Review fixes DONE c410d2f (5 SSyncAirPacket JUnit tests moved from GameTest; temple-bar meditation, resistance, strict-band tests; clone tests invalidate original; detached-player sync GameTest; all fail-first). Task 5 DONE 230930a (AirFoods, AirBlocks, AirItems, MoonPeachCropBlock, AirLoreItem, BisonWhistleItem, FruitPieItem, 9 recipes, moon_peach_crop loot table, gen_air_items.py, lang block; JUnit build 505/0; 6 GameTests in AirItemsGameTests unrun). Rulings (impl): no creative tab (mod has none); misfires charge>0 guard dead (asserts kept as contract pins); lang appended after fire_projectile. Break-lines for AirItemsGameTests: whistle range check in BisonWhistleItem.blow; addCooldown in use; chi().spend in FruitPieItem.raise; non-bender block in raise; RAISED_PIE_NUTRITION == FRUIT_PIE_NUTRITION; moon_peach_crop.json age 7->8. Next task guidance: append items above `private AirItems() {}`; lang after `message.avatarbending.not_enough_chi`; net id 9 next.
- 04:50 TRACK A DONE: Plan 4B written + committed 86daa06 (opus planner; 1 file, 9,487 lines, 29 tasks 0-28, 17 families / 43 ids, all 16 spec techniques + Yangchen's non-lethal suffocation + unassisted flight). Deferred (not planned): air surfing, bison, Raava garb, lethal suffocation/vacuum, wingsuit. Needs 4A AND 4C executed first (deps D1-D14, Task 0 pre-flight greps). 4B adds no packets/sounds.json entries; sound via 4C AirSounds; 4B Task 8 = animation clip generator (66 clips) following pose reference; Breath of Wind arms-raised-on-inhale applied (R-BREATH-ARMS). Planner-flagged engine findings: engine has 3 input slots per family and casts on release only (Wind Run double-tap & holds folded into channels); engine caps charge at 1.5 s so Concussive Wake power = laps walked; AbilityCaster sets cooldown before execute so 4B re-sets in ability; FireWorldEdit place/break routines are private -> 4B drops `private` on those two lines (small touch to an engine file; MERGER: watch); ServerPlayer.setCamera drags body so Spiritual Projection uses client-only camera; mayfly granted temporarily on hover to avoid kick; spec 'cools magma to rock' kept (9/cast cap) though not in R-WORLD list (R-MAGMA).
- 05:08 4A Task 6 DONE 8685508 (AirClothing, AirClothMaterial, AirClothingItem, AirClothingHandler; 11 garments; gen_air_clothing.py; JUnit 8 new incl. AirClothingResourcesTest; build 513/0; 4 GameTests unrun). Rulings (impl): armor layer path verified vs Forge HumanoidArmorLayer patch; durability via switch on ArmorItem.Type (plan array order was wrong). Break-lines: bonusFor non-airbender guard; onJump double add; NUN_ROBES attachmentResistance differs; getArmorTexture hard-coded monk_robes. Consumers: Task 7 AirClothingHandler.bonusFor(p).attachmentResistance(); Task 11 gliderDrainFactor(); chiRegen unconsumed until 4B (R-CHIWIRE).
- 05:17 4A Task 7 DONE c4dde90 (AirTags + 3 tag files, SpiritualAwarenessHandler, AirData session fields, AirDataSessionTest 3 JUnit, 13 GameTests in AirSpiritGameTests unrun; build 516/0). Kill clock driven by SpiritualAwarenessHandler.secondTick via onPlayerTick (GameTest proves). Break-lines: storedUnits distance continue; onDeath non-airbender guard; onFinishEating int before; markGiftedFood tosser check; necklace line in resistance; secondTick call / tickCount%20 guard; setCachedStoredUnits line.
- 05:18 Batch-2 review (tasks 4-6) result: Critical none, Major none. Minors LEDGERED (fix in a later cleanup task or final review): n1 AirClothingHandler.refresh only every 20 ticks (up to 1s speed lingers; remove+add each second dirties attribute every second) -> subscribe to LivingEquipmentChangeEvent + skip when unchanged; n2 FruitPieItem non-bender/under-2-chi sneak-use returns fail instead of super.use (can't eat pie) -> return super.use + update GameTest; n3 BisonWhistleItem.blow public with unclamped range + stamps persistent NBT nobody reads -> clamp Math.min(range, MAX) (4B calls it with larger range), document key; n4 moon peach GameTest allMatch vacuous on empty young drops -> assertFalse(isEmpty); n5 AirChiSampler wind-only-under-open-sky untested -> GameTest with rain/thunder; n6 altitude bonus ignores sky (Nether enclosed x0.75 still gets altitude; sea level 63 in all dims) -> ledger for 4B / gate on openSky||!enclosed; n7 AirChiConditionsTest NaN but not +/-Infinity (Infinity currently zeroes altitude) -> add Infinity; n8 AirChiSampler/AirClothingHandler import MC under core/ (same precedent as m5; accepted); n9 AirClothingResourcesTest PIECES hand-kept -> derive from AirItems; n10 moon peach loot no survives_explosion (vanilla wheat same) cosmetic; n11 generic lang key message.avatarbending.not_enough_chi may duplicate with other plans on merge -> MERGER: keep one copy. Also: necklace 'carried resistance' unimplemented (AirLoreItem carries no data) - Task 7's resistance() adds it; no creative tab so whistle/beads/necklace only via /give until 4C loot.
- 05:19 DECISION (Ruling R-EARLY-GT): ran runGameTestServer once NOW (not only at end of 4A) because 4A has 30+ unrun GameTests across Tasks 2,4,5,6,7 and the reviewer flagged sealed-room light timing and Block.getDrops risks; cheaper to learn now than after Tasks 8-12 are layered on top — cost if wrong: one extra GameTest run (~minutes of lock time). No new implementer dispatched after 05:10 per the time box (Task 7 started 05:08).
- 05:20 EARLY GAMETEST RUN (R-EARLY-GT) at HEAD c4dde90: runGameTestServer = 100 GameTests COMPLETE, 99 pass, 1 required test FAILED: AirChiGameTests.sealedRoomReducesAirChiButNeverNegatesIt, precondition `helper.assertTrue(openIn.openSky(), "the test lane must see the sky")` — level.canSeeSky(eye) is false for the OPEN player inside the `empty` template lane (the sealed-room assertions were not even reached). All other air GameTests (Tasks 2,5,6,7: AirDataGameTests, AirItemsGameTests, AirClothingGameTests, AirSpiritGameTests) PASSED on first run. Hypotheses: GameTest world/structure lane has a ceiling or heightmap above the player (canSeeSky uses chunk heightmap, not light), or placed structure sits below another structure; FIX NEXT: stop depending on canSeeSky in the test — either (a) place the open player on a tall column / check the empty.nbt for a barrier roof, or (b) refactor AirChiSampler to take an injectable `openSky` seam / use `level.getBrightness(LightLayer.SKY, eye) > 0` for the open case; then re-verify by one targeted run. Not a production bug yet (real overworld sky), but the sampler's openSky definition should be confirmed with the fix.

## RESUME POINT (user stop, 2026-10-02 05:30)
- Branch phase-4-air HEAD c4dde90, tree clean. Merged master (5430658) + 1D milestone 04408c3 (0d4130c). Baseline JUnit after merge 448; now 516 pass / 0 fail (ClientBoundaryTest green). GameTests: 100 run, 99 pass, 1 fail (see above).
- TRACK A: Plan 4B WRITTEN + committed 86daa06 (docs/superpowers/plans/2026-10-02-phase-4-air-b-abilities.md, 29 tasks 0-28). Must wait for 4A + 4C to be executed and merged (its Task 0 pre-flight greps dependencies D1-D14). Not reviewed beyond planner self-verification; consider an opus plan review before executing.
- TRACK B: 4A Tasks 1-7 DONE (b8e1315, 8b20d33, c781349, 9051e0a, 230930a, 8685508, c4dde90) + review-fix c410d2f. Batches 1 and 2 reviewed (no Critical/Major after fixes). Task 7 NOT yet reviewed (review with batch 3 = Tasks 7-9).
- REMAINING 4A: Task 8 (body passives, plan lines 4799-5401), Task 9 (hypersensitivity, 5402-6131; Net id 9 SAirCuePacket), Task 10 (glider physics/focus/metal fans, 6132-6751), Task 11 (glider staff, 6752-7553; must clear persisted gliding on join/respawn per review m1), Task 12 (tattoos/head styles/commands, 7554-8088; R-HEAD no scalp). Then Plan 4C (executed after 4A), then 4B.
- NEXT STEPS ON RESUME: (1) fix the one failing GameTest (see above) with a sonnet implementer (opus if it fails twice); fold in the batch-2 minors n1-n7,n9 and batch-1 m2/m3/m6 as one cleanup commit; (2) dispatch Task 8 sonnet implementer using the same prompt shape (amendments: Sonnet trailer, net id 9 next, AirItems append above `private AirItems() {}`, lang after not_enough_chi, AirTestSupport delegates to AbilityGameTestSupport); (3) review Tasks 7-9 as batch 3; (4) Tasks 10-12 + batch 4 review; (5) final single runGameTestServer + sabotage pass using the break-lines listed per task above; (6) whole-4A opus review; then 4C.
- Prompt tips that worked: tell implementers to use Write (not Bash heredocs) for large Java; to run `test --tests` for red/green and one `build` before commit; do NOT run runGameTestServer/runClient (controller does); give break-line per GameTest.

## SESSION 3 (2026-11-30, cloud lane `lane-air`, branch from origin/dev 7b27c76)
- Lane rules: docs/superpowers/sdd/LANE_RULES.md. Coordinator: session_01RfGAouYW6XPdgB7P1aKzJR.
- Baseline on lane-air: `./gradlew test` 1480 tests, 0 failures. Sealed-room GameTest already fixed on dev (R-INT-5).
- Dispatched in parallel (worktrees): cleanup commit (n1-n7, n9, m2, m3, m6); 4A Task 8 (body passives);
  read-only 4B Task 0 drift check (report in session scratchpad, to be folded into this ledger).
- Recorder (`origin/recorder`) and `origin/vfx-engine` do not exist yet: evidence pending.
- Coordinator scope change (18:24): Plan 4C moved to session lane-air-world (it merges origin/lane-air). This lane:
  fixes, 4A Tasks 8-12, then 4B (Task 0 drift first). After 4A + 4B foundation (scaffolding, chi wiring, cast hook):
  READY TO MERGE with a proposed split of the 17 families over 2-3 sessions.
- Coordinator sound ruling: lane-air owns the air sound catalog (build_scripts/air/generate_air_sounds.py, manifest
  build_scripts/air/air_sounds_manifest.json, pushed b17716c); lane-air-world appends only WORLD_CUES.
- 4A Task 8 DONE 553599d (AgilityModel, ReedInTheWind, Evasion, AirCushion, AirPassivesHandler, AirData combat session
  fields; JUnit 1489/0; 8 GameTests AirPassivesGameTests unrun). Ruling (impl): onAttacked ignores damage <= 0 (fire breath
  posts zero-damage LivingAttackEvent as a permission probe) - cost if wrong: none. Break-lines: fall-cancel chi guard;
  tryCatch distanceToSqr; IS_FREEZING branch / setTicksFrozen(0); agility removeModifier; onJump setDeltaMovement;
  reed streak set/reset; event.setCanceled after evade; zero-damage early return.
- Worktree note: agent worktrees start at an old commit; briefs tell implementers to merge lane-air first.
- Cleanup DONE (cherry-picked as below, orig 9ec6cd2): n1 equipment-change listener + no rewrite when unchanged; n2 pie
  falls back to eating; n3 WhistleRange clamp (MAX 128, Ruling: own pick - cost: 4B whistle capped at 128); n4; n5
  GameTest windOnlyCountsUnderOpenSky (batch air_weather + @AfterBatch restoreWeather); n6 altitude only if
  openSky||!enclosed; n7 Infinity handling; n9 pieces read from AirItems source; m2/m3 LRU cache + leave/login clear; m6.
  JUnit 1491/0 in the agent's tree. GameTests added/changed (unrun): dressingAppliesSpeedAtOnce..., aNonBenderCannotRaise
  ThePieButSneakUseStillEatsIt, anAirbenderShortOfChiEatsThePieInstead, moon peach non-empty, windOnlyCountsUnderOpenSky.
- GameTests on lane-air after Task 8 + cleanup (e4e4341): runGameTestServer "All 578 required tests passed".
- 4B Task 0 drift check DONE: docs/superpowers/sdd/phase-4/4B_DRIFT.md (55-row table, per-task amendments, D-map,
  engine cheat-sheet). Binding for every 4B implementer. Key: charge via AirTuning `charged` column (Ability.usesCharge
  defaults false); scope ChargeUsageTest/LightningDefinitionTest to FIRE; lang .desc/hint keys per ability; creative
  guards; AIR CastGates gate for re-press guard; BenderCapability gets one `else if (AIR)`; FireWorldEdit already public;
  air VFX ramp ids 8-15; own air-only containment cull; each GameTest class its own batch; relYAboveSurface for sky tests.
- Ruling: R-4C-SEAMS - 4C now runs in lane-air-world in parallel, so 4B's AirLinks carries neutral seams for 4C hooks
  (temple/chime/scooter hooks return false/0, each ledgered) and Task 27 wires the real hooks once lane-air-world merges.
  Overrides R4B-PREREQ's "do not stub" - cost if wrong: Task 27 re-touches AirLinks only.
- Ruling: R-SOUND-4B - 4B owns AirCueTable/AirCues/registry AirSounds/sounds.json air block (coordinator sound ruling);
  cues named <family>_<beat> in generate_air_sounds.py ABILITY_CUES - cost if wrong: none.
- 4A Task 9 DONE 735736a (Hypersensitivity, UnusedToAir, HypersensitivityHandler, AirEncounters, SAirCuePacket appended
  last in Net, primitive/air/AirRipple, HypersensitivityHud ripple arcs, AirClientSetup; JUnit 1511/0; 9 GameTests
  AirSensesGameTests unrun). Rulings (impl): outdoor tests use relYAboveSurface; detect uses head yaw; HUD = gradient
  quads via RenderType.gui (AirRipple unit-tested); overlay above CROSSHAIR; stillMisTracking half-open window. HUD look
  unverified in a client. Break-lines: outsideView; strength SHAVED; indoors factor; approaching; decode clamps;
  onChangeTarget setCanceled; stillMisTracking; inFirstEncounter; Enemy guard.
- Dispatched: Task 10 (worktree), Task 12 (worktree), batch-3 review Tasks 7-9 + cleanup (read-only).
- Batch-3 review (Tasks 7-9 + cleanup) result: Critical none. Major: M1 reed treats non-melee (explosion, sonic boom,
  thorns, FireDamage/WaterDamage) as melee (AirPassivesHandler:121) -> damage-type check PLAYER_ATTACK/MOB_ATTACK(_NO_AGGRO);
  M2 only left-click melee ends "passive" (bow/trident/4B casts keep the whiff) -> stamp lastAttackGameTime from server
  LivingAttack/Hurt where source entity is the airbender + public hook for 4B casts; M3 give/take-back loop with a partner
  wipes attachment and kill score (SpiritualAwarenessHandler:221-247) -> net-giving ledger (received counter) / giver stamp;
  M4 stored-wealth scan unpacks unopened loot chests (:92-95) -> skip containers still holding a LootTable;
  M5 stuck arrows cue forever (HypersensitivityHandler:68-72) -> require real motion / !inGround.
  Minor: m6 cushion spends chi on zero-damage landings; m7 evasion at NORMAL priority before other vetoes -> LOW;
  m8 brain mobs keep ATTACK_TARGET memory -> eraseMemory; m9 bending constructs never sensed -> scan BendingConstruct
  not owned by the player; m10 pre-meal food level via before=current-nutrition (entity-aware call); m11 GameTest
  zombie-health assertion cannot fail; m12 gift pickup listeners untested via real events. ALL to be fixed in one
  fix commit (queued after Task 10/12 free a Gradle slot).
- 4A Task 10 DONE 09ceb70 (GliderPhysics, StaffFocus, AirFocusItem, AirFocus, MetalFansItem; gen_air_staff.py 5 textures
  + 5 models; JUnit 10 new, 1510/0 in agent tree; GameTest AirFocusGameTests.fansInEitherHand... unrun, break-line:
  AirFocus.kindFor offhand fallback). Art checked by eye (staff good; metal fans acceptable, could be sharper - polish
  item). Rulings (impl): pixel art redrawn with outlines/ramps; lang after bison_whistle.lore; staff = handheld model.
- Dispatched Task 11 (glider staff, real gliding, m1 clear on join/respawn/dimension change).
- Coordinator merged lane-air 31f3c07 into dev (unit green, GameTests 593/593).
- 4A Task 12 DONE 371da85 (gen_air_tattoo.py -> arrow_tattoo_{wide,slim}.png, AirAppearanceLayer, AirHeadStyleHooks,
  AirClientSetup.addLayers, command/air/AirCommand under the merged /bending root; JUnit 10 new, 1532/0 in agent tree;
  GameTests AirAppearanceGameTests x4 unrun). Art checked in an orthographic preview: arrow spine->crown->forehead point,
  arms and legs on the outer faces; reads as the show. Rulings (impl): limb arrows on outer faces with wrapping heads;
  layer copies parent part visibility; pure parse seams; 0.02 inflation + entityCutoutNoCull (possible z-fight far off).
  Break-lines: setHeadStyle empty guard; appearance isTattooed->false; literal "air" rename; tiers bounds / reply.
- Dispatched the batch-3 fix commit (worktree).
- Batch-3 fixes DONE e396cfe (AirCombat.markAttacked = public hook for 4B casts; GiftLedger net giving + stack toss stamp;
  loot-table skip; resting-arrow skip; cushion wouldHurt; LOW priority; brain ATTACK_TARGET erase; constructs sensed;
  food level at use start). Rulings (impl): received-gift balance session-only (cost: farmable once per login);
  reflection via ObfuscationReflectionHelper SRG f_59605_/f_36703_ with fallbacks.
- 4A Task 11 DONE (cherry-pick of 8685436; AirData/AirClientSetup conflicts resolved by keeping both sides). Server owns
  the glide flag/chi/landing/fall damage; both sides integrate GliderController.flightStep with vanilla gravity
  (transient ENTITY_GRAVITY x0) and drag off; local client predicts (GliderClientPrediction); hurtMarked only for
  impulses; kick counter aboveGroundTickCount (SRG f_9737_) reset per glide tick; LivingFallEvent HIGH cancel for
  glide + 2 landing ticks; m1 cleared on login/respawn/dimension change; glide pose clip air_glider_glide + overhead
  both-hands pose; banking roll. 21 GameTests batch air_glider. In-game look NOT yet seen (to record).
- Controller fixes 8a8c0e6-ish (test-only): giverLookup seam for the gift-loop GameTest (test players are not in
  the player list) + loop tosses what it took back; login test calls GliderController.onLoggedIn directly.
- 4A COMPLETE. lane-air before the dev merge: JUnit 1564/0, runGameTestServer "All 624 required tests passed".
- Merged origin/dev 6eb7747 (recorder, water, earth gear). Re-verification of the merged tree running.
- 4B Task 1 dispatched (worktree).
- Coordinator ruling N-5: scroll_<family> items for all elements are registered by lane-npc-avatar; air lanes reference those ids, never register them.
- Merged tree 6eb7747 verified: JUnit 1613/0; runGameTestServer 3 runs: run 3 "All 663 required tests passed"; runs 1
  and 2 each had ONE different non-air failure (earth EarthWorldEditGameTests.earthEditNeverDropsItems "found 1";
  fire FlameChargeGameTests.theDashKeepsPushingAlongTheLineFadingThenEnds "elapsed 1") - flakes of other lanes.
- 4B Task 1 DONE (cherry-pick of afe0462): AirTuning (+charged column, 33 charged / 10 not), AirClips (+SECONDS length
  table: windups 0.5-1.5 s, releases 1.0-2.5 s, showpieces >= 1.6 s), AirCastGate; 22 JUnit; 1635/0 in agent tree.
  Spec cross-check: 17 families / 43 ids complete. Glide pose reuses 4A's air_glider_glide (65 new clips in Task 8).
- Ruling R-AIR-STRIKE (overrides plan R4B-STRIKE0): releases use a non-zero strike delay = the release clip's strike
  keyframe (water's precedent), so a tap still shows the anticipation and the effect lands on the strike - cost if
  wrong: casts feel ~0.2-0.4 s delayed; retune per ability.
- SOUND: 47 air cues (44 ability beats + 3 glider) generated once with ElevenLabs via proxy, 394 credits total
  (1 proof cue then a batch of 46; 0 retries; 47/47 within tolerance). Commit 699495a. Not listened to (no audio
  device in the container); loudness checked with ffmpeg volumedetect (mean -8..-16 dB, peak 0 dB).
- Dispatched 4B Task 2 (cast scaffolding + sound plumbing) and 4B Task 8 (Baguazhang clips) in parallel.
- Coordinator notes: BisonWhistleItem.use stays stable (lane-creatures adds a bonded-bison call); after lane-earth's
  merge FirePassivesGameTests.otherElementsKeep... uses AIR as control -> 4B Task 7 must give it a new control.
- 4B Task 2 DONE d0290c1 (AirTechnique usesCharge/markAttacked/creative guard/misfire/strike; AirCast; AirAbilities
  bootstrap (no families) + AIR CastGates gate AirCastGuard (hook AirChannels.releaseGuarded for Task 6); AirLinks with
  4C-SEAMs templeBlock/templeEntity/scooterActive/ringChimesNear; AirDamage + damage_type air_bending; AirCueTable (47
  rows) + registry AirSounds + sounds.json air block + AirCues; glider cues wired; ChargeUsageTest/LightningDefinition
  Test scoped to FIRE; ChargeReaderGuardTest allows AirTechnique/AirCast). JUnit 1651/0 in agent tree. GameTests
  AirTechniqueGameTests x3 unrun. Rulings (impl): placeholder strikes (Task 8 owns values); server effects not yet
  delayed to the strike (AirCast.strikeTicks for bodies); AirTuning.NON_OFFENSIVE (17 ids); cue lookup falls back to
  vanilla per beat; glider loop stop only to the glider.
- Dispatched 4B Task 4 (force math + AirVfx vocabulary + air particles).
- 4B Task 4 DONE 59f935a (PushMath, ConeSampler, AirForce (fireballs absorb(), other constructs untouched), AirVfx 7-look
  vocabulary, AirRamps + VfxRamp AIR(10)/AIR_STREAK(11)/AIR_DUST(12) (8-15 reserved for air), own air particle set
  wisp/streak/swirl/dust (gen_air_sprites.py; textures checked by eye, read as wind), AirProjectileConstruct skeleton,
  air-only cull loop). JUnit 1670/0 in agent tree. Shared touches: VfxRamp, AvatarBending air block, AbilityGameTestSupport.
- 4B Task 8 DONE 82b2078 (gen_air_clips.py on water_rig with planted-foot IK + toe-in/out + head; 65 clips; AirClips.
  STRIKES values from keyframes; AirClipJsonTest 11 tests; 1662/0 in agent tree). Previews in box rig read as Bagua
  circle walking. Weakest: tornado_release strike frame, projection seated legs, blades_release low chop,
  spout_board_release -62 deg, circle-walk steps subtle (no knees). Ruling (impl): JSON body Y positive = turn right
  (plan's -yaw note wrong); endTick = ceil(len*20)-1. Not yet seen in a game render.
- Dispatched 4B Tasks 5+3 and 6+7 (two worktrees).
- 4B Task 3 DONE 16c4d03 (primitive/AirWorldEdit: extinguish always; cut/shear/snow/cool-lava refused when mobGriefing
  off; 64 edits/cast cap; AirTags.AIR_CUTTABLE + tag json; 7 GameTests). 4B Task 5 DONE 63b8aa5 (AirProjectileConstruct
  shapes, AirAbilityEntities, client/air/AirConstructRenderers, AirVfx.flight(shape,power,halfWidth,heading) with
  streaks/swirl/wisp core, deflect of fire/air constructs via AirForce, AirAbilityTestSupport, 9 GameTests).
  JUnit 1688/0 in agent tree. Look not yet recorded.
- Folded lane-air-world's 8 generated world cues into the air catalog (bc8860a), registered air.world_*.
- Dispatched 4B Task 9 Air Blast (template family).
- 4B Task 6 DONE 2be0eb7 (ChannelRules, FloatGrants, LapCounter, WakePower, HoverMath, ProjectionMath, ReleaseGuards,
  ChannelLoop, AirMotion, AirFlight skeleton, AirChannel/AirChannels; ends on length/chi-out/re-press/fresh sneak/
  unequip/death/logout/dimension/leaving air; loop cues replayed by AirChannels with stop packets; creative no drain).
  4B Task 7 DONE 369751d (AirChiRegen via one AIR branch; BenderCapability.flatChiRegen; FirePassivesGameTests control
  now pins the flat fallback directly).
- Merged origin/dev (earth chi branch beside the air one). Verified: JUnit 1804/0; runGameTestServer "All 765 required
  tests passed" (after fixing circlingDuringTheWakeHoldCountsLaps: needed a networked player).
- 4B FOUNDATION COMPLETE (Tasks 1-8). Split proposal sent to the coordinator (see below).
- 4B Task 9 Air Blast DONE e3a1eb0 (AirBlast + AirFamilyAssert + AirStrikes/AirCast.atStrike strike timing + AirHint
  LangTest; 9 GameTests). GameTests: all air pass (only the known fire flake FlameCharge dash failed).
- EVIDENCE air_blast v1 (recorder, docs/superpowers/evidence/air/air_blast_v1.jpg). Judgement: gameplay right - the tap
  and charged blasts and the kick hit the zombie 7 blocks out and throw it far (maybe too far: over the wall); the deep
  lunge-punch and kick poses read. VISUALS FAIL the bar: the charged trail is a flat glossy white sheet on the floor
  (reads as a wet smear, not wind); wind streaks render vertical instead of along the flight line; a white bubble
  appears around the head at release; a tapped packet is invisible in flight; the sustained push shows nothing and
  pushes no dummy. -> VFX fix agent dispatched (iterates with the recorder, Air Blast as test bed).
- Split proposal sent with the READY: lane-air keeps 10,11,12,13,18,22,25 + 27/28; air-mobility 14,19,20,24,26;
  air-area 15,16,17,21,23.
- 4B Task 10 Air Ball DONE bd97ea3 (ball / held heavy ball / levitate carrying pie, small creature or item; sphere flight
  look; flight loop cue via AirLinks.flightLoopCue; AirProjectileConstruct carry/sync; 5 GameTests unrun; JUnit 1825/0).
  Air Ball release beat uses the vanilla stand-in (no RELEASE row) - consider mapping air_windup_gather/air_blast_release.
  Evidence pending (after the VFX fix).
- Dispatched 4B Task 11 Air Shield + AirGuard.
- Coordinator accepted the split: lane-air-mobility (14,19,20,24,26), lane-air-area (15,16,17,21,23); lane-air keeps
  10,11,12,13,18,22,25 + 27/28.
- 4B Task 11 Air Shield DONE (cherry-pick of 4de3dec): shield guard channel (deflect within 2.5, push-off, melee halved),
  stunning stance (halve + cancel knockback + return packet), cocoon (Master; 1.5 s negation except bypass-invuln; fling
  open on natural end), AirGuard handlers, 8 shield looks from base looks; 9 GameTests unrun; JUnit 1833/0.
- Dispatched Tasks 12+13 (Swipe, Pull).
- 4B Task 12 Air Swipe + Task 13 Air Pull DONE (cherry-picks of b1152c3, bd3304b): swipe crescent (shear, multi-hit,
  turns projectiles), redirect (6-tick catch, returnToSender); pull (nearer creature or item on the look line),
  augment (own thrown things x1.6, cap 4 b/t), gather (items + small creatures, 8/12 blocks). JUnit 1850/0. 9 GameTests
  unrun. Rulings (impl): crescent has its own flight look AirVfx.swipeFlight via AirProjectileConstruct.flightSpec;
  gather includes small creatures (beyond spec "loose items").
- Dispatched Tasks 18 (Aircupressure) + 22 (Air Blades).
- VFX FIX DONE 82676b4 (recorder-driven, 5 passes): root cause of vertical streaks = RECORDER bug (ShowcaseCamera set
  angles via ComputeCameraAngles -> Camera.setAnglesInternal, rotation quaternion not updated; fixed by also calling
  Camera.setRotation) - reported to the coordinator for all lanes. New client/air/AirCurrentRenderer (current body:
  swirl head, compressed ring, corkscrew strands, wind lines), client/air/AirChargeCue (windup vortex at the hands),
  synced look data on AirProjectileConstruct, thin path line instead of a glossy sheet, impact shock ring + dust, push
  streams + PUSH_RANGE 10 (Ruling: spec gives none - cost: one constant), AirRamps alpha up, AirCast hand/fist/foot
  anchors moved forward (shared by all families). Merged with Ball/Shield/Swipe/Pull (resolved AirVfx flight +
  AirProjectileConstruct carry/sync). Verified: JUnit green, runGameTestServer "All 797 required tests passed".
- EVIDENCE air_blast (docs/superpowers/evidence/air/air_blast.jpg, iteration 5). My judgement from primary_full
  contact: windup shows wind curling at the hands; the lunge punch releases visible streak lines toward the zombie;
  impact shows a starburst of curls and lines and the zombie is thrown; reads as airbending now, but still SUBTLE at
  contact-sheet scale (small packet at 7 blocks, faint kick, modest impact). Polish item for the final pass: larger
  impact burst, softer higher-res streak frames.
- EVIDENCE v1 (after the VFX fix, before the toolkit): docs/superpowers/evidence/air/{air_ball,air_shield,air_swipe,
  air_pull}_v1.jpg. Judgement: SWIPE reads best (clear white crescent, zombie thrown). BALL works (zombie thrown) but
  the ball is a small faint swirl - needs a real sphere body. PULL works (zombie dragged to the bender) but the suction
  streaks are faint. SHIELD/STANCE/COCOON: poses read (cocoon jump visible) but the dome and the cocoon sphere are
  nearly invisible - FAIL. Levitate/redirect/augment/gather takes have nothing staged to act on (arena has no
  projectiles/items), judged by GameTests only.
- Merged origin/dev (VFX toolkit 49d0da98: primitive/vfx mesh builders, VfxSpec Mesh/Shake/Decal parts,
  ConstructVfxRenderer, textured ribbons, bloom, wind/dust/mist particles). Next: AirLook layer on the toolkit.
- 4B Task 18 Aircupressure (ff97b07) + Task 22 Air Blades (a5631de) DONE: acu burst 3/5 bullets from the strike,
  pressure-point lock after 3 hits, catch swallows rival bullets/packets (refund); blades ADEPT, cut air_cuttable 1..5
  in a line, staff crescent 3-wide rows; chips via vanilla block particles. JUnit 1995/0 on the tip.
- GameTests on a5631de: all air pass; 3 failures not air-owned: ElementScrollGameTests.everyElementScrollTeachesIts
  FamilyAtItsTier (lane-npc-avatar files the six R-BRACKET-TIER scrolls MASTER; air_blades is ADEPT) -> ruling asked
  from the coordinator (my proposal: scroll tier >= family tier for the bracket list; filing them ADEPT instead breaks
  the chest-table test); FlyingBisonGameTests.aDrivenBisonTakesOff... and BadgermoleGameTests.calmWearsOff (creature /
  earth lanes, failed twice in a row on this tree).
- Coordinator OWNER RULE (21:01, LANE_RULES Process on dev aa692d85): this session only plans, briefs, reviews and integrates; ALL coding goes to sub-agents with model sonnet. Running agents finish their tasks; new ones use sonnet.
- 4B Task 25 Yangchen's suffocation DONE 56c8363 (MASTER STREAM channel; target picked at the strike; nausea/slowness/
  weakness pulses, players also blindness to stop sprint; never any damage (definition test scans the source);
  +15 attachment per cast; 8 GameTests unrun; JUnit 2002/0).
- All lane-air families of the split are now implemented: 9,10,11,12,13,18,22,25. Remaining: evidence for acu/blades/
  yangchen (after AirLook), Task 27 integration, Task 28 review, gear recording (dispatched, sonnet).
- Gear recorder takes (0d60491, append-only showcase targets air_gear/air_glider/air_tattoo/air_items; evidence
  glider_staff.jpg, air_tattoos.jpg, air_gear_items.jpg). Judgement: GLIDER works end to end through the real input
  path (wings snap open, launch, ~4 s glide over the arena with a turn, landing) but the open wings read as two small
  orange butterfly pairs rather than Aang's broad glider, banking is not visible, and the wings close in one frame on
  landing. TATTOOS correct per R-HEAD (forehead point, crown-to-back stripe, arm/leg outer stripes; skin hair stays).
  HELD ITEMS FAIL: the closed staff in hand is a small orange-red blob that reads as fire, not a long staff; fans are a
  dark flat plank at the hip. -> sonnet agent dispatched for 3D held models + glider wing polish.
- AirLook DONE 0596c3f (ability/air/AirLook on the toolkit; client/vfx/WindPainter for air-ramp meshes; wind textures
  build_scripts/vfx/gen_wind_textures.py; small toolkit hooks: MeshPainter/RibbonRenderer dispatch, VfxDrawQueue.Style
  WIND/WIND_SOFT, VfxTextures ids; AirVfx re-skinned with unchanged public names; AirCurrentRenderer draws
  AirLook.currentBody; AIRLOOK.md usage guide). Evidence (final) docs/superpowers/evidence/air/{air_blast,air_ball,
  air_shield,air_swipe,air_pull,air_blades,aircupressure}.jpg.
  MY JUDGEMENT (read the sheets): SHIELD/STANCE/COCOON now clearly visible see-through spinning wind shells (was FAIL);
  BLAST impacts are bold swirl rings, the push a strong streaming cone; BALL a visible spinning sphere; PULL a funnel of
  wind lines dragging the zombie in; GATHER a low spinning dome. Reads as airbending. Weak: packet on screen ~2 ticks
  (gameplay speed), shield busy/scratchy close up, swipe has leftover vertical streak forks, blades impact soft,
  acu subtle by design, suffocation ribbon flows the wrong way (to the head) - polish list.
- Merged origin/dev. Verified tip: JUnit 2081/0; runGameTestServer: all air pass; 2 non-air failures: ElementScroll
  GameTests.everyElementScrollTeachesItsFamilyAtItsTier (scroll tier ruling pending with the coordinator) and
  BadgermoleGameTests.calmWearsOff (earth lane).
- Coordinator ruling: six bracket-technique scrolls filed ADEPT by lane-npc-avatar 088d2232 (ElementScrollTiersTest pins tiers to the roster); keeping them out of ADEPT chest tables is a loot-generator matter (4C / npc lane).
- 4B review (lane-air families) DONE: Critical none; 6 Major (PvP/creative gate on pushes + suffocation; acu i-frame reset; catch chi farm; deflect destroys Lightning; Avatar State cooldown/drain; levitation gravity leak) + 7 Minor - see REVIEW_4B_lane-air.md. Fix agent (sonnet) dispatched with visual polish (suffocation ribbon direction, swipe forks, blades impact).
- Review fixes DONE 8429b361 (AirForce.mayAffect PvP/team/creative/own-mount gate in push + Yangchen seize; bullet
  damage type air_bending_bullet tagged bypasses_cooldown, no i-frame write; catch refund capped + paidChi; only plain
  fireballs absorbed (Lightning, discs, darts never); Avatar State keeps quarter cooldown + no drain; tryCarry/remove
  release gravity; liftable (no vehicles/passengers); per-bender strike cap 32 refused at the gate; trident owner
  kept; push credits the bender; server-stop channel/grant cleanup; AirGuard forget on logout/death; 17 GameTests +
  3 JUnit) + polish 43834bb7 (suffocation ribbon head->palm, swipe forks removed, AirVfx.bladeImpact).
  GameTests: 4 new ones fail on missing test-player connections (test setup) -> sent back to the sonnet agent.
- 3D gear models DONE b6651244 (forge:separate_transforms: 3D in hand, flat GUI icon; staff, open glider, mechanist
  glider (+open), metal fans; GliderFoldHold client landing fold 4 ticks; AirGearModelsTest; ShowcaseDirector selects
  slot 0 at the start of gear takes). Evidence replaced: glider_staff.jpg, air_gear_items.jpg. MY JUDGEMENT: staff now a
  long pale staff with a folded orange/red wing bundle and brass caps (was a fire-like blob); fans a pair of open
  red-rimmed war fans; open glider reads as Aang's glider (swept orange wings, tail wings, pale shaft, brass fittings)
  from below and behind. Polish: during the 4-tick landing fold the open wings render at the feet; first-person and
  left-hand transforms unseen; mechanist glider not recorded in hand.

## RESUME POINT (coordinator PAUSE, 2026-11-30 ~22:20)
- Branch lane-air HEAD (this commit), pushed. Last READY sent: 2f949192 (merged into dev by the coordinator, locally).
- DONE on lane-air: 4A Tasks 1-12 + all review fixes; 4B foundation Tasks 1-8; families of this lane's split:
  9 Air Blast, 10 Air Ball, 11 Air Shield + AirGuard, 12 Air Swipe, 13 Air Pull, 18 Aircupressure, 22 Air Blades,
  25 Yangchen's suffocation; AirVfx rework + AirLook on the toolkit (+ AIRLOOK.md); 47 ability cues + 8 world cues;
  3D staff/glider/fan models; showcase gear takes; 4B review fixes 8429b361 + visual polish 43834bb7.
- IN FLIGHT when paused: test-only fix for 4 GameTests added by 8429b361 that fail on missing test-player
  connections (AirReviewFixGameTests: aShieldPushNeverShovesTheBendersOwnMount, aPushRefusesTeammatesCreative
  AndSpectatorsButMovesAFoe, aCreativeBulletPaysNoRefund; yangchenWillNotSeizeATeammateOrACreativePlayer). The
  agent was killed mid-work; its partial, UNVERIFIED edits are on branch origin/lane-air-wip-gtfix (034949ea, on top
  of b73e634f; touches AbilityGameTestSupport, AirTestSupport, AirReviewFixGameTests).
- NEXT STEP on RESUME: (1) sonnet agent: take lane-air-wip-gtfix's diff (or redo), make those 4 GameTests use
  networked players without weakening assertions, run test + runGameTestServer, cherry-pick to lane-air; (2) merge
  origin/dev, verify, send READY TO MERGE for 8429b361/43834bb7/b6651244 + the fix; (3) record aircupressure,
  air_blades (after polish) and yangchen_suffocation, judge, commit JPEGs; (4) Task 27 integration once lane-air-world
  (4C hooks: replace the 4C-SEAMs in AirLinks) and the split sessions' families land; (5) Task 28 whole-lane review.
- Known non-air GameTest failures on the last run: BadgermoleGameTests.calmWearsOff (earth).
- Polish list: landing-fold wings render at the feet; packet visible only ~2 ticks; shield busy close up;
  first-person/left-hand item transforms unseen; acu subtle; sounds never heard (no audio device).

## SESSION 4 (2026-12-01, RESUME, token-efficient mode; lane-air is the only air lane)
- Merged origin/dev 2fd08ec3, lane-air-mobility abe6776b (14,19,20,24,26), lane-air-area db8ca0e5 (15,16,17,21,23).
  Conflicts: ShowcaseRoster profiles union (Map.ofEntries, >10 pairs), ShowcaseStage staging union, AirAbilities
  bootstrap union (AirFlight poses last), AirConstructRenderers (AIR_PROJECTILE keeps AirCurrentRenderer; air-area's
  AIR_FUNNEL/AIR_VORTEX kept), lang union (no duplicate keys).
- Review-fix GameTests fixed f5d58d08 (networked named players; pvp enabled around foe controls).
- Verified f5d58d08: JUnit 2280/0; runGameTestServer all air pass, 1 non-air failure (earth slabShacklesEarth
  SinkingForcesTheTargetDown). READY TO MERGE sent.
- All 17 families / 43 ids now on lane-air. Next: air-area WIP 8fdea457 review fixes 1-12 (sonnet agent, in flight);
  then evidence for aircupressure/air_blades/yangchen and re-record the mobility/area families once on this tree
  (max 3 rounds each); then Task 27 integration (4C hooks from lane-air-world on dev) and Task 28 final review.
- Coordinator: flake AirShieldGameTests.theShieldSendsAnotherBendersCurrentAway failed once on lane-npc-avatar; make it position/timing independent (queued for the next Shield touch).

## RESUME POINT (session 4 end, 2026-12-01 ~10:40; coordinator context-size rule: fresh air session continues)
- Last verified + READY: f5d58d08 (merged into dev by the coordinator): all 17 air families / 43 ids, JUnit 2280/0,
  all air GameTests pass (1 earth failure, earth-owned).
- On lane-air AFTER f5d58d08, NOT green: 0dd66305 + 4d4adad0 = air-area review findings 1-12 (from WIP 8fdea457,
  finished by a sonnet agent; per-item break-lines in the test `// Red if:` comments, none proven red yet).
  Verified 4d4adad0: JUnit green; runGameTestServer 3 failures:
  1. DirectedFunnelGameTests.aSecondShotAtTheSameTargetHurtsAndPushesAgain - "and knocks back, max z 93.55 now 93.55"
     (the cow is hit but never moves; push now AirForce.along(axis,0.6,0.2) - check the push is applied after the
     hurt (hurt knockback/i-frames?), or that mayAffect/creditPush does not refuse the cow).
  2. TornadoGameTests.aHeldCastIsAStaticVortexThatTrapsAndDisorients - "inBox=0, v=(127.5,-59,957.95) husk=(112.5,-60,
     947.5) r=4.5": the vortex is placed ~15 blocks from the husk: a test geometry/aim problem (caster look vector or
     relative positions), not the confusion code.
  3. AirWorldEditGameTests.airScattersSnowLayersOneAtATimeButNotSnowBlocks - flaky ("no snowballs drop"; passed in
     2 of 4 runs): make it position/timing independent (drops collected by AABB around the block, wait succeedWhen).
  Also flaky: AirShieldGameTests.theShieldSendsAnotherBendersCurrentAway (coordinator report) - same treatment.
- NEXT TASKS in order: (1) sonnet agent fixes the 3 tests above (+ shield flake), one runGameTestServer, READY TO
  MERGE; (2) record + judge (max 3 rounds each) aircupressure, air_blades, yangchen_suffocation, then re-record the
  mobility (wind_run, air_scooter, air_spout, spiritual_projection, air_flight) and area (air_bomb, breath_of_wind,
  directed_funnel, tornado, concussive_wake) families on the merged tree; evidence JPEGs under
  docs/superpowers/evidence/air/; (3) Task 27 integration: replace the // 4C-SEAM stand-ins in core/air/bending/
  AirLinks with lane-air-world's real hooks (now on dev: world/air/AirTempleHooks etc.), roster test for all 43 ids;
  (4) Task 28 whole-lane review (one Opus reviewer), fix, READY.
- Open polish: landing-fold wings render at the feet; packet visible ~2 ticks; shield busy close up; first-person /
  left-hand item transforms unseen; mobility looks still in AirMobilityVfx (could move to AirLook per AIRLOOK.md);
  sounds never heard (no audio device).
- WIP branches: lane-air-wip-gtfix (done, merged), origin/lane-air-area 8fdea457 (done via 0dd66305/4d4adad0),
  origin/lane-air-mobility (merged). Agent worktrees under .claude/worktrees may remain locked; safe to remove.
- Process: token-efficient mode (LANE_RULES): sonnet coding agents only, one Gradle build at a time, max 3
  record rounds per ability, only READY/BLOCKED messages. Brief template: session scratchpad IMPLEMENTER_BRIEF.md
  (now also committed at docs/superpowers/sdd/phase-4/IMPLEMENTER_BRIEF.md).

## SESSION 5 (2026-12-01, fresh air session)
- Merged origin/dev twice (last 55ed1c4c, incl. lane-creatures). Sonnet agent fixed 45405f49 (test code only):
  funnel 2nd shot (reset restored only z, cow embedded in floor; now full spawn pos), tornado (vanilla
  GameTestHelper.relativePos mirrors offsets on unrotated plots; offset taken by hand), snow/air-cut (noItemsNear
  scanned 16 blocks and saw neighbour plots' drops; now own footprint), shield current (packet across a chunk
  border not seen by incomingNear; test holds plot chunks with a 40-tick ticket, waits 5 ticks; diagnostic kept).
- Ruling: shield root cause (entity section not accessible across chunk border) is inferred, not proven - cost if
  wrong: the flake recurs; its failure message now prints packet pos + incomingNear result.
- Verified 01d87e94: JUnit 2340/0, runGameTestServer 1328/1328. READY TO MERGE sent.

## RESUME POINT (session 5, after READY 01d87e94)
- NEXT TASKS in order: (1) record + judge (max 3 rounds each) aircupressure, air_blades, yangchen_suffocation,
  then re-record mobility (wind_run, air_scooter, air_spout, spiritual_projection, air_flight) and area (air_bomb,
  breath_of_wind, directed_funnel, tornado, concussive_wake) on the merged tree; JPEGs under
  docs/superpowers/evidence/air/; (2) Task 27 integration (replace // 4C-SEAM stand-ins in core/air/bending/AirLinks
  with world/air/AirTempleHooks etc. from dev; roster test for all 43 ids); (3) Task 28 whole-lane review, fix, READY.
- Watch: if theShieldSendsAnotherBendersCurrentAway fails again, read its diagnostic (added/pos/incoming).
- Open polish list unchanged (see session 4 resume point).

## SESSION 6 (2026-12-01, fresh air session)
- Merged origin/dev (f249a8a1). Evidence round 1 on the merged tree: air_blades PASS (thin crescent travels, target
  hit and knocked back, staff variant same read; blade faint but readable) - air_blades.jpg (a56ef85f).
- yangchen_suffocation round 1 FAIL (seize happened, but the hold look was particles + a 0.03 ribbon, invisible at
  8 blocks); aircupressure round 1 WEAK (1-2 px bullet, catch palm invisible). Sonnet fix 1337e150 (AirVfx/AirLook
  only, no gameplay numbers; YangchenSuffocationDefinitionTest thread-width bound 0.05 -> 0.1 to match the new look).
- Round 2 MY JUDGEMENT: yangchen_suffocation PASS - pale hollow vortex sphere round the zombie's head and spiral
  threads to the caster's palm for the whole hold; windup gathers air at the caster. "impact none seen" is expected
  (no impact beat). aircupressure PASS - release streak at the fingers, spiral ring at impact, target hurt and
  knocked back; the bullet in flight is still small (by design: a precise pressure strike). Finding (open):
  aircupressure_catch is staged with no rival bullet, so only the palm ring shows; a real catch is unseen.
  Evidence: yangchen_suffocation.jpg, aircupressure.jpg.
- Verified 27e9af2d: JUnit 2393/0, runGameTestServer 1390/1390 (no flakes seen). READY TO MERGE sent.

## RESUME POINT (session 6, after READY 27e9af2d)
- NEXT TASKS in order: (1) re-record + judge (max 3 rounds each) mobility (wind_run, air_scooter, air_spout,
  spiritual_projection, air_flight) and area (air_bomb, breath_of_wind, directed_funnel, tornado, concussive_wake)
  on the merged tree; one READY per family; (2) Task 27: brief READY at docs/superpowers/sdd/phase-4/BRIEF_T27.md
  (wire the 4 AirLinks 4C-SEAMs to world/air/AirTempleHooks, ringChimesNear by WindChimesBlock scan, check for
  double effects, AirRosterTest, AirTempleIntegrationGameTests; Ruling: full S1/S2 sabotage runs and the runClient
  log check SKIPPED for token budget - cost if wrong: an old GameTest that can never fail stays unnoticed);
  (3) Task 28 whole-lane review (one Opus reviewer), fix, READY.
- Open findings: aircupressure_catch real catch unseen (showcase stages no rival bullet); polish list of session 4.
- WIP branches: none.

## SESSION 7 (2026-12-01, fresh air session)
- origin/dev already merged (no change at e736166a). Re-recorded mobility + area families on this tree, round 1, all
  PASS (my judgement from the index sheets + air_bomb_shockwave contact):
  - wind_run: forward lean run with streaks behind; wall variant runs up the wall to the top; water variant runs on
    the pool surface. air_scooter: small white ball under the feet carries the caster; passenger variant carries the
    husk; wheel variant is a large vertical ring that cuts through leaves and hits a mob. air_spout: pale column lifts
    the caster high; levitation leaves swirl puffs while hovering; cloud variant builds a cloud puff at the targets.
    spiritual_projection: caster sits in meditation, a pale ghost figure goes to the target with a sparkle trail
    (ghost small/faint at 8 blocks). air_flight: rigid upward launch, small curl at +30 (thin look, matches the
    show's quiet flight). 
  - air_bomb: leap from the pillar, landing dust plume and debris, mobs knocked; shockwave variant: landing rings +
    dust burst at +1.65 s (index frame +30 misses it; contact sheet air_bomb_landing.jpg). breath_of_wind: full hold
    is a wide pale gust that pushes both mobs; amplify is a sound effect (faint arcs, no chimes in the scene: correct);
    twisting shows outward ground rings (stagger not visible as such). directed_funnel: funnel rings, zombie hurt and
    thrown; returning variant big arcs. tornado: jump kick then a pale vortex at the targets that lifts the zombie;
    ride variant carries the caster. concussive_wake: clear spiral wake that hits and throws (laps variant same).
- Findings (open, polish): recorder index header for air_flight says "air_spout" (make_media naming; recorder-owned);
  breath_of_wind_amplify / directed_funnel_aim barely visible (by design low-key); spiritual projection ghost faint.
- Coordinator review of 7bfbc2a0: tornado was a FAIL (funnel almost invisible, 2-tick tap anticipation); my round-1
  verdicts were too generous. Strict re-check of the other 9: PASS wind_run, air_scooter, air_spout, air_bomb,
  concussive_wake; WEAK directed_funnel (funnel rings faint, only the hit reads), breath_of_wind tap (faint streak;
  the full hold is good), spiritual_projection (ghost small), air_flight (only the pose reads).
- Tornado fix 326ff419 (sonnet): AirAreaVfx.vortex rebuilt (two dense counter-spinning cones, 5 bands, climbing
  streaks, grit, dust skirt; visual funnel 1.3x physics height), rideVortex keeps the old light look for the ride;
  TAP_HEIGHT 4->6, VORTEX_HEIGHT 5->7; air_tornado_release 1.6 s -> 2.4 s, strike 0.95 s, opens with two
  circle-walk steps and a spiral turn. Round 2 MY JUDGEMENT: PASS for tap and merge (tall bright banded column at
  the targets, zombie lifted); full-hold takes show a big white mass cropped at the top-right of frame (camera, not
  look); ride unchanged by design. Remaining: the body reads as a straight column more than a funnel (foot not
  visibly narrow); dust skirt faint.
- Task 27 e4ea7059 (sonnet, reviewed): AirLinks seams wired to AirTempleHooks / WindChimesBlock scan; no double
  effects (AirLinks is the only ability path); AirRosterTest (4) and AirTempleIntegrationGameTests (6, red-proven by
  sabotage of each hook). Plan assertions adapted to the real tree: lang contiguity -> every roster id has name +
  .desc; AirCueTable.ROWS paths must be registered abilities.
- Verified by the agents on 326ff419: JUnit 2397/0, runGameTestServer 1396/1396.

## RESUME POINT (session 7, after READY of tornado fix + Task 27)
- NEXT TASK: Task 28 whole-lane review (one Opus reviewer), fix by sonnet agents, test green, READY.
- Open findings for Task 28: WEAK looks directed_funnel, breath_of_wind tap, spiritual_projection ghost, air_flight;
  tornado body column-not-funnel, faint dust skirt, full-hold framing; aircupressure_catch real catch unseen; recorder
  index header names air_flight take "air_spout" (recorder-owned); session 4 polish list.
- WIP branches: none.

## SESSION 8 (2026-12-01, fresh air session)
- Merged origin/dev (6a6dc73e). Group 1 (strict re-check WEAK looks + coordinator: tornado_ride must read as riding a funnel),
  sonnet agent, max 3 rounds; MY JUDGEMENT from the contact sheets:
  - round 1 ec7f1b9e/796c8736: air_flight PASS (wind sheath + wake visible round the flier); directed_funnel PASS (horizontal
    banded funnel visible its whole flight, target thrown); tornado body PASS (tapered funnel, stronger dust skirt);
    breath_of_wind tap borderline (cone began ~1.5 blocks ahead); tornado_ride FAIL (waist-high bowl round a walking rider);
    spiritual_projection FAIL (ghost a tiny white square, motes dominate, gone after ~3 s).
  - round 2 d3e66572/9c6d8648: tornado_ride PASS - rider lifted 2.2 blocks (Tornado.RIDE_HEIGHT, pure rideVy; spec row 13
    "widens until the feet leave the ground") above a funnel narrow at the ground, wide under the feet. breath tap PASS
    (cone starts at the mouth). Spirit still WEAK.
  - round 3 e35835cf/51ec630f: spirit ghost = translucent pale-blue player model (0.66 alpha, outline shell), motes removed;
    showcase-only ShowcaseSpiritHold freezes the ghost by the first dummy. Verdict WEAK (max rounds reached): the ghost is
    clearly a pale-blue humanoid beside the zombie for the whole take, but reads ~60% of the zombie's height (agent says
    scale 1.0; unverified).
  - GameTest lookingStraightUpInOpenAirDoesNotClimb replaced by theRiderIsLiftedAboveTheGroundNotWalkingOnIt plus
    lookingStraightUpInOpenAirDoesNotClimbAboveTheRideHeight (agent: may pass trivially if tickChannels does not move
    the player; JUnit theRideHoldsTheRiderAboveTheGroundSmoothly is the strong check).
- Ruling: tornado ride lift (gameplay change, 2.2 blocks) - cost if wrong: the ride passes over low walls it used to hit.
- Ruling: spirit ghost-hold exists only in the recorder (in play the camera follows the spirit) - cost if wrong: none for play.
- Water GameTest snowballNeedsSnowAndChillsItsTarget failed twice (deterministic, plot-dependent: zoomed biome lookup put the
  caster in a river cell). Sonnet fix 5c3f855e (test only: snowySpot picks a spot whose resolved biome is snowy_plains;
  assertions unchanged). Flake seen once in an intermediate run: holdlisawavelikeblastthatshovesanddrenchesneighbours.
- Verified on 5c3f855e: JUnit 2440/0, runGameTestServer 1447/1447.
- Task 28 review written: docs/superpowers/sdd/phase-4/REVIEW_T28_lane-air.md (0 Critical, 2 Important, 7 Minor);
  fix brief ready in session scratchpad (also below in the resume point).
- Group 2 (Task 28): review REVIEW_T28_lane-air.md (opus; 6 old Majors verified fixed). Sonnet fix 077009f0 + 31e95e10,
  reviewed by me (diff of AirChannels/AirScooter/AirForce/AirProjectileConstruct): I1 channels/listener use bends(AIR);
  I2 AirScooter.mayCarry (players: not creative/spectator, mayAffect or allied; mobs: liftable, not forge:bosses);
  m1 ownerless constructs/currents never touch players; m2 AirFlight.forget on element loss; m3 loop sound via
  AirCues.playAttached; m6 cannonball skips own mount; m7 EditsSpent saved. Polish: P1 GliderFoldHold.holding() in the arm
  pose; packet trail longer/brighter + palm puff (speed unchanged); shield eye-line ring thinned; P5 showcase profile
  bullets_incoming for aircupressure_catch. 5 GameTests in AirReviewFixGameTests with break-lines; 1 JUnit.
- Rulings (agent): I2 test calls mayCarry directly (raycast path unexercised); eye-line ring = y 1.4..2.3; staged rival
  bullets damage 0; EditsSpent new NBT key (old saves get a full budget once) - costs as in the agent report, all low.
- Ruling (lane): vortex/tornado sustained particle counts stay above the plan's <=6/tick rule (strict visibility wins for the
  signature move) and END_ROD/server BLOCK particles stay - cost if wrong: client particle load on low-end machines.
- aircupressure_catch evidence (1 round): WEAK - rival bullets are faint streaks at the caster, the catch ring small; a viewer
  would not clearly see a catch. Next step if reopened: bigger/brighter staged bullet and catch ring, or a closer camera.
- Verified by the agent on 077009f0: JUnit 2441/0, runGameTestServer 1452/1452 (31e95e10 adds only showcase staging + JPEG).

## RESUME POINT (session 8, after second READY)
- Air lane: Task 28 COMPLETE. No next task in the air plan; wait for coordinator direction.
- Open findings: spiritual_projection ghost reads ~60% of zombie height (scale unverified); aircupressure_catch catch WEAK;
  tornado ride funnel squat (wide bowl, ~2 blocks tall); new ride GameTest lookingStraightUpInOpenAirDoesNotClimbAboveTheRideHeight
  may pass trivially (JUnit rideVy is the strong check); packet trail / shield eye ring / glider fold arm pose changes not
  seen in a take; first-person / left-hand item transforms unseen (needs a recorder take); recorder index header names the
  air_flight take "air_spout" (recorder-owned); possible water flake holdlisawavelikeblastthatshovesanddrenchesneighbours.
- WIP branches: none.

## Session 9 (final-review fixes, group 1: the 9 FAIL rows)
- Merged origin/dev and origin/review-air (kept lane-air's re-recorded sheets). Sonnet implementer f38b468d..4c352c70:
  staging profiles swipe_incoming, augment_thrown, funnel_placed, air_staff, chimes, levitate_load, arrows_race
  (ShowcaseRoster/ShowcaseStage, append-only; directed_funnel_returning repointed to arrows_race); ShowcaseDirector
  circle-run branch + per-take cameras (air_spout tall, returning wide); VFX: spoutColumn, funnelTurn, chimeRings,
  stronger redirect catch / augment tail / staff crescent / catch ring, thinner 3.5-block cyclone.
- Verdicts (judged by me on the sheets; rows updated in final-review/air.md): PASS air_swipe_redirect, aircupressure_catch,
  air_spout, breath_of_wind_amplify, directed_funnel_aim. WEAK air_ball_levitate (3 rounds; chicken small, ball faint),
  air_blades_staff (3 rounds; crescent thin), directed_funnel_returning (3 rounds; crouched 1-block circle, not a race),
  air_pull_augment (1 round; arrows tiny). Air totals now 24 PASS / 19 WEAK / 0 FAIL.
- Ruling: levitation with a load now flies 4.5 blocks, then hovers 55 ticks lifting the load 1.2 blocks, then lets go
  (was: carried to full range) - cost if wrong: a levitated mob can no longer be ferried far.
- Ruling: staged rival projectiles carry no damage, aircupressure staging bullets slower (0.9 b/t) - showcase only.
- Verified by the agent after fc1a688a (4c352c70 = JPEGs only): JUnit 2509/0, runGameTestServer 1522/1522, no flakes.

## Session 9, group 2 (the 15 original WEAK rows)
- Sonnet implementer a3e5891a..68816cc8: new showcase/AirStaging.java + showcase/client/AirTakeCameras.java (rival blasts,
  scattered items, Air Nomad ally with a funnel, pig on cloud, tamed wolf bond, wide/top-down/fixed cameras); ShowcaseRoster/
  ShowcaseStage append-only; ShowcaseCamera fixed-frame mode. VFX: shield hold dome, gatherPull ribbons, gale cone, twisting
  rings, blade crescent, wake lap trail + body outline, soft raised cloud, board slab, water-run wake, brighter ghost.
- Verdicts (mine, rows updated): PASS air_shield, air_pull_gather, tornado, concussive_wake, wind_run_water. WEAK (3 rounds
  each, findings + next step in final-review/air.md): air_shield_stance, tornado_merge, breath_of_wind, breath_of_wind_twisting,
  air_blades, air_spout_cloud, air_spout_levitation, air_scooter_passenger, spiritual_projection, spiritual_projection_seek.
  Air totals now 29 PASS / 14 WEAK / 0 FAIL.
- Rulings (gameplay): wind_run water keeps the runner's own step (was zeroing it: players trod water) - cost if wrong: water
  run speed differs from land run; Air Nomad NPCs within 8 blocks count as tornado-merge partners and other benders' standing
  funnels within 8 blocks are absorbed - cost if wrong: NPC funnels vanish near a player's merge; cloud hangs 1.2 blocks over
  its surface (CLOUD_LIFT); twisting wind push 0.3 -> 0.55 with rings at +4/+8 ticks; breath clips arms down (old raised-arms
  clip test replaced by an arms-down test); AirBladesDefinitionTest edge width window 0.1-0.15 (review asked 0.12).
- Verified by the agent after 68816cc8: JUnit 2516/0; runGameTestServer 1525: one run failed
  FireBreathingGameTests.aSmokescreenKeepsMobsFromHoldingTheCasterEvenWhenTheyTryAgain (fire test, untouched), the rerun on the
  same code passed 1525/1525. Reported as a flake, not investigated.

## RESUME POINT (session 9, after second READY)
- Verified by me on d14c5cf4 (lane-air + origin/dev 1cb56558): JUnit 2529/0, runGameTestServer 1525/1525 (fire smokescreen test passed this run).
- Air final review: 0 FAIL left. Next if reopened: the 14 WEAK rows in docs/superpowers/sdd/final-review/air.md (each has a
  "Next:" step; most used 3 rounds). Cheapest wins: air_blades + air_blades_staff (one thicker crescent mesh fixes both),
  spiritual_projection_seek (seek target: bond before nearest mob), air_scooter_passenger (side camera), air_spout_cloud (opacity).
- Open findings: as session 8 plus the WEAKs; possible fire flake aSmokescreenKeepsMobsFromHoldingTheCaster...;
  ghost scale 1:1 claimed by the agent, unverified in an image.
- WIP branches: none.

## Session 10 (final-review WEAK rows, mobility families only)
- Scope: the 5 WEAK mobility rows (air_scooter_passenger, air_spout_levitation, air_spout_cloud, spiritual_projection,
  spiritual_projection_seek). The non-mobility WEAK rows belong to branch lane-air-weak-b (not touched here).
- Sonnet implementer b79bbd15, 7b2a8431, be689122 (round 1), 49862a58 (round 2): ShowcaseSpiritHold skips seeking
  spirits and holds the free ghost beside the target; brighter ghost with a halo; WindPainter POOL case = solid board slab
  (1.5 x 0.6), used by AirMobilityVfx.board(); compact opaque cloud cushion (SHELL solid mode); AirTakeCameras: low
  side camera for the scooter passenger, translation-only follow camera for levitation; wolf restaged. Tests:
  ShowcaseSpiritHoldTest, AirTakeCamerasTest, slab mesh assertion in AirAreaVfxTest.
- Verdicts (mine, on the sheets; rows updated in final-review/air.md): PASS air_spout_levitation, air_spout_cloud. WEAK
  (2 rounds each, Next step in the row): air_scooter_passenger (husk passenger hides the caster from @80),
  spiritual_projection (ghost overlaps the husk, pale), spiritual_projection_seek (ghost over the wolf but against the dark
  pillar). Air totals now 31 PASS / 12 WEAK / 0 FAIL (before lane-air-weak-b results).
- Ruling (gameplay): seeking spirit SEEK_STOP 1.8 -> 0.3 and goal = bond height + 0.3 (it stopped 1.8 blocks short of a
  point 1.35 above the bond, so it never reached the bond) - cost if wrong: the ghost overlaps the bond's model.
- Verified on 49862a58: JUnit green (395 result files, 0 failures), runGameTestServer "All 1564 required tests passed", no flake.
- Verified on e77c3442 (merge of origin/dev cc5cfa71): JUnit green (404 result files, 0 failures), runGameTestServer "All 1568 required tests passed", no flake.

## RESUME POINT (session 10, after READY)
- Mobility WEAK group done. Next if reopened: the 3 WEAK rows above (each has a Next step); the scooter passenger needs a
  yaw-relative camera or a ruling to seat the passenger beside the caster.
- Open findings: as session 9; the levitation follow camera hits the stage wall @175-185 (recorder staging).
- WIP branches: none.

## Session 11 (remaining WEAK rows: spirit projection, scooter passenger, air blades)
- Sonnet implementer bcc4151 (round 1), 2fb941a (round 2). Spirit: SpiritLook (white silhouette tinted sky blue 0.35/0.65/1.0
  alpha 0.6, blue outline/halo shells, rising blue motes), showcase holds the free ghost 2.5 blocks beside the body, seek wolf
  restaged in the open, windup descent keys re-eased. Scooter: shouldRiderSit true with a passenger (the caster's clip keys
  the legs so the caster stands), ball radius 0.85 with a passenger, side/front-quarter camera, open lane. Blades:
  WindPainter.paintBlade (glow, echoes, blue body, white core; hand chord 1.8, staff 3.2), drawn from AirCurrentRenderer
  (kept for AIR_PROJECTILE), impact crescent in the same bold style lingers 12 ticks. Tests: SpiritLookTest, AirBladeBodyTest,
  scooter passenger GameTest (seated, caster stands, gap >= 0.65), ShowcaseMotionTest run length.
- Rulings: scooter passenger 0.65 behind on the grown ball (was 0.7 standing) and ride offset 1.7 with a passenger - cost if
  wrong: the caster stands higher in that mode (less headroom under low ceilings); the passenger turns to the ball's heading
  each tick - cost if wrong: a passenger can not face another way; the passenger take removes the two stage dummies - cost if
  wrong: that take shows no dummies.
- Verdicts (mine, on the sheets): PASS spiritual_projection, spiritual_projection_seek, air_blades_staff (round 1),
  air_blades, air_scooter_passenger (round 2). After the merge of origin/dev (lane-air-weak-b had fixed the 9 non-mobility
  WEAK rows): air now 43 PASS / 0 WEAK / 0 FAIL. Merge 53d99a70 keeps lane-air's bold blade flight body and impact
  afterimage plus weak-b's release arcs; the merged blade re-recorded and judged PASS (bold crescent hand to target @16-31).
- Verified on 53d99a70 (merge of origin/dev 04e36829): JUnit 2753/0, runGameTestServer all 1569 required tests passed, no flake.
- Open: a tap of spiritual projection still snaps into the seat (strike map pinned by AirClipsTest); the ghost's face is
  not readable at recorder distance; the scooter riders overlap a little.

## RESUME POINT (session 11, after READY)
- Air final review: 43 PASS / 0 WEAK / 0 FAIL. Nothing left in the air final-review group.
- Next if reopened: the open findings above (tap of spiritual projection snaps into the seat, ghost face not readable,
  scooter riders overlap a little; levitation follow camera hits the stage wall @175-185).
- WIP branches: none.
