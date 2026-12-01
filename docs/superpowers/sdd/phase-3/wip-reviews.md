# WIP branch reviews (lane-earth, 2026-12-01, Sonnet read-only reviewers, base earth-work d5700ac5)

## Earthquake Stomp: origin/earth-a-es (c1a27f00 + b542d882)
Usable base; all inputs present (stomp tap, hold fissure, hammer tap/hold, earth bomb), 6 clips, ~17 GameTests.
Conflicts (7, additive): EarthAbilities, ShowcaseRoster, ShowcaseStage, en_us.json, ChargeUsageTest,
EarthAnimationClipsTest, ChargeReaderGuardTest. No showcase evidence. Fix list: hammer-hold may play the heel
fissure clip; arena-wide drop checks; reflection-only definition test; fissure hurts armor stands/allies; per-cell
tasks ignore caster removal; fizzle chi/cooldown untested. -> implementer started in /home/user/wt-es.

## Earth Gauntlet: origin/lane-earth-b-wip-gauntlet (bb7237b3)
Brings THREE families not on dev: Mire, Sand Spout, Earth Gauntlet (d1737f62 complete). bb7237b3 leaves two
CRITICAL `Block.dropResources(...) // MUTATION` lines: EarthGauntletEarthWriting.java:87,
RockBindingConstruct.java:~196 - remove. Conflicts (7): EarthRenderers, SlabShacklesGameTests, EarthEntities,
ShowcaseStage, ChargeUsageTest, EarthAnimationClipsTest, ChargeReaderGuardTest. Gauntlet evidence JPEGs cited by
the earth-b ledger are NOT on the branch: re-record. No green GameTest run recorded.

## Metalbending: origin/lane-earth-wip-t18 (87c36388)
Usable base, never built. All inputs have code; 12 evidence JPEGs (no line-skating or armor-formed state).
Conflicts (8, additive): EarthAbilities, EarthRenderers, EarthEntities, ShowcaseRoster, ShowcaseStage, en_us.json,
EarthAnimationClipsTest, ChargeReaderGuardTest.
- CRITICAL core/earth/EarthMatter.java:36 `case NEVER -> metalbender` (breaks P-13: platinum/block entities
  bendable). Revert.
- CRITICAL MetalbendingCreepingMetal MetalRipple.path lambda: hard-coded world coords (8,4,2..11) treated as metal
  (test hack). Delete; GameTests place real iron relative to the plot.
- MAJOR Metal.aimed lacks isMetal (cloud shatters stone into iron shards; hurl squeezes non-metal).
- MAJOR shard consumption: code consumes ingots/nuggets, test name + javadoc say nothing consumed; plan says
  consumed. Ruling needed: consumed (plan).
- MAJOR cloud path never checks metalbender (confirm gating; add non-metalbender fizzle GameTest).
- MAJOR creeping metal ripple end not checked against target position.
- Minors: grapple pull recomputed once, spool not re-checked; metal armor cap 4 + modifier cleanup on
  logout/death; lang keys no_metal / no_metal_path.

## Earth Armor: origin/lane-earth-wip-t19 (b4680b3a)
60-70% done, merge-tree clean. Armor (L), tunneling (R), meteor fall (shift) code present; 8 clips; 6 unit tests.
- CRITICAL: no BadgermoleLessonEvent listener (event posted at BadgermoleTrialControllerBlockEntity.java:252);
  P-5 needs MASTER + teach seismic_sense and earth_armor + EarthPersistentFlags.setBlindBandit, idempotent, GameTest.
- CRITICAL: no GameTests (name the class EarthArmorAbilityGameTests; EarthArmorGameTests exists for gear).
- MAJOR: empty shells spend cost/cooldown with no message (EarthArmor.java:80-84); static SHELLS/INTEGRITY maps
  keyed by UUID cleared only in end() (logout leak?); toggle-off ignores cooldown (intended?).
- Unverified: ReducedRangeModifier, PlayerAnimSetup, ClientEarthStatuses (+102), ArmorPlatesLayer registration,
  MeteorFallBehaviour.impact crater path. No evidence.
