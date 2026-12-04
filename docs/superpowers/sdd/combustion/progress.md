# Lane combustion: progress

## Resume point
- Follow-ups 1-4 done (second READY sent at f4905a2). Open: item 5 (after the water lane's AbilityGameTestSupport.buildFloor
  change reaches dev, check whether the lemur barrier walls are still needed; keep one fix) and the stance (WEAK, see Round 4).

## Rulings
- Ruling C-1: teacher name "Master Vessa Kaitan" (original). Cost if wrong: a lang/name rename.

- Ruling C-2: no gate family for combustion (MASTER fire only). Cost if wrong: add a PATH_UNFINISHED verdict.
- Ruling C-3: spark usesCharge() true so its 6 tick windup is enforced (chi billed 6*(1+charge)). Cost if wrong: spark has no windup check.
- Ruling C-4: main blast and spark never hurt the caster; only the misfire does. Cost if wrong: add caster to the blast.
- Ruling C-5: blocks removed through FireWorldEdit.breakBlock (hardness <= 3, budget 60/8), only while mobGriefing is on; no vanilla Explosion. Cost if wrong: crater differs from vanilla.
- Ruling C-6: extra clip combustion_charge_loop (the windup clip does not loop). Cost if wrong: delete one json.

## Open findings
- Loot: the brief asked for a rare scroll_combustion in a fire loot table, but FireScrollResourcesTest.noScrollOfARealMasterTierAbilityIsInAnyLootTable forbids any Master fire scroll in any loot table (fire spec: master NPC only). Not weakened: the scroll is registered, obtainable from the teacher's lesson, creative and /give only.
- Scroll lives in FireItems (all fire scrolls do; FireScrollResourcesTest pins that every fire root has one) and, like every scroll, shows in the Avatar & World creative tab (ModCreativeTabs sends all scroll_* there), not the Fire tab. Counts updated on purpose: FireScrollResourcesTest/FireScrollGameTests 13 -> 14 scrolls; AvatarGameTests caldera roster 11 -> 12 NPCs (2 named masters); FireRoster/FireSound/FireCueTable tests 30 -> 32 abilities, 48 -> 51 cues.
- The test player has no live connection so it is invulnerable to non-bypassing damage: the GameTest can measure the blow that causes a misfire but not the misfire explosion's own damage to the caster (covered by the pure rule only).
- NPC skin: NpcBenderEntity has only skin ids 0/1 per nation, no per-master texture; Vessa Kaitan uses a standard fire skin (name only). Open finding.
- The teaching demonstration casts combustion at charge 0.5 up into the sky: a real blast at the end of the 40 block ray (block damage only with mobGriefing).
- Unrelated GameTest failures seen: aFallingLemurGlidesDownUnhurt (creatures) and aHeldIceBolusIsThrownAsAnIceSlug (water); not touched by this lane.

## Evidence round 1 (lane owner, 10 fps sheets from run_showcase.sh combustion at 2202783)
- primary_full explosion: PASS. Large yellow ball with white-yellow core about 5-6 body heights, flames, short smoke, wall blocks broken (showcase griefing on). Caster not hidden.
- Charge look: FAIL. Rings are about body size, centred on the chest, and hide the head (show: thin rings around the head). The bright glow sits at chest/hand height; the forehead dot shows only at t48. Wide stance / chest out not readable from the side camera.
- Streak: FAIL. At release a white zig-zag bolt (lightning look) appears next to the straight yellow streak; on the spark take it goes up into the sky. Show: one thin straight streak.
- primary_misfire: FAIL. No misfire in the client take: the charge runs to the normal release at t47 and the blast hits the target. The stage hurt at charge tick 9 did not trigger CombustionCharge.onHurt (showcase caster probably invulnerable/creative or the hurt is cancelled).
- modifier_full (spark): small explosion PASS; same zig-zag fault.

## Evidence round 2 + 3 (lane owner, recorder at 4f7d264 and df85f61)
- Misfire (round 2, sheets combustion_misfire_wide/close.jpg): PASS. The blow at charge tick 9 misfires at t20: white-yellow
  blast at the head, the caster flashes red (hurt), fire and smoke; no blast at the target. The blast covers the caster
  for about 0.5 s (t20-t30): it is centred on the caster, so this is accepted.
