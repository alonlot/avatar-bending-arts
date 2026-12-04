# lane-show-fire progress

Branch `lane-show-fire` from origin/dev 275bc0a6. Source of work: `gaps_fire.md` (Top fixes order), then CLOSE items,
then MISSING moves (13 combustion, 14 redirect).

Process: coding by sub-agents (sonnet), one Gradle build at a time; the lane session reviews diffs and reads
every contact sheet itself. At most 3 record-judge-fix rounds per move.

## Plan (updated 18:10 for round 2, coordinator order)
Step 1 DONE (A, B, C1, C2).
Step 2 (round-1 CLOSE/GAP rest): 02 charged blast; 04 reduced to round-2 08 (stream re-emits for the whole hold, one arm, no smoke); 09 reduced to round-2 11 (keep prone flight, one thick continuous saturated jet trail, no hanging embers); 12 deflect arcs; 15 NOT FIXED (earth lane owns lavabending).
Step 2b (round-2 GAP/CLOSE, gaps_fire_2.md): 01 redirect catch-through-stomach-out (out-bolt 12-16 tick delay) TOP; 02 windup arcs 1-2 bodies around the whole body + fingertip ring, channel hold 30-40 ticks; 13 Ozai claw on scatter; 06 expanding blazing ring (keep body motion); 09 blue jet exhaust + blue re-records; 12 fire_stream_track re-record vs off-axis target.
Step 3 (MISSING, both rounds): r1-13 combustion -> owned by lane-combustion (do not touch; VfxRamp ids 50-51 reserved); r1-14 fire redirection (Iroh), r2-07 fire pillar (fire_stream shift), r2-05 camp ring (blazing_ring full hold), r2-03 wrist-grab lightning deflection.
Merge origin/dev (6cf8bd03+) after the running sub-agent finishes.

## Resume point
Batch A + B done. Next: Batch C (07, 11, 10, 05), then step 2 (02, 04, 09, 12), then step 3 (13, 14).

