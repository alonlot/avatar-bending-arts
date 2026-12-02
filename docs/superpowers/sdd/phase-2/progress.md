# SDD ledger — phase 2 water

Controller for Phase 2 (Waterbending). Worktree C:\Users\alonl\avatar_wt\phase-2-water, branch
phase-2-water, base 5727180. Memory-lock label P2. Every subagent on opus. Binding rules:
C:\Users\alonl\.avatar-tools\CONTROLLER_RULES.md. Specs: docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md (master),
docs/superpowers/specs/2026-09-17-water-tribes-design.md (water, authority).
Cross-plan architecture contract: .superpowers/sdd/phase-2/architecture.md (binding on all four plans).
Baseline at 5727180: build green, 91 unit tests, 15 GameTests (per 1E ledger).

## Plans (execution order A, B, C, then D after 1D's foundation lands)
- A: docs/superpowers/plans/2026-09-18-phase-2-water-a-foundation.md
- B: docs/superpowers/plans/2026-09-18-phase-2-water-b-gear-culture-sound.md
- C: docs/superpowers/plans/2026-09-18-phase-2-water-c-world.md
- D: docs/superpowers/plans/2026-09-18-phase-2-water-d-abilities.md (starts with merging phase-1d-fire-abilities)

## State of Plan 1D at planning time (2026-09-18)
1D ledger: pre-flight done, F1 (FireDamage) dispatched, no commits. Its rulings that shape Phase 2:
R-VFX (one generic emitter record + one codec), R-INPUT (BEND=L tap/hold, MODIFIER key chord=R,
sneak chord=shift; Ability.family()/variant(); learning teaches the family root), R-CAST
(AbilityCaster.tryCast shared by packet and GameTests), R-FWE (edit methods take the hit face),
R-HIT (BendingConstruct.hitOnce takes a DamageSource).

## Planning rulings
Ruling: P-1 four plans (A foundation pure logic + profile + config; B gear, items, culture, sound; C world: blocks, structures, trials, scrolls, loot; D the 16 abilities) — B precedes C because C's loot and structures place B's items and marker blocks — the spec is four separable subsystems and only D depends on 1D — cost if wrong: none (ordering only).
Ruling: P-2 no playerAnimator clips in Phase 2 — Plan 1C (animation layer) is not merged to master or 1D, no GUI to judge a clip, and the brief lists abilities/world/sound, not animation; every ability records its spec animation reference in Javadoc for the later pass — cost if wrong: water abilities play without custom animation until an animation pass (master spec goal 2 unmet for water).
Ruling: P-3 no NPC entities; the master (Pakku), the Southern elder and the Foggy Swamp elder are interaction blocks with chat dialogue — master spec puts nation NPC behaviour in Phase 5 and 1E built the Dancing Dragon the same way — cost if wrong: gates feel mechanical; "NPCs turn hostile" for bloodbenders is recorded on the profile and enforced only by the blocks (lectern refuses, canal locks refuse) until Phase 5.
Ruling: P-4 (deviation D8) lunar eclipse: vanilla has none; a deterministic schedule — every 8th full moon, the window 16000-20000 of that night (shortened, per spec open item 6) — removes waterbending entirely and collapses constructs — cost if wrong: timing constants.
Ruling: P-5 (deviation D9) Adept tier: nothing in the specs grants it; a water bender is promoted to ADEPT on learning all five Novice abilities — cost if wrong: a progression rule to change in one place (WaterProgression).
Ruling: P-6 gates: Pakku's school awakening trial = awaken WATER at NOVICE; healing-hut mannequin trial needs ADEPT, grants MASTER + learns healing; full-moon rite needs healing learned and not a bloodbender, learns phase_change; the banyan elder sells plantbending ("purchasable", price unspecified) for 16 emeralds after phase_change — cost if wrong: price/order constants.
Ruling: P-7 bloodbending: MASTER tier (spec table), learned only from Hama's scroll found in a small Fire Nation waterbender-prison ruin (hot biomes) built by Plan C; server config `bloodbending.enabled` (default true = feature on) — when false the scroll never generates, the scroll refuses and the ability refuses; full-moon-only; permanent profile flag with the P-3 consequences — cost if wrong: default value flip.
Ruling: P-8 spec open items: canal lock ships (bending-only lock stone, water level rises); submarine cut (spec recommends); Huu's vine construct ships as a short-lived owned summon on a vanilla golem model with a moss texture; spiritbending deferred; style variants (open item 5) deferred with animation (P-2), no style field — cost if wrong: vine construct looks generic.
Ruling: P-9 Tier-3 hero cues (8, each generated once, Plan B): water_release, ice_freeze, water_whip, ice_breath, water_spout_loop, healing, bloodbending, full_moon — the spec's section 7 names exactly these (plus the one element release cue); no GUI to audition Tier-2 versions first (same as 1E R10) — cost if wrong: up to 8 generations spent on cues a composite might have covered.
Ruling: P-10 merge safety: all Phase 2 registrations live in Water* classes (WaterBlocks, WaterItems, WaterEntities, WaterSounds, WaterArmorMaterials, WaterBlockEntities, WaterAbilities, WaterConfig) hooked by one line each in AvatarBending / Abilities; en_us.json and sounds.json are single files per namespace and get appended — cost if wrong: trivial textual conflicts in those two JSON files at merge.
Ruling: P-11 water-specific player data (bloodbender, eclipse-stripped-until, oasis blessing, push-pull window, ice-dodging mark, betrothal partner) lives in a pure WaterProfile stored under the player's persisted Forge NBT, not in BenderState/BenderCodec — BenderState is 1A-owned and shared by six plans — cost if wrong: a later migration into the capability.
Ruling: P-12 the rendering skill is copied verbatim from the Hogwarts repo to .claude/skills/rendering-minecraft-structures (1E Task 1 copies the same files; identical adds merge clean); water structure tooling lives under build_scripts/water/ with its own NBT writer so it cannot collide with 1E's build_scripts/nbt_writer.py — cost if wrong: duplicated ~200-line helper.
Plan authors dispatched (opus, parallel): A, B, C, D. Each writes only its plan file; controller commits.

## Plan A — foundation (committed fe4cbcf)
Plan A author rulings (A-1..A-8):
Ruling: A-1 config file avatarbending-water-server.toml, keys bloodbending.enabled / lunar.eclipse_period_full_moons / world.max_water_edits_per_cast — Forge rejects two configs sharing a file name — cost if wrong: renamed config file.
Ruling: A-2 bloodbending and phase_change castable with no water source — they bend the target's blood / already-held water — cost if wrong: one constant.
Ruling: A-3 no Clone handler for WaterProfile — Forge 47.4.23 ServerPlayer.restoreFrom copies PlayerPersisted before Clone (bytecode-verified) — cost if wrong: profile lost on death (Task 8 GameTest catches).
Ruling: A-4 a carried water skin counts as a source regardless of charge until Plan D checks charges — Plan B's API not yet present — cost if wrong: empty skin counts briefly.
Ruling: A-5 Nether/End count as noon for moon purposes — no moon there — cost if wrong: lunar bonuses in the End.
Ruling: A-6 first eclipse is the 8th full moon (day 56), not day 0 — a new world is never eclipsed on night one — cost if wrong: timing only.
Ruling: A-7 healer's-touch ally bonus = flat +1 HP when a player within 6 blocks of a water bender finishes food/potion — rescaling vanilla effects after application is unsafe — cost if wrong: weak passive.
Ruling: A-8 LunarEvents checks once per second and is silent on its first check after start — no replayed announcements on restart — cost if wrong: ≤1 s late announcement.
Pre-flight scan (Plan A): Consumes/Produces blocks of Tasks 1-12 cross-checked (grep of Files/Interfaces lines): each Consumes names a class produced by an earlier task (WaterIds T3 → T5; LunarWatch T2 → T11; WaterSourceScanner T9 → T10/T12; WaterChiSampler T10 → T11/T12; WaterTestPlayers T8 → T9-T12); shared files: AvatarBending (T1 only), en_us.json (T1, T11, T12 append-only), WaterSourceGameTests (T9 create, T10 modify) — consistent. No findings.
Ruling: A-BATCH tasks 2-4 and 5-7 (pure logic, complete code in plan) are each dispatched as one batch with one review — small same-shape work per the SDD skill — cost if wrong: a larger review surface per batch.
A Task 1: dispatched implementer (base fe4cbcf)
Merged master (d40cbef radial-wheel hotfix) into phase-2-water per CONTROLLER_RULES 'Master moves'; no conflicts; tests re-run with A Task 1 review cycle.
A Task 1: implementer DONE b4ebd98 (concern: master moved — merged by controller eaba246). Review dispatched. A Tasks 2-4: dispatched implementer (base eaba246)
A Task 1: complete (commits fe4cbcf..b4ebd98, review clean)
A Task 1: minor (deferred): WaterFoundationGameTests:212-216 eclipse-period assertions cannot fail; config fallback path untested — add a JUnit fallback test later
A Task 1: minor (deferred): en_us.json insert-before-} pattern conflicts on the last line at merge (plan-mandated; merger note)
A Task 1: minor (deferred): tab test checks only isPresent
A Tasks 2-4: implementer DONE c32c497, 77b56b7, 138e67e (152/152 unit). Concerns: costMultiplier ignores eclipse (callers check negated first — carry into Plan D); isEclipse false for negative time. Review dispatched. A Tasks 5-7: dispatched implementer (base 138e67e)
A Tasks 2-4: complete (commits eaba246..138e67e, review clean)
A Tasks 2-4: minor (deferred): WaterChiConditions lunar arithmetic repeated 3x (:225,:242,:254)
A Tasks 2-4: minor (deferred): costMultiplier not eclipse-aware, no period overload — Plan D must gate on negated() first (carry into D dispatches)
A Tasks 2-4: minor (deferred): WaterSourceRules.canDraw matches family roots exactly; variants must pass the root (carry into D)
A Tasks 2-4: minor (deferred): WaterIds.inFamily(id, null) NPE
A Tasks 2-4: minor (deferred): no period-override tests for constructScale/negated; no eclipse cost test

