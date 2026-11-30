# SDD ledger - plan: docs/superpowers/plans/2026-09-17-phase-1c-animation.md

BASE 5727180 on phase-1c-animation. Plans 1A and 1B merged to master.

## PARALLEL EXECUTION (user request, 2026-09-18)
Plans 1C, 1D and 1E now run concurrently in separate git worktrees:
  1C  C:/Users/alonl/OneDrive/Desktop/avatar_mod   branch phase-1c-animation
  1D  C:/Users/alonl/avatar_wt/phase-1d             branch phase-1d-fire-abilities
  1E  C:/Users/alonl/avatar_wt/phase-1e             branch phase-1e-fire-world
Each plan gets its own controller agent running the full SDD loop. The top-level session only
merges, in order 1C -> 1D -> 1E, resolving conflicts.

Ruling R28: ALL Gradle / Minecraft invocations across every worktree go through
  C:/Users/alonl/.avatar-tools/heavy.py, a machine-wide mkdir lock allowing one at a time.
  Why: 4.6 GB free of 16 GB; one Gradle build reserves up to 3 GB and a GameTest server more,
  so concurrent builds risk crashing the PC — which already shut down once today, plausibly for
  this reason. Agents parallelise the thinking and writing; builds queue. Cost if wrong:
  builds serialise, so wall-clock gains come from overlapping agent work, not from builds.

Ruling R29: Plan 1D does NOT wire animations. It implements abilities against the gameplay and
  VFX seams only; animation bindings for all 13 abilities are wired in a short follow-up after 1C
  merges. Why: 1C creates AnimationBinding, and building both at once would force 1D to code
  against an interface that does not exist on its branch yet. Cost if wrong: one small extra task.

Ruling R30: Planning phases 2-4 (water, earth, air) waits until Plan 1D's foundation refactor
  lands. Why: 1D's amendments replace the effect dispatch with a codec registry and add four
  targeting primitives; plans written today would target interfaces about to change, and three
  large plans reworked is the expensive outcome. Cost if wrong: phases 2-4 start somewhat later.

## CONTROLLER SESSION 2 (1C controller, 2026-09-18) — resumes at: review of Tasks 1-2
Tasks 1-2 implemented (2c05887, 7046f15), not yet reviewed. Review package review-5727180..7046f15.diff.

### Preflight scan (Tasks 3-7 against current code, spec and amendments)
| Rows | Produces / consumes | Finding |
|---|---|---|
| T1->T3,T5,T6 | AnimationBinding.clipFor Optional<String> | consistent |
| T2->T3,T7 | BoneTrack.sample semantics (after-keyframe ease) mirrored by Python sample() | consistent in text; must also match playerAnimator's own interpolation -> P6 |
| T3->T4,T5 | Abilities.ANIMATIONS | plan Step 8 rewrites whole Abilities.java -> P3 (append-only) |
| T3->T7 | Pose record read by Python | Pose extended by P5 -> T7 must follow |
| T4->T5 | AnimDebugCommand created T4, deleted T5 | exists only for a GUI check we cannot do -> P7 |
| T5->T6 | ClientAnimationHandler.apply replaced by T6 | fine; local-prediction echo dedupe needed -> P13 |
| T5 vs current code | CUseAbilityPacket Step 5 body | written pre-1B: drops isFinite guard + abilityId ctx arg -> P9 |
| T5 vs current code | KeyBinds Step 7 "replace onClientTick" | would delete the R-wheel logic -> P10 |
| T5 vs rules | Net Step 6 uses 5-arg registerMessage (banned) | P8 |
| T5 vs rules | `git add -A` (banned) | specific paths, all tasks |
| T4 self | PlayerAnimSetup MOD-bus subscriber lacks value=Dist.CLIENT, contradicting its own Global Constraint | P11 |
| T3 self | "see the JSON files' header comments" - JSON has no comments | convention documented in Java javadoc (P6) |
| T3 vs spec | Fire spec: "Bow stance ... deep horse stance"; plan keys arms+torso only, no stance | P5 |
| T4/T5/T6 in-game steps | all need a human watching a GUI; forbidden | P7 |
| Amendments A,B | owned by no task | new Task 5B -> P14, P15 |
| Amendment C | owned by no task | Task 5 -> P12 |
| T7 vs honesty | 2D front view draws forward pitch as a sideways swing; mirrors Java only, never the JSON the game loads | P16 |