- Streak (round 3): PASS. One straight thin yellow line from the forehead to the target; no zig-zag on the main shot or the spark.
- Explosion (round 3, combustion_full_wide / combustion_explosion_close.jpg): PASS, as round 1.
- Spark (combustion_spark_wide.jpg): PASS. Straight streak, small ball at the wall.
- Charge (round 3, combustion_charge_close.jpg): WEAK near PASS. Round 3 shrank the forehead flash (radius 0.08-0.18 from
  0.25-0.60): the eyes now show through the rings. Still open: the three rings sit in front of the face and are bright, so the
  small forehead dot is hard to pick out at this distance; the wide stance / chest-out pose does not read clearly from the side
  camera. Three rounds used (LANE_RULES limit); left as open findings.

## Other lane-owner changes
- WingedLemurGameTests.aFallingLemurGlidesDownUnhurt (creatures lane file) failed on this branch in 4 runs and passed on clean
  dev: the lemur lost 1 health. Its batch runs before every combustion batch, so no combustion effect reaches it; the new tests
  only moved its plot. Fix: start at the plot centre and wall the plot's own edge cells with barriers; the failure message now
  reports the first hurt. Passed in 1 full run. Root cause not pinned down (relativePos looked mirrored on that plot, so the
  landing cells read in the earlier runs are not reliable).

## Open findings
- Head rings in front of the face, forehead dot hard to see (see round 3).
- Wide stance not readable from the side camera.
- scroll_combustion is not in any loot table: FireScrollResourcesTest forbids Master fire scrolls in loot. Sources: the teacher,
  creative, /give. It is in the Avatar & World tab with every other scroll (existing ModCreativeTabs rule), not the Fire tab.
- Misfire damage to the caster is not asserted in a GameTest (the detached test player does not take the blast damage);
  covered by the pure rule and seen in the recording (red hurt flash).
- Master Vessa Kaitan uses a standard fire NPC skin (the skin system has 2 skins per nation).
- combustion_barrage not built.
- The teaching demonstration casts a real combustion blast toward the sky (up to 40 blocks out).

## Round 4 (lane owner)
Changed:
- Charge look (CombustionVfx.charge): the forehead mark stays a small ORB/FLASH (radius <= 0.18); the three rings are now thin
  (length 0.01), faint (intensity 0.35-0.6) and centred on the head centre with radii 0.45/0.6/0.75, axis = look; 2-3 sparks per pulse.
- Stance (combustion_charge and the loop): legs split front/back (right leg x -28, left +22) and sideways (z +-48), body lowered
  to -2.6, torso lean -13/-15 -> about -17.5/-20.
- Blast (CombustionVfx.explosion): no FireLook.impact any more (its big white flash, 34 tick smoke and 28 tick embers are gone).
  Ball and particles use COMBUSTION_BLAST; the pale core is a small orb (0.3 of the ball, 7 ticks) and 7 particles; flash is
  0.7 ball radius for 2 ticks in the blast ramp; smoke is 4 big puffs living 18 ticks. Misfire and spark share the code.
- GameTest theMisfireExplosionHurtsItsOwnCaster: the caster is added to the level and the real misfire path runs. Two causes of the
  old "no self damage" were found: the detached test player is not in the level, so the blast scan never saw it, and the blast
  used the caster as the cause, which ServerPlayer.hurt refuses when PvP is off (PvP-off servers would never have hurt the caster).
  CombustionBlast now hurts the caster with a source that has no player cause.
What I saw (10 fps sheets, evidence overwritten):
- Charge: the face and eyes stay visible all through the charge; a bright dot on the forehead and faint thin halo rings around the head.
  PASS. Wide stance: the legs are only slightly apart and the knees barely read; the camera is 3/4, not a pure side view. WEAK, still open.
- Explosion: ball reads yellow with a pale centre in the first 6 ticks (t50-t56), then yellow flames; no big white disc. Grey smoke
  appears about t62 and is gone by about t70 (about 20 ticks after impact at t49). PASS.
- Misfire: yellow-white blast at the head, caster flashes red, one grey puff gone about t40 (20 ticks). PASS.

## Round 4 lane-owner review (sheets at 2ab15b8)
- Charge: PASS. Face and eyes visible the whole charge; small bright forehead dot; faint thin rings round the head.
- Explosion: PASS. Yellow ball with a pale centre, no white disc; grey smoke gone by about t70 (about 20 t after impact).
- Spark: PASS. Straight streak, small yellow blast.
- Stance: WEAK. Legs only a little apart from the recorder's 3/4 side camera; the clip change did not read.
- Misfire self-damage GameTest found a real bug: with PvP off the misfire never hurt its caster (player-caused hit on a
  player). Fixed in CombustionBlast (8ad3196).
- The same test left its player in the level; 3 water NPC GameTests then never cast. Fixed (f4905a2): the test removes the
  player in a finally block. After the fix: GameTests 1613/1613 required passed; unit 2935/0 at the dev merge 1564afe.