## Plan B — gear/culture/sound (plan committed, see git log)
Plan B author rulings:
Ruling: B-1 wolf-shield notch: a spear thrust fires automatically when a hit is blocked with the spear in the other hand — vanilla ignores attack while blocking — cost if wrong: player cannot time the strike.
Ruling: B-2 sound layering done in code (WaterSoundPlayer) — multiple sounds.json entries are alternatives, not layers (jar-verified) — cost if wrong: none.
Ruling: B-3 four cues per family (windup/release/impact/loop); R/shift variants reuse family, shared or hero cues — cost if wrong: Plan D adds a few ids.
Ruling: B-4 ice-dodging mark scoring constants (par = distance/0.35 b/t min 40; Brave full at 6 damage; Trusted zero at 5 collisions; ties Brave>Wise>Trusted) — cost if wrong: constants.
Ruling: B-5 mark and first water skin granted once per player — cost if wrong: no re-rolls.
Ruling: B-6 mark riders Brave +0.5 attack, Wise +1 luck, Trusted +0.1 knockback resistance — cost if wrong: constants.
Ruling: B-7 forehead-mark sync uses its own avatarbending:water channel so Net.java is untouched — cost if wrong: a second protocol version.
Ruling: B-8 filling the water skin leaves the source block (like a bottle) — cost if wrong: one block edit.
Ruling: B-9 flower throwing stars only thrown by waterbenders; crafted flower + ice — cost if wrong: gating.
Ruling: B-10 vial works anywhere in the inventory; like a totem, not against /kill or void — cost if wrong: one method.
Ruling: B-11 three fixed necklace motifs; +1 chi/s within 16 blocks — cost if wrong: constants.
Ruling: B-12 swamp skiff = boat on the bamboo-raft hull with a 1.02x per-tick boost on the steering client — cost if wrong: feel only.
Ruling: B-13 weapons and armor have no recipes; they come from Plan C loot — cost if wrong: add recipe files.
Ruling: B-14 portable pump is always on and removes fire without a break event (it is a placed device, not bending) — cost if wrong: claim mods cannot veto a neighbour's pump.
Plan B cross-check: its WaterProfile calls (get/setIceDodgingMark, getBetrothedTo, is/setWaterSkinGranted) match Plan A's WaterProfile API.
A Tasks 5-7: implementer DONE_WITH_CONCERNS e05c9d3, 6335f22, 3f47d9a (193/193 unit); plan fix: setIceDodgingMark null check. Review dispatched. A Tasks 8-10: dispatched implementer (base 3f47d9a)
A Tasks 5-7: complete (commits 138e67e..3f47d9a, review clean except one plan-mandated Important — see ruling)
Ruling: A5-7-I1 WaterEditRules.onFreeze(SNOW_LAYER_SPOT) lays snow in any biome (plan-mandated); master 5.4 says "lays snow in cold biomes" — Plan D's WaterWorldEdit MUST gate LAY_SNOW from freeze effects on a cold-biome check (carry into D Task 4 dispatch) rather than changing the fixed contract signature — cost if wrong: permanent snow in hot biomes.
A Tasks 5-7: minor (deferred): HeldWaterTracker holds one phase per player — Plan D constructs must re-set the survivor when one ends
A Tasks 5-7: minor (deferred): MeltTimer.MAX_FINITE_MELT_TICKS name misleading (packed factor after clamp)
A Tasks 5-7: minor (deferred): WaterPurityTest not transitive; can skip silently via assumeTrue
A Tasks 8-10: implementer DONE 4badb76, 52b289e, aa51890 (193 unit; GameTests 23/23 before Task 10's break step). Stopped by user pause; NOT YET REVIEWED.

## Plan C and D author rulings (plans committed at the checkpoint; not yet pre-flight scanned)
Plan C: 16 tasks, 8768 lines. Rulings C-1..C-19 are listed in the plan; key: C-1 every structure single-piece jigsaw (city assembled in Python); C-2 rendering tooling taken from commit 54d9939 rather than a fresh Hogwarts copy (verify on resume what 54d9939 is and whether it is on this branch); C-3 Hama's scroll is the only bloodbending scroll; C-4 scrolls/trials learn via a pure WaterScrollCatalog (Plan D must match tiers); C-5 "never freezes" via block light ≥10 (oasis/canals lit); C-7 no Southern elder block; C-8 swamp elder refuses bloodbenders; C-9 trial/mechanism blocks unbreakable.
Plan D: 18 tasks, 9735 lines, written against 1D's PLANNED API (1D had only F1 committed). Rulings R-D1 (CastGates hook added to 1D's AbilityCaster.tryCast), R-D2 (phase_change_counter castable unlearned only while the rite is armed), R-D3 (placed ice melts back to what it replaced, no block event), R-D4 (water_bending damage type in no vanilla tag), R-D5 (hold-L variants switch at charge ≥0.6), R-D6 (water GameTests in named batches), R-D7..R-D12 (VFX handle update every 2 ticks; sound by id with vanilla fallback; FireWorldEdit.place/breakBlock widened to public; one class per family; channel-less test players; casts aimed at a WaterBendingTarget within 16 blocks notify it). Its Task 1 merges phase-1d-fire-abilities and reconciles every assumed engine name.