### Preflight rulings
Ruling P1: Task order 1,2,3,4,5,5B,6,7. 5B (fire leaves the fist on the strike beat, amendments A+B) is a controller-written brief task-5b-brief.md - the amendments are binding and no plan task owns them; Task 6's charge embers need 5B's hand anchor - cost if wrong: one task re-sequenced.
Ruling P2: All plan code is a draft to adapt to the CURRENT (post-1B) code, never pasted over it - the plan predates 1B - cost if wrong: none.
Ruling P3: Shared files (Abilities, Net, KeyBinds, CUseAbilityPacket, ClientVfxHandler, SPlayVfxPacket, ServerVfxEmitter, AvatarBending) get minimal append-style edits; every edit to a 1D-owned file (VfxSpec, SPlayVfxPacket, ClientVfxHandler, AbilityContext, Targeting) is ledgered under MERGE NOTES FOR 1D - merge safety rule - cost if wrong: none.
Ruling P5: Task 3 adds the stance the spec names: legs (plus whole-body lowering via the `body` bone if playerAnimator supports its translation) for bow stance in windup/release and a deep horse stance in the charge loop, plus off-hand chambering to the ribs during windup so windup end == release start on every channel. All plan-specified values and tests are kept. Accepted consequence: legs don't walk-animate while a clip/loop plays (spec 7.2.3 "committed moves root the player briefly"); the head is never keyed, so looking always works - spec is binding over plan content - cost if wrong: leg keys deleted, a few lines.
Ruling P6: Task 3 adds a JUnit drift test that loads the three JSON clips through playerAnimator's OWN parser (dev.kosmx.playerAnim.core.data.gson.*, if loadable without Minecraft) and compares its keyframes/interpolated values with FireFistsAnimation at many sample times; the implementer verifies X/Y negation, degrees->radians, easing-name parsing and which keyframe's easing governs a segment, by javap on the shipped jar. Fallback if the parser needs Minecraft: a temporary runClient hook doing the same comparison, logged, removed before commit - the sign convention is the plan's own "easy to get backwards" risk and nobody can watch the game - cost if wrong: one test file.
Ruling P7: No GUI steps. AnimDebugCommand is not created. Every "verify in game" becomes: (a) GameTests for server behaviour, (b) a PERMANENT client check that every clip named in Abilities.ANIMATIONS resolves in PlayerAnimationRegistry after resource load, logging at ERROR if not, (c) runClient log inspection with a temporary self-stopping hook (removed before commit). Visual feel is unverified and reported as such - CONTROLLER_RULES no-GUI - cost if wrong: visual bugs surface only when the user plays.
Ruling P8: Every new packet uses the 6-arg registerMessage with explicit NetworkDirection; decoders bounded (readUtf(128); enum ordinal validated) - CONTROLLER_RULES 4 - cost if wrong: none.
Ruling P9: CUseAbilityPacket is edited in place (keep the isFinite guard, clamp, and the abilityId ResourceLocation ctx arg); only a testable static fire entry point, the server-clock charge and the phase broadcast are added - cost if wrong: none.
Ruling P10: KeyBinds: add charge begin/cancel logic around the existing BEND branch; wheel logic untouched; MAX_CHARGE_TICKS moves to a pure core/ class used by both KeyBinds and the server - cost if wrong: none.
Ruling P11: Every client/anim class is Dist.CLIENT-registered, including PlayerAnimSetup's MOD-bus subscriber - the plan's own Global Constraint - cost if wrong: none.
Ruling P12 (amendment C): Server-authoritative charge in Task 5. BenderState gets a transient (not persisted, not synced) charge start {abilityId, serverTick}; CBeginChargePacket always re-stamps it (so an abandoned hold cannot leave a stale start for a later tap); CUseAbilityPacket IGNORES the client charge (wire field kept for 1D compatibility), computes charge = min(1, (now - start) / MAX_CHARGE_TICKS) via a pure JUnit-tested function, 0 when no start or the start names a different ability, and clears the start after every release attempt. Clock = MinecraftServer tick count. GameTests prove a cheat release (client charge 1.0, no begin) deals base damage and an honest 30-tick hold deals charged damage - cost if wrong: server/client tick drift makes charge slightly lower than the client's own count.
Ruling P13: RELEASE animation is triggered off SPlayVfxPacket (user direction: no second packet per cast) via one hook call in ClientVfxHandler.play, deduped so one cast = one release clip even if a cast emits several specs. SPlayAnimationPacket carries WINDUP and RECOVER, plus a server fallback RELEASE for a successful cast that emitted no VfxSpec (counted by a one-line note in ServerVfxEmitter.play), so no bystander is left stuck in a charge loop. The actor's client ignores its own echoed WINDUP when it already predicted it. The actor does NOT predict RELEASE (server confirms; spec 5.1 needs only zero-latency windup) - cost if wrong: the actor's punch lags one RTT.
Ruling P14 (amendment B): The CLIENT delays the release effect to the strike beat, not the server: on the cast packet the release clip starts and the VfxSpec plays N ticks later (N = the ability's registered strike time; Fire Fists 0.2 s = 4 ticks; counted on ClientTickEvent, never per frame). Damage stays instant on the server, so gameplay, GameTests and 1D's twelve abilities are untouched. Charge-loop effects are stoppable by construction: they live only inside the client charge state (begin on WINDUP; end on RELEASE/RECOVER/cancel/unload). General effect handles (start/update/stop) remain 1D's Amendment F - cost if wrong: flame appears 0.2 s after the damage tick.
Ruling P15 (amendment A): A pure primitive computes the fist's world position from player position, body yaw and the pose at the strike beat, using vanilla player-model geometry and the rotation order verified from playerAnimator's bytecode; the client substitutes it for the eye as the trail start when the caster is a loaded player. Right hand for Fire Fists; left-handed mirroring not handled (deferred minor) - cost if wrong: flame starts a few pixels off the rendered fist.
Ruling P16: Task 7's preview must be honest: it renders from the three JSON clips (the game's data) with playerAnimator's sign conversion, cross-checks them against the Python mirror of the Java constants over a dense time grid (fails loudly on drift), draws a 3D skeleton of the vanilla model (head, torso, both arms, both legs) with the verified rotation order in side AND front orthographic views, marks the 5B fist anchor, and labels itself a skeleton projection, not a game render. PNGs are committed; reviewers must view them - cost if wrong: none.
Ruling P17: Spec 7.2.3 "committed moves root the player briefly" (a movement mechanic) is NOT implemented in 1C - gameplay, not animation; left to the post-1D animation-wiring follow-up (R29) - cost if wrong: players can glide in horse stance.
Ruling P18: Charge-loop fist embers (Task 6) are a visual cue of charging, not new ability content - Fire Fists "can be charged for a larger burst" and amendment B asks for stoppable charge-loop effects - cost if wrong: delete one small client class.
Ruling P19: CCancelChargePacket (Task 6): when a hold is abandoned without release (screen opened mid-hold) the client recovers locally and tells the server, which clears the charge start and broadcasts RECOVER; otherwise bystanders stay stuck in the loop and the server keeps a stale start - cost if wrong: one extra small packet.