## Log
- Batch A: ff85eb48, e93a7e82, 54f14571 accepted after reading lightning_primary_full/_tap sheets and 10 fps tiles; blue fire_fists sheet reads Azula cyan.
- Coordinator rule (2026-12-03 17:43): keep our version where it is clearly cooler/better and a show viewer still recognises the move; then write "KEPT OURS: <why>" in the gap list instead of FIXED. A gaps addendum may arrive on origin/dev.
- Batch B: 57a7b0a6 accepted after reading fire_fists 10 fps tiles, fire_stream_primary_tap sheet, barrage 10 fps tiles. Tests 2801/0 failures.
- Ruling: FireFistsCurve.TAP_SPEED 2.5 -> 1.2 b/t (the fireball must be seen in flight, show 0.75-1.5 s on screen) - cost if wrong: tap fireballs are easier to dodge at long range; revert to about 1.8 if playtests say so.
- Next: Batch C (07 kick wave, 11 thrown horizontal crescent, 10 continuous wall, 05 two-arm whips). fire_fists_primary_full sheet is from an earlier build: re-record with item 02.
- Batch C1: feb229da, 4e7cdbf2, 7f4124b3, 08f29269 accepted after reading the leg_forms 10 fps tiles and the fire_blade contact sheet + 10 fps tiles. ./gradlew test 2819 green; GameTests 1584 pass (rerun). Note: feb229da/4e7cdbf2 carry a different Co-Authored-By trailer line (sub-agent error; not rewritten). Merged origin/dev (ee3a73a9).
- Batch C2: 0858b1ab, 49708662 accepted after reading the flame_shield wall and fire_whip barrage 10 fps tiles. Tests 2822 green, GameTests 1584 pass. STEP 1 DONE.
- Open finding: several flames now read yellow rather than amber-orange (wall #ffd847 vs #fb9923; crescent #f2b32f vs #f8a945). Candidate follow-up: pull the FIRE ramp 0.10 stop green down a little (0.85 -> about 0.75). Not done yet.
- Coordinator review (19:16): lightning ACCEPTED; fireball REOPENED (no ball at the front in flight) -> added to D1 as E1; Energybending must keep the old orange look -> ENERGY_ORANGE_BODY/CORE ramps (E2).
- D1 (e549c50a, 5d995c75, 4f8c74f0->90b24aaf wire ids 32/33, e8438d23): charged orb + horse stance + big comet ACCEPTED (ff_flight2 tiles). Tap fireball: in flight the ball IS at the front (tap3 tiles); the "headless streak" the coordinator saw is the tail left after impact -> D1b F1. Stream full: lasts about 2.5 s but swells to about 3 blocks and hides both targets the whole time (FAIL) -> D1b F2. Tests 2826 green, GameTests 1584 pass.
- D1b bf5bc774 accepted (t2 tap impact tiles, s1 stream tiles). Tests 2826, GameTests 1584.
- D2 aec5161d accepted (fs_tiles3, jet_propulsion_primary_full). Tests 2829, GameTests 1584. STEP 2 DONE.
- Fireball ACCEPTED provisionally by the coordinator (21:07); flight strip committed: evidence/fire/fire_fists_primary_tap_flight.jpg (20 fps, +0.40..+0.62 s, take of bf5bc774): ball at the front in all 4 flight frames, then the hit. The impact burst reads smaller than 2 blocks in this strip.
- E1 (c288627a, b381f6a5): redirect ACCEPTED from lightning_modifier_tap.jpg: in-bolt from the hurler @26-29 ends at the catch hand, charge held on the body 14 ticks, out-bolt leaves in a new direction @45 (clear V); open: the arm-stomach-arm path reads as a glow on the body, not a line. Windup: arcs round the whole body and a fingertip ring (2.2 wide), channel 36 ticks; FAIL on readability: the edge-on ring + torso arcs hide the caster's head/body @28-44 -> E1b fix running.
- E1b 8e3b10d5 accepted (tileA 10 fps windup): head visible every frame, ring reads in front of the hands.
- Queued AFTER round 2 (coordinator 22:30): fight-feel SPEC section 2.1 (dev 41fe07fe: docs/superpowers/sdd/fight-feel/SPEC.md + fight_feel_fire.md): fire palette 4 flat tones + dark rim, 3-8 sparks instead of 23-48 particles, remove empty ticks in charged fist / lightning / stream, fire fist recovery 20t -> 4-6t, cadence. Shared systems belong to lane-combat-core (use its API once merged). VfxRamp 52-55 reserved for it.
- E2 accepted (fireball_barrage_modifier_tap, blazing_ring_primary_tap, bluefire_jet_propulsion_primary_full sheets). Tests 2839, GameTests 1584. ROUND-2 GAP/CLOSE DONE. Next: step 3 MISSING (r1-14 fire redirect, r2-03 wrist-grab, r2-07 pillar, r2-05 camp ring), then fight-feel 2.1.
- F1 (1b59bb32, fbff4c3f, 5b30879b, c19599ec, d5ef9f0a): fire parry ACCEPTED from flame_shield_primary_tap_parry.jpg (fireball arrives @19.67, swung round the body @24-28, thrown back and bursts on the hurler @33); open (minor): swing short on the sheet, shield ring clutter. Design ruling: parry = first 16 ticks of the flame_shield L shield (all three inputs taken) - cost if wrong: players expecting a separate input; a raised shield still absorbs. Wrist grab: DEFECT: a big blast hits the hurler about 15 ticks after the grab (= redirect delay): the grabbed bolt is probably also redirected -> fix sub-agent running. Tests 2850, GameTests 1587.
- F1 fix 29a1f611 accepted (lightning_modifier_tap_grab.jpg). Tests 2850, GameTests 1588. Next: F2 (r2-07 fire pillar as fire_stream shift, r2-05 camp ring as blazing_ring full hold).
- F2 camp ring (r2-05) accepted from blazing_ring_primary_full sheets. Fire pillar (r2-07) sent back: 0.9 s of empty screen between release t13 and first column t31, slam pose not on the eruption tick. Unit 2863, GameTests 1592 (agent runs).
- Pillar fix 186bac67 accepted (eruption t21 after release t13, precursor ring from t15). Unit tests 0 failures, GameTests 1592/1592 (agent run). STEP 3 DONE except r1-13 combustion (lane-combustion). Next: fight-feel 2.1.
- Fight-feel 2.1 started: G1 timing sub-agent (empty ticks, fist recovery, cadence, TAP_SPEED 1.2 -> 1.5 per SPEC 1.2, overrides the earlier 1.2 ruling). Then G2 palette + 3-8 sparks + full fire re-record. No combat-core API on dev: TODO hooks only.
- Coordinator 02:25: merge rounds 1-3 before 2.1. G1 stopped before any edit (nothing to stash). Merged origin/dev b07a7e90 (5e8dadfe): 11 conflicts, all keep-both; VfxRamp ids 32/33, 38-40, 50/51 kept; roster 33 (14 roots + 19 variants); EXTRA_TAKES -> Map.ofEntries (it was at the 10-pair Map.of limit).
- GameTest after merge: armadillo lion roll test failed (pig at 4.0) in 2 runs; dev alone passed 1612. Debug: a gravel floor left by an earth test 26 blocks above the lion's slot (grid shifted by the extra fire tests) falls at tick 1 and stops the roll; the lion then bites (6). Fix: buildFloor clears 40 high (92ddb24f, f36cd689). No assertion changed.
- Tests at f36cd689: GameTests 1632/1632. Unit 2999/0 at 5e8dadfe (later commits touch only GameTest support code).
- READY sent. Resume point: fight-feel 2.1, G1 timing brief (re-launch), then G2 palette + sparks + full fire re-record.
- Coordinator 05:17: fadd4d91 ACCEPTED. Merge order: lane-test-world first (flat GameTest world; makes the buildFloor height patch unnecessary), then earth, air, fire, water. Coordinator says when another dev merge is needed. Rule: no more per-test terrain patches from this lane. Go on with 2.1.
- 2.1 timing pass (G1, 8bf2b566..89c99970): fist tap strike 3 t, clip 0.5 s (charged strike 4 t, clip 1.0 s); lightning and fire stream strike 4 t (was 8) with a gather glow carried to the strike tick; light clips end within 0.95 s; leg forms cooldown 14 t with a 0.7 block step; tap projectiles 1.5 blocks/tick (charged fist 1.2). All per-ability numbers in FireTimings (for combat-core's shared table). Strips: evidence/fire/{fire_fists,leg_forms,lightning,fire_stream}_primary_tap_strip10fps.jpg.
- 2.1 open: kick leg out at t17-t19 with only a small foot glow, sheet at t21 (2-3 thin ticks). No jab or kick chain recorded (cadence from cooldowns and clip lengths). Fire whip, blade, knives not re-recorded after the retime.
- Merged origin/dev 9abf8f6c (c6217090), clean. Unit 3161/0. GameTests run 1: 1 fail, lightning ping-pong test (0 return bolts at delay+2; no lightning code changed by dev or G1). Run 2 with no change: flat 1677/1677, worldgen 38/38. Recorded as a flaky test, not patched (no per-test terrain patches rule).
- Next: G2 palette (4 flat tones + rim, blue set) and FireLook.impact 3-8 sparks, then a full fire re-record.
- Coordinator 07:29: 0fbc1caf accepted (batch 65); fists and lightning PASS, kick WEAK (2-4 empty ticks). Ping-pong flake logged by coordinator, not routed (lane-test-world closed). G2 goes on; NO full fire re-record until the coordinator confirms (possible 4-hour stop time today).
- G2 round 1 (a82a7007..7c8ad488): FIRE/BLUE_FIRE flat 4 tones + rim, opt-in VfxRamp.flat(); old additive look kept as FIRE_GLOW 44 / BLUE_GLOW 45 (coordinator confirmed 07:51) for energy, Avatar State, metal; FireLook.impact 3-8 sparks; kick foot flame every tick from extension to sheet (kick FIXED). Open, round 2 running: WHIP_* ramps not flat, grey smoke after barrage hits (remove now; combat-core DUST_* 54/55 later), flame cloud at stream target, faint rim.