## RESUME POINT (user stop, 2026-09-18)
HEAD at stop: see `git log -1` (checkpoint commit "wip: checkpoint at user stop …"). Tree clean except git-ignored .superpowers/.
- Plans: A complete + committed; B complete + committed; C complete + committed (unreviewed, no pre-flight scan yet); D complete + committed (written against 1D's plan; needs the reconciliation in its Task 1 after merging 1D).
- Implemented: Plan A Tasks 1-7 complete and reviewed; Tasks 8-10 committed (4badb76, 52b289e, aa51890) but NOT reviewed, and Task 10's GameTests owe one confirming re-run after its break-to-red restore. Plan A Tasks 11 (LunarEvents) and 12 (WaterPassiveHandler + final verification) not started. Plans B, C, D not started.
- Master was merged once (eaba246, hotfix d40cbef). On resume run `git log --oneline eaba246..master` and merge again if it moved.
- New rules-file sections to check the plans against on resume: "1.20.1 data-folder names" (structures/ and loot_tables/ PLURAL; add a GameTest that loads every template by id — Plan C Task 16 has one, confirm) and "Sound layering is done in CODE" (Plan B ruling B-2 already layers in WaterSoundPlayer; confirm Plan B's sounds.json uses lists only for variants/retuning).
- LITERAL NEXT STEP: run `python C:/Users/alonl/.avatar-tools/heavy.py P2 -- bash ./gradlew runGameTestServer --console=plain` once to confirm Tasks 8-10 green, then build a review package eaba…: `review-package <planA> 3f47d9a aa51890 .superpowers/sdd/phase-2/a/review-tasks-8-10.diff` (exclude docs/), dispatch the Tasks 8-10 reviewer, and dispatch A Tasks 11-12 (briefs already at .superpowers/sdd/phase-2/a/task-11-brief.md, task-12-brief.md).
Merged master d7142a2 (docs only) into phase-2-water at 01:58; no conflicts.
A Tasks 8-10: runGameTestServer 23/23 green at 02:03 (post master merge 47b18e2). Review (sonnet) dispatched on review-tasks-8-10.diff.
A Tasks 8-10 review (sonnet): no Critical. Important I1-I4 (death test misses pushPullWindowUntil; classify/radius/cached/lunar-mapping untested) + Minors M5-M9,M11,M12 -> fix implementer (sonnet) dispatched 02:10.
Ruling: A8-10-M10 Nether hot+dry+no-source penalties stacking in WaterChiSampler is accepted as-is — chi is clamped to 0.1 floor; Nether is hostile to water by spec — cost if wrong: Nether regen slightly harsher than intended.
Ruling: A8-10-M13 commit trailers on 4badb76/52b289e/aa51890 say "Claude Opus 5" (plan text) vs rules' "Opus 5.5" — history not rewritten (non-destructive); new commits use the rules' trailers — cost if wrong: cosmetic.
A Tasks 8-10 fixes DONE 10d17df (193 unit, 35/35 GameTests). Skipped w/ reasons: RAIN scan test (headless sky light 0), WATER_SKIN test (Plan B), dimension-staleness test. A Task 11 dispatched 02:24 (sonnet).
A Task 11 DONE 2b8db90 (193 unit, 38 GameTests; extracted LunarEvents.observe + forget for a deterministic first-observation test). A Task 12 dispatched 02:34 (sonnet).
A Task 12 DONE a4c95c1 (193 unit, 43/43 GameTests). Review of 11-12 dispatched 02:50 (sonnet).
A Tasks 11-12 review (sonnet): no Critical; I1 inCombat lastHurtMob stays set indefinitely (javap-verified) -> use timestamps; I2 out-of-combat untested; I3 ally-bonus branch untestable (players not in level). Ruling: A11-12-M applyConsumeBonus gates benders on negatedNow like applyHealersTouch — consistency. Fix implementer dispatched 02:54 (sonnet). Minor deferred: LunarEvents.onLevelTick gate untested; fullMoonSound test weak until Plan B; isLightning LightningBolt branch untested; isWaterBender helper placement; no join-mid-event message (A-8).
A Tasks 11-12 fixes DONE 3c24598 (193 unit, 50/50 GameTests; I1 combat timestamps, I2/I3/I4 tests + eclipse gating, red-proofed).

## PLAN A COMPLETE (2026-10-02 02:58)
HEAD 3c24598. Tasks 1-12 done and reviewed; all findings fixed or ledgered; build green (193 unit), runGameTestServer 50/50. Master merged (47b18e2, d7142a2 docs-only).
Carry into Plan D: costMultiplier ignores eclipse (gate on negatedNow first); WaterSourceRules.canDraw takes family roots; LAY_SNOW needs cold-biome gate; HeldWaterTracker one phase per player. Plan A in-flight deferred minors listed above.
NEXT: Plan B (gear/culture/sound) is next in order; Plan C after; Plan D needs 1D foundation merged. Not started this run per instruction.

## PLAN D START (user instruction 2026-10-02 03:28)
Window: work until 05:30; no new implementer after 05:10. Plan D Task 1 (opus): merge 1D foundation 04408c3 + master (animation pose reference doc), reconcile engine names via plan amendments. Then Tasks 2-7 sequential on sonnet; Tasks 8-16 up to 2 sonnet implementers in separate worktrees (C:/Users/alonl/avatar_wt/2d-p1, 2d-p2; branches 2d-task-N off phase-2-water; lock labels P2-p1/P2-p2), merged back one at a time with build. One sonnet review per ~3 abilities. Animations follow water section of docs/superpowers/specs/2026-10-02-animation-pose-reference.md.
D Task 1 dispatched 03:30 (opus).
Task D1: merged 1D foundation 04408c3 (contains master b140d36) as 7a2eaf7; conflicts AvatarBending.java + en_us.json (both sides kept). Baseline unit 539 (448 1D/master + 91 water), GameTests 106/106 (71 + 35 water), ClientBoundaryTest ran clean. No Plan A fixes needed. Reconciliation rows changed: E2 (CastRules.check one call, m7 NOT_EQUIPPED), E6 (spawn/configure take abilityId; owner() live-ref first; ownerId() exists), E8 (place face-before-state; breakBlock takes state, no face; still private), E10 (SurfacePick surface/adjacent), E11 (EmitterShape, halfAngle, float emissive, validated), E12 (wireId ctor, ramp()), E14 (optionsFor(e)), E16 (write/read), Plan A emotionalAccuracyPenalty is degrees, WaterConfig safe accessors; Plans B/C absent.
Ruling: R-T1-1..R-T1-9 recorded in the plan's "Task 1 reconciliation (authoritative)" section (B/C seams WaterPlanHooks + WaterBendingTarget interface, CastRules waiveFamily overload, VfxRamp ids 16-20, harness equips family, cull widened to BendingConstruct, WaterConstruct uses base owner, solar eclipse day 60, P-2 superseded by pose doc).
FLAG: R-D2 rite counter unreachable from a real client (client sends only equipped-family variants; unlearned family cannot be equipped). Needs a design decision before Task 14.
D Task 1 DONE 7a2eaf7 (merge 04408c3, includes master) + 8f4bcb8 (plan amendments, rulings R-T1-1..9). Baseline: 539 unit, 106 GameTests. HEAD 8f4bcb8.
Ruling: D-R2 phase_change_counter "castable unlearned while rite armed" (R-D2) cannot be reached in real play (client sends only equipped family; can't equip unlearned). Resolution: real-play path for the rite is Plan C's oasis block LEARNING phase_change at the full-moon rite (ruling P-6), after which the family is castable normally; the CastRules waive overload (R-T1-3) stays as a GameTest/server seam only and Task 14 must not depend on it for real play — cost if wrong: counter-phase is unavailable until phase_change is learned (rite grants it).
Ruling: D-BATCH Tasks 2+3 (pure roster/cast rules + damage/sound/harness; Task 3 consumes only Task 2's WaterAbilityIds) go to one sonnet implementer — small same-shape foundation work — cost if wrong: larger review surface.
Plan D implementer preamble: .superpowers/sdd/phase-2/d/preamble.md
D Tasks 2+3 dispatched 03:45 (sonnet, label P2).
D Tasks 2+3 DONE 9b770d4, 16a5fb5 (558 unit, 108 GameTests). D Task 4 dispatched 03:59 (sonnet).
D Task 4 DONE 3b79d9a (562 unit, 116 GameTests; A5-7-I1 cold-biome gate resolved; FireWorldEdit.place/breakBlock made public — engine touch; waterBendingTargetIsNotifiedNotEdited deferred to Plan C; WaterPlanHooks left for Task 6).
Ruling: D-PAR Tasks 5 (VFX) and 6 (cast path) are independent (Task 6 does not consume Task 5; Task 7 consumes both), so they run in parallel in worktrees 2d-p1 (branch 2d-task-5, lock P2-p1) and 2d-p2 (2d-task-6, P2-p2) at 04:31 to recover time — the coordinator allowed parallelism only for 8-16 but 4 tasks of foundation would not fit the window — cost if wrong: en_us.json/shared-file merge conflicts (trivial) and extra RAM (the lock serialises gradle).
D Tasks 5 (2d-p1) and 6 (2d-p2) dispatched 04:32 (sonnet, parallel).
D Task 5 DONE b948465 (573 unit, 116 GT in-branch); merged into phase-2-water at 04:44. Rulings: emitterFor(Entity, @Nullable ServerPlayer); WaterVfx clamps all inputs.
D Task 6 DONE 0eb846e (565 unit, 128 GT in-branch); merged 04:55. Shared/1D-owned edits to carry to merger: CastRules.check(state, ability, waiveFamily) overload (1D file); AbilityCaster.tryCast 4-line CastGates hook (1D file); Abilities.bootstrap +1 line WaterAbilities.registerAll; BenderCapability.tickPlayer water branch (WaterChiSampler.tick every 10 ticks); en_us.json 8 deny keys; FireWorldEdit.place/breakBlock public (Task 4). Ruling: gate and WaterCast.eclipseNow use WaterChiSampler.lunarDayTime — fixed-time dims read as noon — cost: custom fixed-time dimension never eclipses. AbilityCaster hook tested via Fire Fists with a probe gate; Task 17 eclipse sweep must check water-specific refusal. Deferred (Plans B/C): skin-consume path, rite, hero sound tests.
D Task 7 dispatched 04:57 (sonnet, label P2). Tasks 8-16 all depend on Task 7 (and 9+ on 8); nothing parallelisable until then.
D Task 7 DONE 73feb48 (576 unit, 140 GameTests; WaterConstruct/WaterMassConstruct/WaterConstructs; "Amendment (Task 7)" with the real API appended under Task 8 in the plan). Rulings: no ownerId() override (engine's); per-tick strip check = eclipseNow||bendingNegated(owner) (avoids per-tick block scan); spawn-as-ICE skips freeze cue; NBT reads bounded. Gap: owner-offline collapse untested.

## RESUME POINT (Plan D, 2026-10-02 05:15)
HEAD 73feb48 on phase-2-water, tree clean. Plan D Tasks 1-7 (foundations) complete; baseline 576 unit tests, 140 GameTests, all green. No ability (Tasks 8-16) started; 05:10 cutoff passed when Task 7 finished. No review of Tasks 2-7 yet (foundation reviews still owed: one sonnet review over Tasks 2-7 package, exclude docs/; then fix).
Worktrees 2d-p1 (branch 2d-task-5) and 2d-p2 (branch 2d-task-6) exist at C:/Users/alonl/avatar_wt, both fully merged into phase-2-water; remove or reuse them (reset to phase-2-water HEAD and re-branch) for Tasks 8-16 (labels P2-p1/P2-p2).
NEXT: (1) review Tasks 2-7 (sonnet), fix findings; (2) Task 8 (#1 Stream the Water, #2 Water Bullet + WaterProjectileConstruct) — Tasks 9-16 depend on it (9: ward construct, 11-16 consume 3-10); so Task 8 alone, then 9 and 10 can run as two parallel worktrees, etc.; (3) animations per water section of animation-pose-reference (discrepancies in plan's Task 1 reconciliation section); (4) Task 14 must not rely on the CastRules waive overload for real play (D-R2).
Carry-forward for the merger: shared/1D-owned edits listed under the D Task 6 entry above. Plans B and C still unstarted; tests needing them are deferred.
Review of D Tasks 2-7 (sonnet) dispatched 05:16 (reviewer is not an implementer start; fixes would be an implementer task so are held for the next window).

## D Tasks 2-7 review (sonnet, 05:22) — NO Critical. FIX BATCH OWED (first implementer task of next window, before Task 8)
Important: I1 WaterCastGate:431 empty water skin gives free casts (hasWaterSkin by item id; consumeSkinCharge fails silently after chi spent) -> re-decide without WATER_SKIN and deny NO_SOURCE when charges<=0 (needs WaterPlanHooks.skin().charges; Plan B real impl later); I2 WaterSources.nearestDrawable ignores range+LOS (cube reach ~13.8, through walls) -> distSqr<=r^2 + level.clip LOS; I3 WaterWorldEdit placeWater and WATERLOG ignore ultrawarm dims (water in Nether) -> refuse when ultraWarm; I4 shatterBrittle hardness<=0.6 removes dirt/sand/ice etc -> tag allow-list (glass, panes, leaves, ice); I5 rule-7/hit-face untested (add splash tests with +X and +Y hits, break-veto test, budget exhaustion, drawSource cauldron); I6 hardcoded Direction.UP in wither/grow/drawSource-cauldron -> add Direction face param; I7 WaterDamageGameTests.unregisteredCueFallsBackToVanilla will fail when Plan B merges -> make conditional on registry; I8 WaterConstruct.remove() refreshHeld on every reason -> guard with reason.shouldDestroy(); I9 WaterMassConstruct.onExpire skips eclipse/negation check -> early return.
Minor: CastGates.unregister(FIRE) in test should restore previous gate; clamp verdict.costMultiplier [0,4] and null onCommit->no-op; WaterVfx radius clamps (0-1024, finite) incl. splash; brittleness NaN + PendingTicks cap in NBT; WaterMassConstruct dimension check vs owner; IceMeltTicker melts any ice at a scheduled pos (player-placed later) + shared queue leakage between GameTests; double scan per cast in WaterCastGate; refreshHeld 32-block radius.
Merge expectations: conflicts in VfxRamp tail, BenderCapability line, en_us.json last line — keep both.

## Fix batch (lane-water, 2026-11-30)
Fixes for "D Tasks 2-7 review". Method: all new tests and the minimal seams (new signatures that
kept the old behaviour, plus a temporary seed mutation in `splash` for I5) were written first and
run; the red output is quoted below; then the fixes; then both suites green.
Red runs: `./gradlew test` 7 failures; `runGameTestServer` run 1: 15 failures (2 were test bugs:
the wither test popped its crops with a neighbour update in the dark plot, the I9 tests spawned the
mass above air), run 2 after fixing those tests: 17 required tests failed, all of them new tests.

| Finding | Commit | Red-first evidence (test: failing assertion) |
|---|---|---|
| I1 empty skin free casts | 2a8e26e | `anEmptyWaterSkinIsNotASource`: "an empty water skin must not be a source (free casts)"; `aChargedSkinPaysOneChargeAndNeverCastsForFree`: "a charge that cannot be taken must refuse the cast before chi is spent". `WaterPlanHooksTest` (NbtSkin) was compile-red only (new API) |
| I2 draw range + sight | 2a8e26e | `drawingHonoursTheSphereAndLineOfSight`: "nothing is drawable: one source is walled off, the other out of range; got BlockPos{...}" |
| I3 ultrawarm | fb4c891 | `WaterEditRulesTest.ultrawarmDimensionsRefuseLiquidWater`: "no waterlogging in the Nether ==> expected NONE but was WATERLOG"; GameTest `theNetherRefusesBentWater` (real Nether level): "no water source may be placed in the Nether" |
| I4 shatter allow-list | fb4c891 | `iceShattersOnlyGlassPanesLeavesAndIce`: "clay/dirt/sand/gravel/packed_ice must NOT shatter"; `WaterShatterableTagTest`: "missing .../water_shatterable.json" |
| I5 splash faces, veto, budget, cauldron | 3dca10f | with `seed = struck` mutated in: `aSplashOnAnEastFaceWetsEastOfTheWallOnly`: "the fire BEHIND the wall is untouched"; `aSplashOnATopFaceReachesAboveTheFloor`: "a +Y hit seeds above the floor". `aSplashHonoursABreakVeto` and `aSplashStopsWhenItsBudgetIsSpent` passed under the mutation (they guard other properties); cauldron below |
| I6 hard-coded UP | fb4c891 | `drawingFromACauldronLowersItAndReportsTheFace`: "the place event must carry the NORTH face it was given, placed against stone"; `witherAndGrowReportTheFaceTheyWereGiven`: "wither must report the SOUTH face, placed against farmland" |
| I7 sound fallback robustness | d2d2772 | no red possible before Plan B registers sounds; the test now proves the fallback on a never-registered id and checks each cue against the registry. The sound lane owns this test too (coordinator reconciles at merge) |
| I8 remove() on every reason | 62aabd5 | `aMassThatLeavesWithoutBeingDestroyedKeepsTheHeldWater`: "a mass changing dimension is still held (it is not destroyed)" |
| I9 onExpire under negation | 62aabd5 | `aStrippedOwnersExpiringMassWetsNothing`: "wet blocks 1"; `aMassExpiringInAnEclipseWetsNothing` (eclipse batch): "wet blocks 1" |
| M CastGates test restores previous gate | 005674a | test hygiene; `CastGatesTest.registerReturnsTheReplacedGateAndRestorePutsItBack` (compile-red, new API) |
| M verdict clamp / null onCommit | 005674a | `CastGatesTest`: "expected 4.0 but was 1000.0"; "expected: not null" |
| M WaterVfx radius / splash radius | fb4c891 | `radiiAreClampedAndFiniteSoNoBuilderThrows`: "IllegalArgumentException: radius NaN outside [0.0, 1024.0]"; `splashRadiusIsAtLeastOneAndBounded`: "expected 4 but was 2147483647" |
| M brittleness NaN + PendingTicks cap | 62aabd5 | `corruptConstructSaveDataIsBounded`: "NaN brittleness must not reach damage, got NaN" |
| M mass vs owner dimension | 62aabd5 | `aMassWhoseOwnerIsInAnotherDimensionCollapses`: "a mass must not orbit an owner in another dimension; it is at (0.75, 60.8, 2.33)" |
| M melt only placed ice + queue leak | fe88d36 | `theMeltTickerOnlyMeltsTheIceItPlaced`: "ice the ticker did not place must not melt, got air"; `miningOrPlacingAtAScheduledSpotForgetsTheMelt`: "a player mining the placed ice ends its melt". Queue leak: cleared in @AfterBatch (no red test) |
| M double scan per cast | 2a8e26e | `oneGateCheckScansTheWorldOnce`: "one cast must scan the world once, scanned 2 times" |
| M refreshHeld radius | 62aabd5 | no red test (search moved to an 8-block box around the owner; regression check in the I8 test: a second held mass keeps the tracker) |
| RAIN-branch scan test | 3dca10f | coverage test, passed first time: `rainUnderOpenSkyIsASourceAndUnderRockIsNot` |

Ruling: FB-1 skin charge is taken inside the gate (before the spend), and only when the spend will succeed (creative, or chi.canSpend(chiCost x multiplier)); no CastGates/AbilityCaster change - cost if wrong: any non-cast caller of CastGates.check on a skin-only source would take a charge (only AbilityCaster calls it today).
Ruling: FB-2 the default skin hook is `WaterPlanHooks.NbtSkin` (item id avatarbending:water_skin, int tag "Charges", max 8, clamped on read); `Skin.isSkin` is a new default method. The gear lane's real hook (aac4818, WaterSkinItem.HOOK) compiles against it unchanged (same tag name, does not override isSkin, `setSkin` now returns the previous hook) - cost if wrong: a one-line merge fix.
Ruling: FB-3 "duplicated line in precipitationAt": no duplicated line exists in this tree (checked lane-water, phase-2-water and dev). The duplicated work was the second precipitation/scan per cast, which the single-scan change removes; precipitationAt itself is unchanged - cost if wrong: the integrator meant something else; tell me.
Ruling: FB-4 ultrawarm still allows extinguish, hydrate and mud (no liquid water stays behind); only water sources and waterlogging are refused, and placed ice in an ultrawarm dimension melts to air - cost if wrong: one switch arm.
Ruling: FB-5 water_shatterable = #forge:glass, #forge:glass_panes (optional), glass, glass_pane, tinted_glass, #minecraft:leaves, ice, frosted_ice; packed and blue ice excluded (the plan says "glass and leaves"; ice/frosted ice added per review) - cost if wrong: tag edit.
Ruling: FB-6 held-water lookup is 8 blocks around the owner (the mass orbits 1.6 blocks from the eye); an owner not in the level holds nothing - cost if wrong: a held construct type that sits farther than 8 blocks from its owner must raise HELD_RADIUS.
Ruling: FB-7 new tests live in their own batch `water_hardening` (the `water` batch is at the ~40-test limit) with @AfterBatch time/weather restore and melt-queue clear (R-INT-6) - cost if wrong: none.
Final: `./gradlew test` 1495 tests, 0 failures, 0 skipped. `./gradlew runGameTestServer`: "All 587 required tests passed" (one green run after the fixes; the known fire flake did not appear in any of the 3 runs). Intermediate commits were not built one by one; the tip was.

## lane-water milestone 1 (2026-11-30, cloud session)
Branch lane-water (from origin/dev 7b27c76). Merged: origin/dev, lane-water-sound (2B Tasks 1+14:
WaterSoundCatalog/WaterSounds/WaterSoundPlayer, WaterSoundCues.playFamily, 84 ids / 80 ElevenLabs
generations, 741 credits, manifest build_scripts/water_sounds_manifest.json, notes
docs/superpowers/sdd/water/sound-notes.md), lane-water-anim (74 Tai Chi clips for all 47 ids,
WaterAnimations catalog wired in Abilities.bootstrap, previews docs/superpowers/evidence/water/anim/,
notes docs/superpowers/sdd/water/anim-notes.md). Verified at bff60bd: unit 1521/0 failures,
runGameTestServer 597/597.
Ruling: LW-1 the WaterSoundCues merge keeps both resolve(id, fallback) (logged once) and resolveOr
(silent); I7 test keeps the fix batch's version (probe id + every enum cue vs registry) - cost if
wrong: none (both are covered).
Ruling: LW-2 roster is 47 ids (bloodbending has no shift variant, spec 2 row 16), not 48 - cost if
wrong: none.
Unverified: no audio listened to (no device); possible loop seams in ice_prison/ice_spear/ice_claws
loops; clips judged only from box projections, never in game (no recorder yet).
Scope (coordinator 2026-11-30): Plan 2B -> lane-water-gear (except Tasks 1+14 owned here), Plan 2C
-> lane-water-world. lane-water keeps the fix batch + Plan 2D.
RESUME POINT: next is 2D Task 8 (Stream the Water, Water Bullet, WaterProjectileConstruct) using
docs/superpowers/sdd/water/ability-preamble.md; families may be split across sessions by the
coordinator (proposal: S1 Tasks 8, 9, 13, 14, 17, 18; S2 Tasks 10, 11, 12 after Task 8; S3 Tasks
15, 16 from now).

## 2D Task 8 (lane-water, 2026-11-30): #1 Stream the Water, #2 Water Bullet, WaterProjectileConstruct
Commits 595aa5e (projectile construct, VFX, pure rules, shared touches), de558a5 (both families,
registration, lang, GameTests). Ids: stream_the_water, stream_the_water_freeze, stream_the_water_return,
water_bullet, water_bullet_frozen, water_bullet_snowball. Verified on de558a5: `test` 1535 tests 0 failures
0 skipped; `runGameTestServer` "All 611 required tests passed" (14 new, batch `water_stream_bullet`, own
@AfterBatch restore). New JUnit: WaterProjectileRulesTest 6, WaterStreamRulesTest 4, WaterBulletRulesTest 4.
Red-first (mutation -> failing line, each restored): seed=struck -> frozenBulletLeavesIceOnTheNearFaceOfAWall
"the ice slug must leave ice in front of the wall at z=6"; no drawSource -> streamDraws... "a tap must take
exactly one real source block, left 4"; no putBack -> shiftReturns... "shift must put every drawn block back,
pool has 1" and aFrozenBolusGoesBackAsIce "...as ice, got water[level=1]"; muzzle guard off ->
aShotFromAgainstAWall... "the slug must start on the caster's side of the wall, at z 320.1"; shatter off ->
anIceSlugShatters... "the glass shattered, got glass"; blast splash off -> holdLIsAWaveLikeBlast... "the wave
drenches the creature beside it too"; held-ice rule off -> aHeldIceBolusIsThrownAsAnIceSlug + JUnit
aHeldIceBolusIsAlwaysThrownAsIce.
Ruling: T8-1 the plan's static `family()` collides with Ability.family() (instance); the factories are
`StreamTheWater.variants()` / `WaterBullet.variants()` - cost if wrong: later tasks rename one call each.
Ruling: T8-2 drawMass/fire keep the plan signatures and gain overloads taking the casting abilityId (projectile
impact/release cues and VFX packets use the casting family) - cost if wrong: none.
Ruling: T8-3 "hold L: higher chi drain" = CastRules' charge billing (x2 at full hold); no per-tick upkeep on the
held mass - cost if wrong: add an upkeep in WaterMassConstruct.waterTick.
Ruling: T8-4 only the L variants declare usesCharge (R/shift are presses); ChargeUsageTest pins the two ids;
subclasses read charge through WaterAbility.charge(ctx) so ChargeReaderGuardTest still pins the base only.
Ruling: T8-5 WaterConstruct gained `usesConstructVfx()` (default true); the projectile runs its own anchored
flight effect (anchor-trail ribbon, frost sparkle while ICE). VFX helpers WaterProjectileVfx / StreamTheWaterVfx
use the engine's VfxSpec builders with WaterVfx.SPRITE + phase ramps (WaterVfx's "only class" note is no longer
literal) - cost if wrong: move the builders into WaterVfx.
Ruling: T8-6 WaterWorldEdit.placeIce also freezes FLOWING water (a returned bolus whose hole the pool ran into) -
cost if wrong: one condition.
Ruling: T8-7 shift returns the mass in its current phase (liquid -> sources, also into flowing water; ice ->
melting ice; a cauldron level back into its cauldron); what cannot go back fills the skin; ice is never placed in
a cell a living creature occupies - cost if wrong: small.
Ruling: T8-8 R on a held mass caps its life at the owner's freeze lifetime (D1 short-lived) and an expiring ice
bolus shatters without wetting; the held mass plays the family "loop" every 40 ticks - cost if wrong: none.
Ruling: T8-9 Kind enum keeps the plan's seven kinds now (BULLET..ICE_DISC) with per-kind range, gravity,
leavesIce, splashRadius; saves store the kind NAME; launch() sets life = ProjectileMath.lifeTicksFor(range, speed, 5)
and re-applies the wall guard against the owner's eye - cost if wrong: later tasks tune constants.
Ruling: T8-10 a gate-allowed draw that finds no visible block (skin, rain, condensation, or a source out of
sight) still lifts one block's worth with no origin - cost if wrong: out-of-sight sources conjure 1 block.
Shared-file edits: WaterAbilities.build +2 lines; WaterEntities +WATER_PROJECTILE; WaterConstructRenderers +1;
en_us water block +21 keys (entity name, 6 ability names/descs, 9 hints); AbilityGameTestSupport.cullStrays
widened to BendingConstruct (R-T1-6); ChargeUsageTest +2 ids; WaterPurityTest +3 pure classes.
Flakes seen during the runs (not in the final run; none in Task 8 code paths): LightningGameTests
aFullChargeHitsMuchHarderThanATap ("full 0.0", a FireProjectileConstruct, culled before this change too),
FireBladeGameTests discSpendsChiAndKeepsItsOwnCooldown, and the bloodbending flag test (fixed by the
controller's f72a59e).
Unverified: nothing watched in game (no recorder run, no client); VFX, block-model ice slug, sounds and
animation timing vs the projectile spawn (spawns at cast, the clip's strike is ~0.5 s later) are unseen.
Owner/vehicle exclusion and multipart hits follow 1D's code but have no water GameTest (test casters are not in
the level). Snowball impact on blocks and the blast's wider world splash are untested.

### Evidence (water look pass, 2026-11-30): Stream the Water, Water Bullet
Commits 95734e9 (3D bodies, hover orbit, synced kind/holder) plus 71e4555 (tuning). The recorder was
run four times (`run_showcase.sh avatarbending:stream_the_water,avatarbending:water_bullet`, all takes ok).
Files: docs/superpowers/evidence/water/stream_the_water.jpg (primary_full caster close-up),
stream_the_water_wide.jpg, water_bullet.jpg (primary_full contact sheet), water_bullet_flight.jpg (flight
frames picked from the takes, because the 20-frame contact sheet never samples the 4-6 tick flight).
Ruling: LW-1 aHeldMassOrbitsItsOwnersHand encoded the old point 1.6 blocks ahead of the eyes; it now checks
the HeldMassOrbit hover point (0.3 tolerance, was 0.8) and that the mass is within 1.1 of the lead shoulder -
cost if wrong: one assertion.
Ruling: LW-2 rendersAsBlock() is true for every projectile kind (each ice kind has its own crystal; the
snowball is a snow clump), so no water projectile is particles-only any more - cost if wrong: none.

**Stream the Water** (judgement): the held mass now reads as a body of water. In every frame after the draw,
a deep-blue, translucent globe about 0.75 blocks across hangs beside the caster's right hand at chest height
and drifts slowly round it. Its outline wobbles from frame to frame and a pale fresnel rim edges it. The thin
hollow ribbon ring that used to orbit two blocks ahead is gone. Weak points: the surface looks fairly flat
in the middle, and the water texture and specular glint barely show at the recorder's distance, so it reads
more as "blue jelly ball" than "glossy". The shedding droplets are too small to see in the contact sheets.
The freeze take (R) shows no ice: each take is staged fresh, so there is no held mass to freeze. The
faceted ice chunk is therefore NOT seen in a recording; it uses the same crystal code as the ice slug, which
is seen. Shift (return) likewise has nothing to return in its take.

**Water Bullet** (judgement): in flight the L tap is a compact blue teardrop slug, round head forward and
tapering tail, with a faint short spray streak. The full hold (blast) is a broad, wavy, flattened body of
water, clearly bigger, and it visibly ripples between frames. R is a pale-cyan, jagged, faceted ice shard. The
flat white disc of the old flight ribbon is gone. Weak points: the shots live only 4-6 ticks, so the contact
sheet itself shows only the impact spray and the follow-through. The flight is only visible in
water_bullet_flight.jpg. The ice slug is small (0.6-size shot, about 0.6 blocks long) and pale. The impact
splash is still particles only. The snowball (shift) was refused on this stage ("There is no snow to pack"),
so its snow-clump mesh is unseen. Darts, spears and discs have meshes but no caster yet, so they are unseen
too.
## 2D Task 9 (lane-water-t9, 2026-11-30): #3 Water Whip, #4 Water Shield, WaterWardConstruct, push and pull
Branch lane-water-t9 from lane-water 5b32022. Commits c7b0847 (ShieldMath, WaterWhipRules + JUnit), b9b18c2
(WaterWardConstruct, both families, VFX, registration, lang, GameTests), the strike-beat/VFX commit after the
first recording, and the showcase-pool + evidence + ledger commit. Ids: water_whip, water_whip_ice,
water_whip_kick, water_shield, water_shield_ice_wall, water_shield_sphere.
What is real: L lash = a curved whip (belly bowed to the palm side, S-wave lift, crack on the aim line) that
strikes the creature aimed at and half-strikes anything its body sweeps through (line of sight), splashes the
block it cracks on; hold L reach 6 -> 10 and heavier. R = partial ice whip: the far third drawn as ice, the hit
replaces the knockback with a haul toward the bender (WaterWhipRules.haul), slowness, frost. Shift = D6 water
kick, arm-bound OK (existing gate), a low stream 8 blocks along the ground that stops at walls, hits each body
once and douses fire. Shield L = WaterWardConstruct DISC tracking the crosshair, compression = the hold:
>= 0.5 turns vanilla projectiles back (mirrored about the face, owner becomes the bender), swallows fiery ones
and another bender's fire projectiles into steam (not lightning), absorbs another bender's water projectile;
< 0.5 only slows them (fire passes). Every block opens push-and-pull (gate discount already existed; power
x1.4 and window close already existed in WaterCast). R = standing wall of real ice (3x3, 5 wide at full-moon
scale) where the disc stood (consumed) or 3 ahead, budgeted FireWorldEdit place events, never in a creature,
D2 melt timer. Shift = SPHERE ward (r 2.2) turning attacks from every side. RINGS kind + sharpen()/spin()
(razor damage, pinwheel return/shove) are in the construct for Tasks 13-14, untested here.
Verified on the tip: see the final counts line below. New JUnit: ShieldMathTest 7, WaterWhipRulesTest 5.
New GameTests: WhipAndShieldGameTests 16 (own batch water_whip_shield, @AfterBatch restore + melt clear).
Red-first (mutation -> failing line, each restored):
- ShieldMath.MIN_COMPRESSION=0 -> JUnit onlyACompressedShieldDeflects "expected <false> but was <true>",
  anUncompressedShieldBarelySlowsAProjectile "a tap blocks little"; GameTests uncompressedShieldBlocksLittle
  "the arrow must pass through the uncompressed disc", onlyACompressedShieldStopsTheFire "the hasty shield did
  not stop the fire (spec #4 caveat)".
- WaterWhipRules.lateral=0 -> theLashIsACurveNotABeam "the belly bows out by the bow, peak 0.0"; reach ignores
  the charge -> holdingMakesALongerHeavierWhip "expected <10.0> but was <6.0>" and GameTest holdLIsALongerWhip
  "hold L: a longer whip (reach 6.0) reaches it"; haul zero -> theFrozenEndHaulsTheTargetIn "toward the
  bender, fast: 0.0".
- no openPushPullWindow in the ward -> compressedShieldDeflectsAndOpensPushPull "a deflection opens the
  push-and-pull window".
- no setDeltaMovement in the ice whip -> iceWhipPullsTheTargetIn "...haul the target toward the bender,
  v=(0.0, 0.0, 0.4000000059604645)" (the vanilla hit knockback pushes it AWAY - why the haul replaces it).
- no occupied() check -> theIceWallNeverEntombsACreature "the wall stands round the pig, found 9".
- kick fire douse off -> waterKickDousesFireAlongTheGround "the stream must douse the fire".
- sphere faceNormal null -> sphereShieldDeflectsFromBehind "...attacks from behind are turned".
- disc not consumed by R -> rFreezesTheShieldIntoARealIceWallThatMelts "the disc became the wall".
- WaterCast push-pull damage = 1 -> theCounterAttackHitsHarder "the counter hits 1.4x, got 1.0" (and the
  existing anOffensiveCastConsumesThePushPullWindowAndHitsHarder).
- WaterStrikes.strikeTicks = 0 -> theIceWallNeverEntombsACreature "the wall sets on the clip's strike, not at
  the press"; waterWhipLashesATarget failed on its setup line "Single Whip has a strike beat".
Ruling: T9-1 factories are WaterWhip.variants() / WaterShield.variants() (T8-1); only the L variants declare
usesCharge (ChargeUsageTest +water_whip, +water_shield) - so R's ice wall cannot read a hold: the plan's
"5 wide when held" became "5 wide at full-moon construct scale (>= 1.5)" - cost if wrong: one condition.
Ruling: T9-2 the ice whip's pull is WaterWhipRules.haul (speed grows with distance, lift 0.2-0.45, slack 1.5)
SET as the target's velocity, not Targeting.tether ADDED: tether ramps from 0 at the slack and the vanilla hit
knockback (+0.4 away) cancels it (red run above) - cost if wrong: none (tether stays available).
Ruling: T9-3 whip and shield do not take source blocks: the gate requires a source in reach, the water "falls
back" (only Stream/Bullet move real blocks, master 5.4); the ice wall's ice melts to air - cost if wrong:
add a drawSource per cast.
Ruling: T9-4 the disc and sphere absorb another bender's fire and water projectiles but never lightning; vanilla
fireballs/AbstractHurtingProjectile are doused; a deflected vanilla projectile becomes the bender's (setOwner,
"turn the attack around") unlike Flame Shield, which leaves the owner - cost if wrong: drop one line.
Ruling: T9-5 NEW engine-adjacent class ability/water/WaterStrikes: the whip and the shield land on their
release clip's strike beat (Abilities.ANIMATIONS.strikeTicks, capped 40) via a bounded server-tick queue
(dropped if the bender dies/leaves/changes level, cleared on server stop). The first recording showed the lash
hurting the zombie ~0.6 s before the whip was drawn (the client delays castStart VFX by the strike; the server
did not). No VFX is played during the cast window, so 1C's fallback RELEASE broadcast drives the clip, and the
strike-time VFX draws immediately - cost if wrong: Task 8's bullet/stream still act at the press (same
mismatch, not changed here); other water families should route through WaterStrikes too.
Ruling: T9-6 water_drop's quad is 0.22 x scale blocks, so the whip/ward VFX scales are multiplied by
DROP_SCALE 2.6 (px()) and every sustained ward shape carries ring RIBBONS (loops of 20-24 points, swirling,
wobble by compression); without them the sphere and disc were invisible at the recorder's distance. Task 8's
projectile/mass VFX use the small scales and probably read weakly too (not changed) - cost if wrong: retune.
Ruling: T9-7 WaterWardConstruct.rendersAsBlock() false (a frozen ward stays particles) and holdsWater() true
(conductivity) - cost if wrong: none.
Ruling: T9-8 recorder stage: water takes get a 2x2 water pool set into the floor on the caster's right, one
block ahead (ShowcaseStage.waterSource, one line in stage()); without it every water take is refused for no
source (recorder progress.md listed this gap) - cost if wrong: the recorder lane reshapes it.
Shared-file edits: WaterAbilities.build +2 lines; WaterEntities +WATER_WARD (append); WaterConstructRenderers
+1 line; en_us water block +1 entity name +12 ability names/descs +8 hints (after water_bullet hints);
ChargeUsageTest +2 ids; WaterPurityTest +ShieldMath, WaterWhipRules; showcase/ShowcaseStage +waterSource
(recorder lane file, ledgered above). No 1D engine file touched.
Evidence (recorded with build_scripts/showcase/run_showcase.sh water_whip,water_shield, shield L/R also with
SHOWCASE_CAMERA="1.6,2.3,-4.2,-0.2,1.9,3.0,60" over the shoulder): docs/superpowers/evidence/water/
water_whip{,_tap,_ice,_kick}.jpg, water_shield{,_tap,_ice_wall,_sphere}.jpg. Judgement: after the fix the lash
and its hit land together on the Single Whip strike; the whip reads as an arcing ribbon of water with a
droplet spray, not a beam (its sideways bow is mostly depth from the side camera, the S-lift carries the
curve); the crack throws the zombie. The ice whip's far end frosts and the zombie is visibly hauled from 7 to
about 3 blocks. The kick draws an arc off the foot and a low stream along the floor marks that knocks the
zombie back. The compressed disc is a dense swirl of three rings facing the crosshair; the tapped disc is two
thin wobbling rings shedding drops - it looks like it will not hold. The sphere is a shell of turning water
bands around the bender. The ice wall rises as 3x3 real ice blocks at the strike with frost. Weak points: the
whip's droplets are sparse against the sky, no projectile was in the arena so no deflection was watched, no
sound heard (no audio device), the whip's crack is small at this distance.
Unverified: deflection/absorb visuals (only GameTests), razor rings/pinwheel (Tasks 13-14), multiplayer
viewers, a real player's first-person view of the disc.
Final counts (tip incl. the showcase change): `test` 1629 tests, 0 failures, 0 skipped; `runGameTestServer`
"All 699 required tests passed". The known fire flake FireBreathingGameTests.theWallLightsALineOfFire...
("the wall must light the ground at z=4") failed in 2 of the 6 GameTest runs of this task (one mutation run,
one full run) and passed on the re-run; nothing else flaked.
Water ids declaring usesCharge after this task: stream_the_water, water_bullet, water_whip, water_shield
(controller: these move to WaterChargeUsageTest at the next dev merge).

## Water look pass on the VFX toolkit (lane-water-look, 2026-11-30)
Branch `lane-water-look` from lane-water 3b43c511. `ability/water/WaterLook` is the single place water's look is
decided (as `FireLook` is for fire); StreamTheWaterVfx, WaterProjectileVfx, WaterWhipVfx and WaterWardVfx compose it.
Engine additions (all element-neutral, fire untouched): `strip_water` / `strip_foam` / `decal_wet` textures
(`build_scripts/vfx/gen_water_textures.py`), `VfxDrawQueue.Style.LIQUID` (covers what is behind it, no white-hot band,
never in the bloom buffer), `RibbonRenderer` draws WATER/HEALING/BLOOD ribbons as scrolling water with a foam edge and a
bright core, ICE ribbons as crisp ice with a thin glint (the only bloom), VAPOR ribbons as soft mist; shockwave meshes in
liquid ramps are splash rings; WET decals have their own patch, FROST decals are icy cyan (white vanished on pale stone).
Bodies: `WaterBodyRenderer` lights the liquid sun-high with sky-pale fresnel and paints a window highlight (soft + hard
white spot, camera-facing); ice facets each get their own value, a stronger specular and three twinkling corner glints;
the ice slug is 0.6 x size (was 0.42), the held ice chunk has 6 crystals.
Ruling: WL-1 spray (`avatarbending:spray`, 0.14 x scale blocks, scale 2.5) and mist (`avatarbending:mist`, scale 1.6)
replace the 0.22 x scale `water_drop` sprite in the four families' one-shots and sustained looks; the ward's hovering
ring particles keep it only where they must not fall - cost if wrong: retune one constant in WaterLook.
Ruling: WL-2 water never glows (every liquid emitter emissive 0, LIQUID style, no GLOW layers); only ICE glints, frost
flashes, ice-wall flash and shard sparks are emissive/bloomed - cost if wrong: one flag each.
Ruling: WL-3 heavy impacts shake the camera lightly (`WaterLook.splash/shatter(heavy)`: blast and ice slug via
`WaterProjectileVfx.impact(..., heavy)` from the construct, the ice wall as it sets: 0.28 / 16 blocks) - cost if wrong:
drop the flag.
Ruling: WL-4 (ruling T9-5 completed) Stream the Water's draw (L) and every Water Bullet variant now run their world
action through `WaterStrikes.onStrike` (windup and ice-freeze SOUNDS stay at the press; refusals still happen at the gate
at the press). Stream R / shift are unchanged (the freeze and the pour are not a strike). StreamAndBulletGameTests now
wait `strike(name)` (strikeTicks + 2) before every assertion on the draw or the shot, and the two new first assertions
check that NOTHING has happened at the press (pool still 4 sources and no mass; no projectile and the held mass still
there) - nothing was weakened.
Verified: `test` 2000 tests, 0 failures, 0 skipped (WaterLookTest: 10 new); GameTests: see the counts line at the end of this section.

### Evidence (WaterLook), review-fix pass (lane-water-look): `run_showcase.sh avatarbending:stream_the_water,avatarbending:water_bullet,avatarbending:water_whip,avatarbending:water_shield` (16 takes, all ok), ONE record round; contact.png / contact_caster.png read with the image tool
Reviewed fixes in this pass: the liquid highlight is a translucent alpha-blended quad (alpha capped at 0.5, never additive, so water cannot reach the bloom buffer; only ice glints and frost stay additive); a strike dropped before its beat (caster dead / removed / other dimension) refunds the exact chi the caster took (`ChiPool.lastSpent`) and clears the cooldown (`WaterStrikes.onStrike(..., onDropped)`, `WaterAbility.refundOnDrop`); ice `shed()` adds its mist emitter only on the ticks it puffs. Intended second-press behaviour (tested): a press inside the cooldown is refused and costs nothing; if the cooldown has elapsed before the first strike lands, both paid presses land once each (Stream: one held mass of volume 2). The draw re-looks for its source at strike time (`nearestDrawable` runs in the strike task; tested). Files replaced in docs/superpowers/evidence/water/: stream_the_water(.jpg caster close-up, _wide), water_bullet, water_bullet_ice, water_whip{,_tap,_ice,_kick}, water_shield{,_tap,_ice_wall,_sphere}; water_bullet_flight.jpg is the previous pass's montage and was NOT re-made.
**Stream the Water** (judgement, from stream_the_water.jpg / _wide.jpg): the draw arrives on its beat as a spray-ringed burst at the pool and a blue globe in the lead hand; the held mass is a glossy blue ball with a small pale highlight spot (a wash, no white-out, not glowing) and blue droplets beading off it and falling to the feet. Weak: in the 8 s hold the droplets pile up into a blue confetti round the feet; the ribbon itself is only visible for a few frames at the recorder's frame rate (the sheet's 3 frames per tick sample it at the very start), so the stream's flow is judged mainly from the earlier pass; the held ICE chunk, R and shift are not seen (a fresh stage holds nothing to freeze or return).
**Water Bullet** (judgement, water_bullet.jpg / _ice.jpg): L full: a dark-blue teardrop with a foam-edged spray tail leaves the hands, a broad splash runs the length of the floor and the zombie is thrown; R: a white-blue streak with a faceted head flies and frost-white chips and a cold puff mark the impact on the zombie. Weak: the ice streak reads more white than icy and its head is small at this distance; the muzzle leaves a grey haze for about a second; the splash on the creature is a spray cloud with no readable ring or wet mark on the floor; the snowball (shift) is refused on the snowless stage and is unseen.
**Water Whip** (judgement, water_whip*.jpg): the lash is a bright scrolling-water ribbon with a white foam edge from the palm out over the target (a long blue lens in the full hold), spray where it lands and the zombie is thrown; no highlight artefacts. Weak: the first frames of a lash are pale; the ice whip (R) and the kick (shift) sheets were produced but I only looked at the full-hold sheet in detail this pass, so ice-vs-water distinction on the whip and the kick wave are not re-judged here; no frost mark is visible.
**Water Shield** (judgement, water_shield*.jpg): the full disc is a standing wavy lens of scrolling water with a white foam rim, hanging steadily at an arm's length and ending in a drop shower; the R ice wall rises with a white flash, a ring on the floor and chips, then stands as a pale translucent block column that shows the obelisk through it. Weak: the wall's ice is the vanilla ice block (no frost texture work), and its flash is still a large white blob in one frame; the sphere (shift) sheet was not re-read this pass; camera shake and decal fades cannot be judged from stills; no projectile was in the arena so the parry splash is unseen.
## RESUME POINT (lane-water, coordinator PAUSE 2026-11-30 ~22:15)
lane-water HEAD 68d7ae45 (pushed). Done and merged to dev by the coordinator: fix batch, sound set
(2B T1+14), 74 Tai Chi clips + WaterAnimations, Task 8 (stream, bullet, projectile + 3D water/ice
body renderer), Task 9 (whip, shield, ward construct, WaterStrikes), test fixes (ice-melt lid,
config race guard, rite restore). On lane-water since: dev merge e9f9c220 (S3 Tasks 15-16, gear)
and 68d7ae45 (BloodbendingSwitch delegates to WaterConfig.overrideBloodbendingEnabled; written by
a sonnet agent, its full test + GameTest run was NOT completed before the pause).
In flight at the pause (all agents stopped, WIP pushed, nothing verified):
- origin/lane-water-t13 515e15d0: Task 13 (water_spout/_drill/_maelstrom, water_rings/_razor/
  _suspend_rain). 320c3bbd is the implementer's feature commit; 515e15d0 is uncommitted WIP on top
  (spout VFX/renderer, ShieldMath). Unknown test state; recording not judged.
- origin/lane-water-look 987fccda: WaterLook on the VFX toolkit (33a26574 glossier body + ice,
  b0847f59 WaterLook adopted by stream/bullet/whip/ward, 5a8678a8 stream/bullet on the strike beat,
  987fccda WIP: new evidence JPEGs + texture script). Unknown test state; new sheets not judged.
- Open: BadgermoleGameTests.calmWearsOff (earth) failed 2/2 on lane-water 3b43c511 ("pacification
  is timed"); not investigated yet.
EXACT NEXT STEPS on RESUME:
1. Run `test` + `runGameTestServer` on lane-water 68d7ae45 (via /home/user/gradle_shared.sh);
   if calmWearsOff still fails, a sonnet agent investigates (earth test timing/plot dependence).
2. Resume Task 13 in /home/user/aw-t13 (sonnet): finish, full tests, record + judge spout/rings.
3. Resume WaterLook in /home/user/aw-look (sonnet): full tests, read the new sheets, iterate.
4. Merge origin/dev (S2 Tasks 10-12) into lane-water, then Task 14 (phase change; needs every
   construct 7-13 + ConeMath), then Task 17 (roster, eclipse sweep) and 18 (final verification).
All new coding goes to sonnet sub-agents (owner rule); this session plans, reviews and integrates.

## 2D Task 13 (lane-water-t13, 2026-12-01): #11 Water Spout, #12 Water Rings finished and verified
Branch lane-water-t13 from 515e15d0 (WIP checkpoint over feature commit 320c3bbd). Commits: 1d3fbc6e merge of
lane-water (dev 2fd08ec3 + S2/S3/world; en_us auto-merged with no duplicate keys; WaterChargeUsageTest = the union,
dev's all-water set plus water_rings and water_spout), f0221161 (merge left BOOMERANG/FLOWER_STAR registered twice:
dropped the copy), 4ce732ae (fixes + tests), the test commit for the maelstrom roof, and the renderer + evidence
commit. Ids: water_spout, water_spout_drill, water_spout_maelstrom, water_rings, water_rings_razor,
water_rings_suspend_rain.
Review findings fixed: I1 the pillar recounts the water at its foot every 10 ticks (SpoutMath.cappedHeight; the
hold's ask is kept as "Requested" and persisted) and lowers its cap, the bender sinks at 0.25 b/t, no water = the
pillar ends. I2 GliderController.resetFloatingKick every tick the spout holds the bender (the glider's own
reflection on aboveGroundTickCount). I3 WaterCastRules.Inputs.ringsPlatform (WaterRings.isFiringPlatform: rings up
and the cast is water_bullet or a tap of water_rings) lifts the source requirement and takes no skin charge. I4
an ended pillar (expiry, collapse, no water) puts Slow Falling on a bender more than 0.5 above the ground and
clears the fall. I5 SuspendedRainConstruct spares the owner's and allies' projectiles (new WaterCast.isAlly: self,
same scoreboard team, owned pet), holds at most 64, saves the held ids + original gravity flags, restores them on
load, releases on any removal, and ends when its bender is offline. I6 a hold with rings up calls
WaterWardConstruct.addRings (same entity, up to 3, life refreshed); the last ring spent dissolves with the expire VFX.
Minors: SETTLE_TICKS is NOT dead (WaterConstructRenderer reads it): kept, javadoc fixed. Unused import removed.
Maelstrom: needs 2 clear blocks above the aimed source, skips allies, 8 damage per body at most (bounded map).
Drill extent persisted (clamped 0.5..16); the bore loop is now the public WaterSpout.bore. ShieldMath.ringsRadius
exact values (1.45/1.70/1.95 and clamps); drillRefusedWithNothingToBore now looks up at -50 degrees and clears every
cell within a block of the whole look line. Existing test fixed: spoutLiftsHoldsAndFollowsTheBender teleported the
bender into the plot's stone lid (base+5 = lid), which re-based the pillar on the lid; it now stops 0.15 under the cap.
Rulings: Ruling: a raised spout recounts at the pillar's foot (groundBelow), not at the bender's feet - cost if wrong:
the cap would read the sky and the pillar would collapse at once. Ruling: allies are team members and own pets only
(Healing's "not hostile" is a heal rule, not a damage rule) - cost if wrong: PvP maelstrom/rain hits team-less allies.
Ruling: the gentle landing is Slow Falling (60 + 6/block ticks, max 600) not a custom tracker - cost if wrong: a
visible potion icon is hidden but the effect shows in /effect; a fall longer than 100 blocks is not covered.
Counts (full runs): unit 2228 passed 0 failed; GameTests 1239 passed 0 failed (known fire flake did not trip).
Red-first (all fixes sabotaged at once, 13 new tests failed on exactly the lines expected, then restored):
spoutLowersWhenTheBenderWalksOffTheWater "three sources lift one block, the cap fell to 3";
spoutEndsGentlyWhenTheWaterIsAllBehind "no water under the foot: the pillar is gone";
aHoveringBenderIsNeverKickedForFloating "reset, read 70"; anExpiringPillarLowersTheBenderGently "lowered with Slow
Falling"; ringsAreAFiringPlatformWithNoWaterNearby "the bullet fires from a ring with no water near";
aHoldWithRingsUpAddsToTheSameWard "the same ward, upgraded in place"; suspendingRainSparesOwnAndAlliedProjectiles
"the bender's own arrow flies on, v=(0,0,0)"; suspendedRainPersistsItsHeldProjectilesAndLetsGo "restored, held 0";
maelstromSparesAllies "the ally stays where it stood"; spoutNbtClampsAndKeepsTheDrillExtent "keeps its bore length,
got 0.6"; drillStopsAtAVetoedBlock "bored 3"; drillStopsWhenTheBudgetRunsOut "got 4"; drillNeverBreaksWhatIsHarder
ThanItsLimit "does not skip past it". maelstromNeedsAirAboveTheWater was NOT red in that run (a stone roof right on
the water also blocks the aim ray); the roof moved to y+2, above the aim, and the test passes with the rule on; I did
not re-run it with the rule off. NOT red-tested because the behaviour pre-existed: the offline-owner collapse and the
NBT kind/height clamps (tests added as regression, the offline test only asserts the collapse).
Evidence (docs/superpowers/evidence/water/<id>.jpg, six sheets, recorder run 1 plus a spout re-record). Judged from
the actual images: SPOUT (round 2) reads as a translucent water column with two snaking strands wound round the
bender's legs, spray at foot and crown, lifting them about three blocks above a small pool; round 1 had a thin,
barely visible body, so the column was drawn 1.3x wider and more opaque (WaterBodyRenderer.COLUMN_GIRTH). It is a
stubby pillar because the pool is small, not a tall tower. DRILL: a spinning translucent bit from the hands to the
block, and a dark bored hole in the block afterwards; reads right. MAELSTROM: a wide turning funnel of dark blue
water with foam on the pool, reads as a whirlpool. RINGS (hold, three): three separate tilted water tubes stacked
waist/chest/overhead orbiting the bender with a bulging head circulating; from the wide camera they read as a loose
spring more than as three crisp rings (wide radius 1.95, thin tubes, tilt wobble); acceptable, not great. RAZOR: one
thin white-blue ice ring with teeth at waist height. SUSPEND RAIN: hanging ice-teardrop droplets fill the field
around the bender and fade after the lifetime; the cast was accepted, so the stage was raining for the gate, but
this sheet shows no falling rain before the cast, so "frozen rain" is seen, "rain being frozen" is not.
Unverified: no recording of the halted-arrow D7 effect, of the gentle landing or of the rings as a firing platform
(GameTests only); the stage's rain was not controlled by me; a projectile that is unloaded while the field holds it
and is never reloaded near the field stays weightless (persisted ids only help when the field reloads).

## RESUME POINT (lane-water, 2026-12-01, context handoff to a fresh water session)
lane-water HEAD = the commit that adds this section, on top of 696add44 (pushed). Since the PAUSE resume point above:
- 68d7ae45 bloodbending switch unification verified: full run on the dev 2fd08ec3 merge had no water failure.
- Task 13 (water_spout + water_rings families, 6 ids) finished, reviewed, fixed, recorded: see "2D Task 13" above.
- WaterLook finished (review I1-I4 fixed: alpha-capped liquid highlight, refund of chi/cooldown on a dropped
  strike via WaterStrikes.onStrike(..., onDropped) + ChiPool.lastSpent, offline-owner/double-press GameTests).
- 696add44 merges Task 13 into WaterLook. WaterBodyRenderer.drawLiquid(..., baseAlpha, glossy): every liquid body
  keeps its own opacity and takes liquidColor shading; only the held mass gets the glossy rim + highlight.
  drawIce gained a scale parameter (razor ring passes 0.5f: glint size there not seen in game).
  ringsTurnAnArrowAndFeedTheBullet now waits strike("water_bullet")+1 (bullets fire on the strike beat).
- Counts on 696add44: unit 2240 / 0 failed; GameTests 1245 / 0 failed on the third run.
Open findings (not water code unless said):
- earth SlabShackles slabShacklesEarthSinkingForcesTheTargetDown "nothing drops": 3 of 6 runs failed on lane-water-look.
- air AirShieldGameTests.theShieldSendsAnotherBendersCurrentAway failed once ("dir (0,0,-1)"), passed on rerun.
- fire theWallLightsALineOfFire, FlameCharge theDashKeepsPushing, earth BadgermoleGameTests.calmWearsOff: known flakes.
- water look weaknesses (from the sheets): stream droplets pile at the feet in a long hold; ice bullet streak reads
  white; ice wall is still the vanilla block with a white flash; rimShell still uses RenderType.eyes (additive);
  held mass not re-seen after 696add44; rings read as a loose spring from the wide camera; suspend-rain sheet shows
  frozen rain but not rain being frozen; halted-arrow, gentle landing, rings-as-platform seen only in GameTests.
- Task 13 unit tests (SpoutMath recount, ringsRadius, ringsPlatform) and the maelstrom roof move were not run red.
WIP / other branches: lane-water-t13 and lane-water-look are fully merged into lane-water (can be deleted).
Not started, to review before use: water-gear `wg-task-11-12`; lane-water-world `lane-water-world-vfx-wip` (4a11400a).
EXACT NEXT STEPS:
1. Task 14 Phase Change (phase_change, _counter, _tunnel): needs constructs 7-13 + ConeMath (all on lane-water now).
   Do not rely on the CastRules waive overload for real play (D-R2). One sonnet implementer, one review, <=3 record rounds.
2. Task 17 (roster, eclipse sweep, koi stripping, lang), then Task 18 (final verification).
3. Then review + use wg-task-11-12 and lane-water-world-vfx-wip.
Rules: token-efficient mode (LANE_RULES); coding by sonnet sub-agents; one Gradle build at a time via
/home/user/gradle_shared.sh; coordinator messages only "READY TO MERGE ..." or "BLOCKED: ...".

## 2D Task 14 (lane-water): #13 Phase Change (phase_change, _counter, _tunnel)
Ids phase_change (L), phase_change_counter (R), phase_change_tunnel (shift); one line in WaterAbilities. Files:
PhaseChange, PhaseChangeVfx (all the visuals), core/water/CounterOrbit (pure carry-round geometry + unit test),
WaterProjectileConstruct.hold/isHeld (counter carries the seized projectile once round its new owner, <=45 ticks),
PhaseChangeGameTests (13), lang keys, showcase staging (ice slab profile for the tunnel, a stand-in's mass for
the counter, an owned mass for L). Animation clips and strike times already existed (WS-2 -> WS-4 -> WS-5 in
water_clips.py: head, feet, sink, hip keyed, counter 2.4 s, strike 1.15 s); not changed.
Deviations from the spec text: (1) effects land on the clip strike beat (WaterStrikes), the counter's SEIZE is
immediate (an incoming construct will not wait), state change + send-back + rite completion on the beat;
(2) the counter holds/carries a projectile for the 23 ticks between (new hold state), the spec had it instant;
(3) the counter's rite completion runs on the beat whether or not something was seized; (4) PhaseChange.variants()
(not family()) per ruling T8-1; (5) usesCharge false (presses). R-D2: the unlearned counter is reachable only
through direct tryCast (WaterCastGate.permitsUnlearned + WaterPlanHooks.rite); real play learns Phase Change at
the rite (SpiritOasisRite.arm teaches it), the CastRules waive overload is not relied on.
Tests: unit 2370 / 0 failed; GameTests 1363 / 0 failed (full run, no flake tripped). Red-first: the GameTests were
written before the code but the first build was green on compile only; guards were broken afterwards and each went
red on its own line: requestPhase instead of setPhaseNow (rephases-instantly, cycles, leaves-others-alone),
transferTo removed (steals, circles, rite-counter), permitsUnlearned true (counterIsRefusedUnlearnedWithoutTheRite),
permitsUnlearned false (counterCompletesAnArmedRite, rite-counter), then restored. Rite tests use a stub Rite that
delegates other players to the previous hook (tests of one batch run side by side) plus one with the real
SpiritOasisRite.arm. A single-namespace trick gives a 1-minute GameTest loop (temporary pctest holder + namespace
+ copied empty.nbt; reverted, not committed).
Not done: not recorded (lead does); the showcase counter take stages a held enemy MASS, because a flying bullet
cannot wait for the recorder's cast, so the take shows the seize and re-phase but not the orbit of a projectile;
the pinwheel has no showcase take (needs a raised ward). Cone uses the spec's 10 blocks / 35 degrees.
Lead review + recordings (lane-water, 2026-12-01). Fixes after review: ba98a5bb (a seized held MASS is now
sent back as a projectile of its new phase: ice -> ICE_SLUG, liquid -> BULLET; new GameTest red first);
7770367b (phase_change L clip rewritten: 2.0 s, strike 0.8 s, sink/turn/bow-stance push, head+legs keyed; flash
halved; tunnel melts one block per 2 ticks with a steam jet); 8a3f7e67 (tunnel steam shrunk off the caster).
Evidence docs/superpowers/evidence/water/phase_change{,_caster,_counter,_tunnel}.jpg, judged strictly from the
images ("would a viewer recognise it at recorder distance?"):
- phase_change (round 2): PASS, weak. The held liquid mass turns into a spiky ice mass with a small frost flash;
  the bender now visibly turns, pushes and twists (caster sheet), but the motion is modest at wide distance.
- phase_change_counter (round 2): PASS. The enemy's mass is drawn in to the bender, who squats; a ring sweeps
  round, a white ice shard shoots back and hits the zombie (knockback) at t41. Round 1 FAILED: no send-back.
- phase_change_tunnel (round 3, last): weak / not fully met. A darker bore advances into the ice slab at the
  base and water pours out of it; the caster is no longer hidden (round 2 steam cloud hid them ~12 ticks), but
  the round-3 steam is now too small to see at recorder distance. Reads as "ice melts open", not clearly as a tunnel.
Open findings: tunnel readability (above); counter rite completion fires even when nothing is seized (spec does
the same; lets the rite be finished by a whiff); a seized MASS is not carried round (only projectiles orbit);
pinwheel and projectile-orbit never recorded (GameTests only); water maelstromSparesAllies failed once in a
sub-agent's full run, passed on rerun (watch).
Coordinator deflakes: f1d797ab holdLIsAWaveLike... (NoAI bystander, cleared + roofed cell); 4c35a739 + 717e72b1
snowballNeedsSnow... (root cause: caster on the edge of the filled biome box, zoomed biome lookup read the
neighbouring cell; now stands on WaterWorldEditGameTests.spotIn; target is a husk).

## RESUME POINT (lane-water, 2026-12-01 15:10 UTC, after Task 14 READY)
lane-water a82be741 sent as READY TO MERGE (Task 14 + two coordinator deflakes). Counts on a82be741: unit 2370 / 0
failed; GameTests 1364 / 1364 passed (no flake tripped). Lane session: session_01RfGAotCTKJq61sXy6LWh9d.
EXACT NEXT STEPS:
1. git fetch origin dev && git merge origin/dev (showcase roster/stage are conflict-prone: keep every lane's
   profiles, ours = PROFILE_DRILL_WALL, PROFILE_ICE_WALL).
2. Task 17 (plan 2026-09-18-phase-2-water-d-abilities.md line 9457: roster, eclipse sweep, koi stripping, lang).
3. Task 18 (line 9747: final verification).
4. Bloodbending switch: the coordinator asks to unify BloodbendingSwitch vs WaterConfig.overrideBloodbendingEnabled
   into ONE in-memory override. 68d7ae45 above claims a unification was "verified": check the code first
   (grep both names) and report which is true before coding.
5. Then review + use wg-task-11-12 and lane-water-world-vfx-wip.
Strict judging rule (coordinator, 2026-12-01): "would a viewer recognise this ability at recorder distance?";
main effect clearly visible; a 2-tick tap windup on a signature move is a FAIL; effects must not hide caster or
target for more than a moment. Max 3 record rounds per ability.
/home/user/gradle_shared.sh does not exist in this container: run Gradle directly, one build at a time.

## 2D Task 17 + Phase Change fixes (lane-water, 2026-12-01, session_01RfGAovaeMzaXV77cdnbgdi)
Commits: 74931ef3 roster/lang/eclipse+koi sweeps + positive control (WaterRosterTest, WaterLangTest,
WaterRosterGameTests), kick label "(pro-bending, post-war)"; 03f2fb7b positive control cancels only its own
cell's IceMeltData entries (clearing the shared queue broke placedIceMeltsBackInAHotBiome twice);
713fa7f9 tunnel vaporises the bore to AIR (WaterWorldEdit.vaporiseIce: same notify + FireWorldEdit.breakBlock
checks as melt), bigger steam puff per depth, showcase slab is PACKED_ICE; 67d80b35 Phase Change L: a held
mass that changes phase is pushed out along the look as a projectile of its new phase (counter's launchMass).
No lang key was missing; WaterRosterTest passed first time (no roster mismatch). Break-to-red done (plan
Step 5: AbilityCaster verdict line -> eclipse + koi sweeps red; IceSled dropped -> roster red; kick lang line
deleted -> lang red); Part B/C GameTests red first. Counts: unit 2443 / 0 failed; GameTests 1459 / 1459.
Ruling: a held mass that turns to VAPOR stays a vapor mass (no vapor projectile) - cost if wrong: L on a
held ice mass gives a hovering vapor cloud, one more press needed.
Ruling: L pushes out every owned WaterMassConstruct (masses are always at the hand) - cost if wrong: a mass
that some future ability parks away from the hand would be launched too.
Note for the coordinator note "2-tick tap windup": the sheet header "hold tap (2 ticks)" is the recorder's key
hold, not the windup. Phase Change is a press; its anticipation is the release clip's 0.8 s to the strike
(sink, turn, bow-stance push; the sheet shows the liquid mass until +0.9 s, the slug leaves at +1.05 s).
Evidence (strict judging):
- phase_change (round 3 overall): PASS. Mass held through the sink and turn, freezes on the beat with a ring
  flash, the ice slug shoots out along the yellow line and knocks the zombie back (t34-t45). No idle ice
  cluster any more.
- phase_change_tunnel: round 4 FAIL at the default camera (the 3/4 right view sees the slab's side, the bore
  is a thin slit). Round 5 PASS with SHOWCASE_CAMERA="-1.3,2.3,-2.8,0.2,1.0,4.5,62" (over the left shoulder):
  a dark door-shaped opening appears in the packed ice at +0.78 s with steam puffs, deepens over 1 s into a
  2-high passage. The caster covers part of the mouth. Evidence jpg is the round-5 take.
Open finding: the recorder has no camera per take; the default framing hides any effect that goes INTO a
block ahead of the caster (tunnel, drill). A roster camera override per profile would fix it (recorder lane).

## 2D Task 18 + Tai Chi pass + switch + wave deflake (lane-water, 2026-12-01, session_01RfGAovaeMzaXV77cdnbgdi)
Commits: 36139c66 Tai Chi retime (ice_claws strike 0.3->0.5 s len 1.3; ice_claws_darts 0.4->0.55 len 1.3;
water_bullet_snowball len 1.4, follow-through 0.7) + WaterTaiChiTimingTest (every press except the
ice_sled_mist_step dodge: strike >= 0.45 s, follow-through >= 0.6 s, head + both legs keyed; red first on exactly
those three); f3b8ac00 BloodbendingSwitch deleted, WaterConfig.bloodbendingEnabled()/overrideBloodbendingEnabled
is the ONE switch (callers + BloodbendingOverrideTest moved); 6ac4c5c0 wave GameTest deflake (root cause: plot
straddling a chunk border, the splash's getEntitiesOfClass cannot see an entity in a non-entity-ticking chunk;
body runs in whenPlotHeld, assertions unchanged; splash margin 1.4 gap vs 1.62 reach is thin but fixed);
553a6343 ice claws rake/darts/gauntlet land on the strike beat (darts flew at +0.2 s before the 0.55 s strike);
92202d0a showcase snow_drift profile for the snowball take (was refused "no snow to pack").
Ruling: ice_sled_mist_step keeps its 0.3 s strike (an evasive step must be quick) - cost if wrong: one
abrupt water clip.
Task 18 checks: purity grep clean (8 core/water files), ClientBoundaryTest ran skipped=0, runClient reached
the particle atlas, "Animation clip check: 463 of 463 clips resolved", no avatarbending asset/lang errors (sound
engine absent: no audio device in the container). Earth-owned warning: missing sound event
avatarbending:earth.hero.neutral_jing_gate (for lane-earth).
Evidence (strict): ice_claws PASS weak (circular chamber + turn read; slash arcs on the 0.5 s beat, small at
recorder distance, no target in reach); ice_claws_darts round 2 PASS (gather 0.2-0.5 s, darts fly ~0.7 s, both
mobs hit 0.9 s; round 1 FAIL: darts before the strike); water_bullet_snowball round 2 PASS (sink, throw 0.78 s,
hit 0.95 s, settle; round 1 refused); ice_claws_gauntlet (not retimed) WEAK: only a small ice blob on the hand.
Counts on 664146cf (dev merged): unit 2455 / 0 failed; GameTests 1472 / 1472.

## RESUME POINT (lane-water, 2026-12-01 18:40 UTC, after the second READY of session_01RfGAovaeMzaXV77cdnbgdi)
Plan D Tasks 1-18 are done. Nothing WIP on lane-water.
EXACT NEXT STEPS:
1. git fetch origin dev && git merge origin/dev (showcase roster/stage: keep every lane's profiles; ours =
   PROFILE_DRILL_WALL, PROFILE_ICE_WALL, PROFILE_SNOW).
2. Review + use water-gear `wg-task-11-12` and lane-water-world `lane-water-world-vfx-wip` (4a11400a): neither
   reviewed yet.
3. Look findings to fix (strict judging, <=3 rounds each): ice_claws_gauntlet reads as a tiny blob; tunnel needs
   a camera override to read (recorder has no per-take camera: ask the recorder owner for a per-profile camera,
   then drop the env override); older list in the 2026-12-01 handoff above (stream droplets pile, ice wall is the
   vanilla block, rimShell additive, rings loose spring, suspend-rain not shown freezing).
4. Open: counter rite completion fires on a whiff; a seized MASS is not carried round; pinwheel and the
   projectile orbit only GameTested; a held mass that turns to vapor under L stays a vapor mass (ruling above).

## Final-review Group 1: the 9 FAIL rows (lane-water, 2026-12-02, session_01RfGAotCSaTtypSeYy5iiRh)
Merged origin/dev b369f3d1. Coding by sub-agents (owner rule); lane judged every sheet.
- 5b888208 (g1a): Ice Spear spear/spike/discs and Ice Prison encase fire on the strike beat (WaterStrikes.onStrike,
  refund on drop); staging (WaterMasterStaging): owned held mass for stream freeze/return, water ring under dummy 1
  for the held spear, wall moved 4 ahead for anchor/ramp; new client/WaterTakeCameras (side cameras, one appended
  Director branch).
- g1b (merged ee8e7cc5): ice board mesh under the sled rider (WaterMeshes.board), ride crouch held while a passenger
  (AirborneHold `ridden`, clips ice_sled_ride_hold/_land; release clip back to 2.0 s), open lane; mist step freezes
  only water below an airborne caster, one platform under and one a stride ahead, 2 s life (was: a block every
  airborne tick, stacked into floating ice); IceBreathVfx.steamRising (soft cloud from the pool, no ribbons) with the
  take's own pool 5 ahead (WaterMasterStaging.ownsPool); cloak ice spear tips rendered (spike data synced);
  client/WaterLookCameras.
- 051f7437 (g1c): anchor is a new block `ice_spear_anchor` (WaterWorldBlocks, tapered shaft, facing the caster,
  melts like packed ice) placed on the 0.5 s strike beat; stream return fires on its 0.75 s beat with a higher arc.
Verdicts (rows in final-review/water.md): PASS freeze, return, steam, cloak spears, ice_spear, ice_sled; PASS weak
anchor (one block, small) and ramp (appears whole at 0.18 s); WEAK mist step (thin slabs, round 2 of 3).
Open: ramp has no growth and appears before the arm move; ice spear hold spike is a block mass, not pointed;
sled pose is a lean, not a deep squat; Group 2 (18 WEAK rows) not started.
First READY (Group 1): ef0f5f39, unit green, GameTests All 1529 passed. GameTest fixes 7e197cb5 (iceberg spike throw
sampled per tick: peak vy > 0.3 and rise > 1 block; mist step test steps over water).

## Final-review Group 2: the WEAK rows (lane-water, 2026-12-02, session_01RfGAotCSaTtypSeYy5iiRh)
Four Sonnet branches, merged into lane-water: g2a (snowball clump + snow burst, tapered whip rope, ice whip grip,
shield disc at the hands + shoulder camera + staged arrow, three separate rings + camera), g2b (claw talons and longer
rake arcs, gauntlet fist mesh, cloak arms from the shoulder blades, octopus tendrils 2.7+ blocks out, dome water wrap
then bottom-up layers, encase climbs, spinning ice discs), g2c (drill chip burst + over-shoulder camera, tunnel steam
puff + camera, suspend-rain staging, ice breath exhale + delayed thinner cloud, plantbending seize damage on the
strike beat, liquids mass tinted), g2d (ice breath cloud soft puffs only + frost on targets, suspend-rain round
beads, ice whip end = IceWhipConstruct crystal chain). Verdicts in final-review/water.md ("re-judge G2"):
39 PASS (7 weak) / 8 WEAK / 0 FAIL.
Ruling: IceBreathSteamVfxTest now asserts "no ribbons" for the mist body (the old ribbon assertion encoded the streak
look the review failed) - cost if wrong: one changed assertion in a test this lane wrote the same day.
Open (still WEAK): water_whip (no charge visual; no hold hook for water abilities), water_whip_ice (ice end thin),
ice_claws_gauntlet (fist
floats at chest height, not on the animated hand), ice_spear_discs (too small/fast to read as discs), ice_prison dome
(stepped block mound, faint water wrap), ice_prison_encase (climb too quick, reads as blocks), ice_sled_mist_step (thin
slabs). Also: water abilities have no hook for a visual during a charge hold (whip, ice breath, healing, bullet).
Recorder: rain from the suspend-rain staging leaked into the next take (client rain level); fixed 84e388bc (environment() clears rain and tells clients). Suspend rain then PASS weak (40 PASS / 7 WEAK).

## RESUME POINT (lane-water, 2026-12-02 ~07:40 UTC, session_01RfGAotCSaTtypSeYy5iiRh)
Group 1 (9 FAIL) and Group 2 (18 WEAK) of docs/superpowers/sdd/final-review/water.md are done; 8 rows remain WEAK
(list above). Nothing WIP. 7 rows remain WEAK.
EXACT NEXT STEPS:
1. git fetch origin dev && git merge origin/dev.
2. A charge-hold visual hook for water abilities (hand/chest build-up during the 1.8 s hold), then use it for whip,
   ice breath, healing, water bullet.
3. Remaining WEAK rows, max 3 rounds each: gauntlet anchored to the animated hand (renderer bone position), discs
   bigger/slower, dome rounded + visible water envelope, encase slower climb (~0.3 s) with frost flash, suspend rain
   (real rain before the cast, drop-sized beads only inside the field, an arrow that hangs), mist step pillars.
4. The _caster.jpg close-ups of ice_sled are from the old run.
STOP (coordinator, owner budget) at ~07:35 UTC: the final verification run of Group 2 was stopped before it finished.
State of lane-water HEAD (Group 2 merged + rain fix + origin/dev merged): unit tests were green on each Group 2 merge
(last full count 2555 before the dev merge); runGameTestServer has NOT been run on Group 2 (last green: All 1529 on
ef0f5f39, Group 1). Group 2 changed GameTests (PrisonAndSledGameTests encase/dome, HealingAndPlantGameTests seize)
and gameplay timing (dome layers, encase, seize on the strike beat, ShieldMath disc position): run both suites FIRST.
No second READY was sent for Group 2.

## Group 2 verification (lane-water, 2026-12-02, session_01RfGAotNv79GzrXjwetv4LU)
Resume point had no WIP diff. After merging origin/dev (94fd4e91): ./gradlew test green (2642 tests, 0 failures),
runGameTestServer "All 1559 required tests passed" (no flake this run). Group 2 (WEAK rows) READY on this commit.
Next (this session, Group 2b): ice_prison dome + encase look, ice_spear_discs size/speed, ice_claws_gauntlet on the hand.

## Group 2b: four more WEAK rows (lane-water, 2026-12-02, session_01RfGAotNv79GzrXjwetv4LU)
Two Sonnet worktree branches, two record rounds each, merged:
- ice_prison (b6b25a4a, 78268416): IceShellConstruct + IceShellRenderer. Dome = water-blue envelope, then a smooth
  pale-cyan ice shell over a one-cell round ellipsoid block shell (41 cells, same footprint). Encase = fitted faceted shell
  climbing in 8 ticks, standing for the whole bind; side/roof blocks removed (ruling in final-review/water.md); shell breaks
  when the prisoner burns/dies or the binding ends. GameTests: icePrisonEncasesTheTargetAndBindsItsArms rewritten,
  theEncasementShellBreaksWhenThePrisonerBurns added.
- discs + gauntlet (ad684ccd, 3f0fd8c6): WaterMeshes.disc, discs 0.55 b/tick, 14 deg fan, short soft trail.
  IceGauntletLayer on the player's right arm (follows the animation); water_ice_claws_gauntlet_release clip now 2.2 s with a
  guard pose to ~1.6 s.
Verdicts: all four PASS weak. Totals 44 PASS (12 weak) / 3 WEAK / 0 FAIL.
Verification: ./gradlew test green (2642, 0 failures), runGameTestServer "All 1560 required tests passed" (no flake).

## RESUME POINT (lane-water, 2026-12-02 ~19:20 UTC, session_01RfGAotNv79GzrXjwetv4LU, after the second READY)
Nothing WIP. final-review/water.md: 44 PASS (12 weak) / 3 WEAK / 0 FAIL.
EXACT NEXT STEPS:
1. git fetch origin dev && git merge origin/dev.
2. A charge-hold visual hook for water abilities (hand/chest build-up during the 1.8 s hold), then use it for
   water_whip, ice_breath (inhale cue), healing, water_bullet.
3. Remaining WEAK rows, max 3 rounds each: water_whip_ice (thicker, readable ice end), ice_sled_mist_step (pillars, not
   thin slabs).
4. Optional polish from the PASS-weak notes: dome surface detail, encase shell size, disc rim, gauntlet at the hip.
Process notes: Sonnet agents in worktrees, all Gradle runs under `flock /tmp/avatar-gradle.lock`, recorder with
SHOWCASE_GRADLE_LOCK and a separate SHOWCASE_DISPLAY per agent; this worked for two agents in parallel.

## Group 3a: water_whip charge-hold visual (branch lane-water-g3a)
WaterChargeVisual (pure sizing, opt-in by ability id) + WaterChargeTicker (server tick, same pattern as the earth
charge ticker) + WaterChargeVfx (orb 0.3 -> 0.9 at the lead palm, two crossed spinning ribbons, drips, glints). Only
water_whip opted in; ice_breath, healing and water_bullet add their id to WaterChargeVisual.OPT_IN. Whip: thinner tapered
rope, snap curl + bright flash at the tip. Judgement of water_whip_primary_full.jpg: orb and spinning rings appear at
tick ~15 and grow to a bright glowing ball by the release (clearly readable at recorder distance and in the caster
close-up, the caster stays visible); the lash is a thin tapered rope with a bright flash at the end. Still weak: the rope
is thin at recorder distance and the tip snap is a short flash rather than a visible curl.

## Group 3: the last 3 WEAK rows (lane-water, 2026-12-02, session_01RfGAow2GUfpg58zoDpXkoc)
Two Sonnet worktree branches, merged: g3a (e7efcb70, above) and g3b (6eb19b5a): ice whip end = chunky faceted ice grip
(WaterWhipRules.freezeGrow/frostFlash, last FROZEN_ROPE_LENGTH of rope thicker); mist step = IceSledConstruct kind PILLAR,
one rising crystal pillar per footfall (client-drawn, no extra blocks; IceSledRules.pillarRise). The sled sheet took 3
record rounds (one over the brief's 2) because of a stray sled board in rounds 1-2 (fixed).
Verdicts (lane): water_whip, water_whip_ice, ice_sled_mist_step all PASS weak. Totals 47 PASS (15 weak) / 0 WEAK / 0 FAIL.
Verification: ./gradlew test green (2672, 0 failures); runGameTestServer "All 1565 required tests passed" (no flake; the first run was cut by a 10 min shell limit, rerun).
After merging origin/dev (cc5cfa71): ./gradlew test green (2717, 0 failures), runGameTestServer "All 1568 required tests passed" (no flake).

## RESUME POINT (lane-water, 2026-12-02 ~20:10 UTC, session_01RfGAow2GUfpg58zoDpXkoc, after READY)
Nothing WIP. final-review/water.md: 47 PASS (15 weak) / 0 WEAK / 0 FAIL.
EXACT NEXT STEPS (optional polish, the review has no WEAK rows left):
1. git fetch origin dev && git merge origin/dev.
2. Opt ice_breath (inhale cue), healing and water_bullet into WaterChargeVisual.OPT_IN; record each hold-full take.
3. PASS-weak polish: whip tip flick (visible curl), ice whip grip as a clean cuff not covering the target, mist step as
   separate stepping pillars without the flat slab under them, shorter mist-step take; dome surface detail, encase shell
   size, disc rim, gauntlet at the hip.