### MERGE NOTES FOR 1D (every edit 1C makes to a 1D-owned or shared engine file)
(appended as tasks land)

Tasks 1-2 review (5727180..7046f15): spec ok vs brief; Important: BoneTrack eases segment with AFTER keyframe's ease, but bundled playerAnimator (KeyframeAnimationPlayer$Axis, isEasingBefore=false, GeckoLibSerializer) eases with the BEFORE keyframe's ease (reviewer javap evidence). Plan-mandated.
Ruling P20: BoneTrack switches to the runtime's convention (segment A->B eased with A's ease); BoneKeyframe javadoc = "curve used to LEAVE this keyframe"; tests move their non-linear ease to the first keyframe; Task 3 shifts every authored ease one keyframe earlier (Java and JSON) so the intended motion (explosive ease-out INTO full extension) is preserved; Task 3's drift test (P6) independently confirms against playerAnimator's own sampler — the game is the ground truth and the mirror must show what the game plays — cost if wrong: every ease plays one segment late in game.
Task 1-2 minors: (1) tracks not starting at t=0 interpolate from default in playerAnimator, and hold past animation_length only until stopTick -> carried to Task 3 (all tracks key t=0; documented on BoneTrack); (2) loader truncates keyframe time*20 to int ticks -> carried to Task 3 (whole-tick times + test); (3) NaN/null ease accepted; (4) unreachable branches uncommented; (5) AnimationBinding/ClipSet null/blank validation; (6) test gaps (clipFor LOOP, MODIFIER, all Ease curves exact values, unsorted input, empty track). Minors 3-6 are cheap and the mirror copies this code line-for-line, so they ride along in fix round 1 (deviation from minors-never-enter-loop, deliberate).
Process note: report admits early Task 1-2 Gradle runs predate the heavy.py lock (lock was introduced mid-session); no code impact.
Task 1-2: fix round 1/5 (6 addressed, 0 open - ease convention now BEFORE (P20), Ease inOutQuad bit-exact vs playerAnimator, validation, test gaps; commits 7046f15..a2dc0f6)
Task 1: complete (commits 5727180..a2dc0f6, review clean)
Task 2: complete (commits 5727180..a2dc0f6, review clean)
Task 1-2: minor (deferred): Ease test tolerance 1e-6 does not lock the bit-exact inOutQuad fix (Task 3 drift test covers it).
MERGE: master d40cbef (wheel hotfix: KeyBinds/RadialScreen rewrite, primitive/WheelInput) merged into phase-1c-animation as d3546b9, clean, no conflicts. Unit suite 124/124 through lock. Never reintroduce WHEEL.isDown() as release signal; note Minecraft.setScreen calls KeyMapping.releaseAll() -> BEND also reads released when any screen opens (relevant to P19 cancel).
Task 3: implemented 5a3cb60 (base d3546b9). Implementer + reviewer both verified by javap: the plan's "X/Y negated on import" sign rule is WRONG for the shipped jar - negation applies only to the `body` bone; arm/leg/torso JSON rotations are used as written. torsoYaw = -model body.yRot. Rotation order ZYX (roll applied last about parent Z).
Task 3 review: Important 1 (plan-mandated) corkscrew roll ramps while pitch is far from -90 -> fist arcs 3.5-4 px outward (hook, not straight punch); Important 2 torso yaw never carries arm pivots -> "hip rotation drives the punch" not delivered.
Ruling P21: Fix both (spec "straight corkscrew punch", "hip rotation drives" is binding over plan numbers): roll only while pitch within ~15 deg of -90, pure straightness test |fist x| <= 1 px across the release; arm "position" keys following vanilla's shoulder-on-torso formula, channels in Java + drift test - cost if wrong: small data rework.
Ruling P22: Chamber poses follow the spec, not the plan's numbers: "off-hand chambered at the ribs" and "both fists chamber at the waist" become fists at the hip/ribs with the elbow back (rigid-arm approximation: small positive pitch, slight outward roll), including the striking arm's windup chamber; strike values (-90 at 0.2 s, snap-back) kept; tests pinned to the plan's -25/-30/-40 are updated to the new values - a rigid arm at -25..-40 puts the fist in front of the belly, which is a reach, not a chamber - cost if wrong: numbers retuned after the user looks at the Task 7 preview.
Ruling P23: Hip leads the arm: torso peak moves to 0.15 s (1 tick before the arm's 0.2 s extension) - Northern Shaolin "whole-body rotation driving the arm" - cost if wrong: one keyframe time.
Task 3 minors carried: (M1) non-looping clips hold their last keyframe for 1 tick then fade to vanilla by endTick+3 -> Task 5/6 must chain loop/release by the windup's last tick; qualify javadoc. (M4) charged path bow->horse->bow relies on Task 5 fades -> carried to Task 5.
Task 3: fix round 1/5 (5 addressed, 0 open - straight corkscrew (0.93px worst), shoulders carried by hips via pure shoulderOffset, chambers +20 pitch/5 roll, hip peak 0.15s, javadoc qualification; commits 5a3cb60..e84df28)
Task 3: complete (commits d3546b9..e84df28, review clean)
Task 3: minor (deferred): straightness test headroom 0.07px - retunes of 0.1/0.35/0.45 keys will trip it.
Task 3: minor (deferred): held beat at extension is ~0.25s (was 0.15s) so the arm can untwist near -90.
Task 3: minor (deferred): keyed arm positions override vanilla sneak arm offsets while a clip plays (same class as P5/P17).
Task 3 facts for later tasks: Pose now has 14 components; pure shoulderOffset(torsoYaw); sign rule = rotations as written except body bone (X/Y negated); torsoYaw = -body.yRot; rotation order ZYX; arm pivots (-5,2,0)/(5,2,0) model px.
Task 4: complete (commits e84df28..85fc16f, review clean). runClient: "Animation clip check: 3 of 3 clips resolved"; loop infinite, windup/release finite; factory registered via enqueueWork (FactoryHolder list is a plain ArrayList).
Task 4: minor (deferred): PlayerAnimDriver.play logs ERROR per cast for a missing clip (log once per id).
Task 4: minor (deferred): forEachOnAnEmptyBindingVisitsNothing is a smoke test that can't fail alone.
Task 4: minor (deferred): import order PlayerAnimDriver.java:14-15.
Task 4 -> Task 5 carry: layerFor/play never ran on a real player; Task 5 must show a runClient log line of a non-null layer + a played clip on the local player in a loaded world (temporary self-stopping hook).
Task 5: implemented (base 85fc16f; d570bb1 = merge of master d7142a2; 25c87de = feature). Implementer: 194/194 unit, 22/22 GameTests (7 new charge GameTests, red when server trusts client charge), runClient harness got into a flat world headlessly and logged hold/tap/refused/abandon cycles. Harness saved at runclient-harness.patch (this folder). NOT YET REVIEWED.
Task 5 implementer rulings to review: an invalid begin also clears an earlier charge start; GameTest (c) stamps another ability id directly since fire_fists is the only registered ability.

## CONTROLLER SESSION 3 (1C controller, 2026-09-20) — CHEAP MODE
User is token-constrained. Process for the rest of 1C: ONE implementer at a time (opus, explicit),
NO per-task reviewers, a single final review over the whole diff 85fc16f..HEAD covering Tasks
5+5B+6+7 together; fix its Critical/Major, ledger its Minor as deferred. Per task run only
`gradlew build`; `runGameTestServer` runs ONCE at the very end. Master had NOT moved
(`git log --oneline d7142a2..master` empty at session start).

Task 5B: implemented 086cb67 (base 25c87de). NOT YET REVIEWED (covered by the single final review).
  213/213 unit (194 baseline + 19 new), ClientBoundaryTest ran and passed. runGameTestServer not run.
  Created primitive/FistAnchor.java (+test), client/anim/CastAnimations.java.
  Modified primitive/AnimationBinding.java (register with strikeSeconds, strikeTicks, clear),
  ability/Abilities.java, ability/fire/FireFistsAnimation.java (STRIKE_SECONDS=0.2f),
  client/anim/PlayerAnimDriver.java (play now returns clip length in ticks),
  client/vfx/ClientVfxHandler.java (hook line + old body moved to private playNow),
  network/ClientAnimationHandler.java (comment only).
  Brief requirement 4 (server fallback RELEASE) was ALREADY done in Task 5 — verified, not duplicated.
  Fail-first proof done, 4 breaks, red seen and restored. Notable: breaking body yaw to `180 + yaw`
  left the south-facing test GREEN and only the west-facing one went red — the two-yaw requirement
  earned its keep.
Task 5B javap-verified facts for later tasks: right-arm pivot PartPose.offset(-5, 2+yOffset, 0),
  box (-3,-2,-2, 4,12,4), hand end local y=+10; ModelPart.translateAndRotate = translate then
  rotationZYX (pitch,yaw,roll); playerAnimator AnimationApplier.updatePart writes position to
  ModelPart.x/y/z and setRotation with NO sign change; PlayerRendererMixin.applyBodyTransforms
  injects at RETURN of PlayerRenderer.setupRotations, so the body-bone height is UNSCALED
  (1/16 block, not 0.9375/16); setupRotations yaw = 180 - yBodyRot; KeyframeAnimation.getLength()
  returns stopTick.
Ruling P24 (5B): FistAnchor takes no crouching flag — vanilla's crouch pose writes rightArm.y/xRot
  into the very ModelPart fields AnimationApplier then overwrites from the clip, and every 1C clip
  keys the right arm's position AND rotation — cost if wrong: ~3 px off for an ability keying
  neither arm channel.
Ruling P25 (5B): strikeTicks ROUNDS (playerAnimator truncates, but all 1C clips author whole-tick
  times so both agree) — cost if wrong: one tick.
Ruling P26 (5B): dedupe window = the release clip's real getLength(), clamped to 40 ticks, 20 as
  fallback — reads the game's own number instead of widening AnimationClipSet, whose four
  components Task 1's tests pin — cost if wrong: a second spec from one cast restarts the punch.
Ruling P27 (5B): CastAnimations does NOT clear ChargePrediction's windup-echo queue — dropping a
  prediction whose server echo is still in flight would let that echo restart the windup after the
  release began — cost if wrong: nothing observable.
Ruling P28 (5B): PlayerAnimDriver.play returns int (clip length) instead of void — cost if wrong: none.

### MERGE NOTES FOR 1D (Task 5B)
ServerVfxEmitter.java, VfxSpec.java, AbilityContext.java, Net.java: NOT touched by 5B (git diff
empty). ServerVfxEmitter's one line `AnimationSync.noteVfxEmitted(player);` already landed in Task 5
at 25c87de. Abilities.java: +1 import of FireFistsAnimation, and the Fire Fists registration's
closing `null));` became `null),` + `FireFistsAnimation.STRIKE_SECONDS);`. ClientVfxHandler.java:
+1 import of CastAnimations; the javadoc of the `casterId` param rewritten; and
`public static void play(int casterId, ResourceLocation abilityId, VfxSpec spec)` now contains only
`CastAnimations.onCast(casterId, abilityId, spec, ClientVfxHandler::playNow);` with its old body
moved verbatim into a new `private static void playNow(VfxSpec spec)`. playFlameTrail and
everything below it are byte-identical.

## RESUME POINT (user stop, 2026-09-20)
- HEAD **086cb67** on phase-1c-animation. Working tree CLEAN (nothing to checkpoint; the 5B
  implementer had finished and committed before the stop; no subagent was running at stop).
- Master has NOT moved past d7142a2. Re-check `git log --oneline d7142a2..master` on resume anyway.
- Complete AND reviewed: Tasks 1, 2, 3, 4.
- Implemented but NOT reviewed: Task 5 (25c87de), Task 5B (086cb67). By design — cheap mode replaced
  per-task reviews with one final review over 85fc16f..HEAD.
- No open fix-round findings.
- Remaining: Task 6 (windup-to-loop chaining + recover-on-cancel; brief already written at
  task-6-brief.md), Task 7 (python mirror-preview script; brief at task-7-brief.md), then the
  single final review over 85fc16f..HEAD covering Tasks 5, 5B, 6, 7 together, then ONE
  `runGameTestServer` + full unit run through the lock, then merge phase-1c-animation into master.
- LITERAL NEXT STEP: dispatch the Task 6 implementer (opus, alone) pointed at
  `.superpowers/sdd/2026-09-17-phase-1c-animation/task-6-brief.md`, CONTROLLER_RULES.md, and
  rulings P13, P14, P18, P19, P26, P27 plus the "Task 3 minors carried (M1)" line. Cheap mode:
  tell it to run only `gradlew build` through heavy.py, keep the fail-first proof, and commit once.
- Gradle budget spent this session: one `build` (by the 5B implementer). runGameTestServer has NOT
  been run since Task 5, so the final run must cover Tasks 5, 5B, 6 and 7 at once.

## CONTROLLER SESSION 4 (2026-10-02) — CHEAP MODE, models: sonnet impl / opus final review
Master unmoved (d7142a2..master empty). Task 6: sonnet, 401fddb. 239/239 unit (213+26), ClientBoundaryTest green. Not reviewed (final review).
 Built: AnimationChaining, PlayerAnimDriver charging map + chain (fade at endTick-4), ChargeTracker, PlayerAnimChainTicker,
 CCancelChargePacket (PLAY_TO_SERVER, server requires matching start else no-op, broadcasts RECOVER), ChargeEmberCue (right fist only).
 2 new GameTests in ChargeAuthorityGameTests (cancel*) compiled, NOT RUN; cancel server red-proven at unit level only (BenderState.cancelCharge).
 TODO at final runGameTestServer: break BenderState.cancelCharge, see the 2 cancel GameTests red, restore.
 Rulings: cancel logic in BenderState (testable); cancel packet carries abilityId that must match server start; loop marked started even if clip missing (logs once); embers right fist only; key-up ends local charge immediately.
### MERGE NOTES FOR 1D (Task 6): KeyBinds.releaseCharge (wheel logic untouched); BenderState.cancelCharge (append); Net.java one appended registerMessage (CCancelChargePacket); new files listed above.
Task 7: sonnet, 4ab2660. build_scripts/anim_preview/ (pose mirror, JSON sampler, drift_check.py, render_pose_strip.py, output/*.png x2). Drift check 179 samples x14, max diff 2.8e-7, 19 Java constants regex-matched. Fail-first: 5 breaks, all exit 1, restored. Ruling: sign conversion negates X/Y on body bone only (contradicts P16 literal wording; matches javap + FireFistsClipDriftTest) -> final reviewer to settle. Limits: torso/head/leg box dims not javap-checked; soles dip ~0.24px.
Next: opus final review 85fc16f..HEAD.
FINAL REVIEW (opus, 85fc16f..4ab2660): server-authority core holds. 
 C1 CastAnimations.java:148-166 dedupe window ~16t > cooldown 8 -> 2nd cast in window loses punch, caster frozen in loop. FIX round.
 M1 ClientAnimationHandler:38-41 + CastAnimations:153 late RECOVER/fallback RELEASE from previous cast kills actor's NEW predicted charge; new WINDUP echo swallowed by isOwnEcho. FIX round.
 Minor3 Clone handlers for PlayerAnimDriver charge map + ChargePrediction echo queue: FIX round (cheap).
 Minor deferred: (1) broadcast amplification on begin/use/cancel; refused release relays client-supplied abilityId (fix: RECOVER only when start consumed, using start's own id; ignore begin re-stamp within ~2t). (2) charge accrues during cooldown - ruling pending. (4) R29: CastAnimations.onCast treats every spec from a bound ability as cast start -> late projectile-impact specs would restart release (1D must handle). (5) test gap closed by primitives.
 P16 AMENDMENT: apply playerAnimator's real conversion (X/Y negation on body bone only, per javap of GeckoLibSerializer.readCollection); implementer was right.
 Unverified: windup endTick maybe 9 not 10 (hand-off tick 5, cosmetic) - check in fix round.
### MERGE NOTES FOR 1D (R29): CastAnimations.onCast treats every spec from a bound ability as a cast start; late projectile-impact specs would restart the release clip.
Fix round (sonnet, 8bac5dc): C1 ReleaseDedupe (2-tick window, beginCharging clears entries), M1 StaleOutcomeGuard + KeyBinds.isLocalHoldCharging, Minor3 Clone handlers (PlayerAnimChainTicker, ChargePrediction). 253 unit green. 5 reds; windowDoesNotOutliveTheCast was un-failable (used constant) -> literal ticks, red-proven. P26 SUPERSEDED. Refused begin ignored until key release. Windup endTick=9, hand-off tick 5, consistent, no change.
FINAL VERIFICATION: runGameTestServer 24/24; cancel GameTests red-proven (cancelCharge no longer clears start -> both cancel* failed), restored; build green, 253 unit/0 fail, ClientBoundaryTest green.
MERGED: master fast-forwarded d7142a2 -> 8bac5dc (git fetch . phase-1c-animation:master; master moved? no). Master tree == the verified tree, so build/test results apply to master. Note avatar_wt\play is a detached HEAD at d7142a2, not master; not touched.
Deferred minors: broadcast amplification/refused-release abilityId relay; charge accrues during cooldown (no ruling yet); R29 (see merge notes).
