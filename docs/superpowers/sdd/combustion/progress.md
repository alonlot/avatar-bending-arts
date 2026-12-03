# Lane combustion: progress

## Resume point
- BUILT: rules + lesson (pure, tested); abilities combustion + combustion_spark; misfire ticker (hurt event, head in water); blast through FireWorldEdit with mobGriefing gate; VFX (ramps 50/51); 3 clips + clip test; gate (NpcTeaching, isCombustionMaster/becomeCombustionMaster, caldera_town roster slot, populate() calls it); scroll_combustion (FireItems, model, texture); lang; cue table + 3 sounds wired; GameTests (CombustionGameTests, CombustionTeacherGameTests, FireRosterGameTests row); showcase takes (combustion tap/full, misfire, spark tap/full) with a far-dummy stage and a wide side camera (ShowcaseDirector), CombustionStage hurts the caster mid-charge.
- NOT DONE: showcase recording and judging (the recorder was not run, by instruction); optional barrage skipped; per-master NPC skin (see findings).
- TESTS (last run): unit 2846 tests, 0 failures; runGameTestServer: all required pass except WingedLemurGameTests.aFallingLemurGlidesDownUnhurt (creatures lane, fails in every run, not touched here; not checked on dev). aHeldIceBolus... was red once and green once (flake).
- origin/dev NOT merged into this branch yet.
- Next: record `build_scripts/showcase/run_showcase.sh combustion`, read the sheets, judge, tune VFX sizes.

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
