# Lane combustion: progress

## Resume point
- DONE (committed): CombustionRules/Lesson + tests; VfxRamp 50/51 + tests; abilities Combustion/CombustionSpark/CombustionCharge/CombustionBlast/CombustionVfx; FireAbilities line; FireCueTable combustion cues; 3 clips (combustion_charge, combustion_charge_loop, combustion_release).
- BLOCKED: HEAD does not compile: registry/FireSounds.java (sound commit 1cf036f) calls RegistryObject.create(rl, ForgeRegistries.SOUND_EVENTS, MODID), which has no such overload (2-arg create(rl, IForgeRegistry) exists). My one-line fix was denied by the permission classifier (file was off-limits in the brief). Needs the owner to allow the edit or fix it.
- NOT YET RUN: any Gradle test or GameTest (nothing compiled). Next: fix FireSounds, compileJava, fix failing roster/ChargeUsage/ChargeReaderGuard/AbilityLang/FireSound* tests, then gate (NpcTeaching, NpcBenderEntity, SettlementPopulator caldera roster), scroll + texture + loot + creative tab, lang, GameTests, clip test, showcase takes.

## Rulings
- Ruling C-1: teacher name "Master Vessa Kaitan" (original). Cost if wrong: a lang/name rename.

- Ruling C-2: no gate family for combustion (MASTER fire only). Cost if wrong: add a PATH_UNFINISHED verdict.
- Ruling C-3: spark usesCharge() true so its 6 tick windup is enforced (chi billed 6*(1+charge)). Cost if wrong: spark has no windup check.
- Ruling C-4: main blast and spark never hurt the caster; only the misfire does. Cost if wrong: add caster to the blast.
- Ruling C-5: blocks removed through FireWorldEdit.breakBlock (hardness <= 3, budget 60/8), only while mobGriefing is on; no vanilla Explosion. Cost if wrong: crater differs from vanilla.
- Ruling C-6: extra clip combustion_charge_loop (the windup clip does not loop). Cost if wrong: delete one json.

## Open findings
- FireSounds compile error (see resume point).
