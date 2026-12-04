# Lane combustion: progress

## Resume point
- READY sent for lane-combustion (combustion + combustion_spark, gate, scroll, misfire). Next if reopened: the open findings below
  (head rings still in front of the face, side-readable wide stance, optional combustion_barrage, scroll loot entry).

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
