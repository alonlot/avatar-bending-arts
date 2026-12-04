# Lane combustion: brief

Branch `lane-combustion` from dev 46f52fdb. Coordinator: session_01RfGAouYW6XPdgB7P1aKzJR.
Source of the gap: `docs/superpowers/sdd/show-compare/gaps_fire.md` item 13 (MISSING), `gaps_fire_2.md` F30 (DUP).

## Goal
Add COMBUSTION BENDING, the rare firebending sub-family (show: third-eye explosion), gated like Lavabending.

## Show reference (text only, from gaps_fire.md 13)
- Windup: wide stance, chest out, the third-eye mark on the forehead glows.
- Concentric thin rings and a sparkle trail around the head mark the aim line.
- A thin fast streak goes out from the forehead.
- At the hit point: a very large yellow fireball, about 3-5 body heights across (mid #f9e144, core #fef8d1).
- Canon weakness: a hit on the bender, or the forehead struck or doused during the charge, makes the blast
  misfire and explode at or near the bender.

## Ability ids (fire element, family root `combustion`)
| id | input | behaviour |
|---|---|---|
| `avatarbending:combustion` | PRIMARY, hold | charge 12-15 ticks (0.6-0.75 s): forehead glow + head rings. Release: streak from the forehead to the look target (raycast, max 40 blocks; block or entity hit; else the point at 40). Explosion radius 3.5, strong knockback, damage, sets fire. Long cooldown (about 8 s). |
| `avatarbending:combustion_spark` | MODIFIER | quick weaker shot: short windup (about 6 ticks), explosion radius 1.5, less damage, short cooldown (about 1.5 s). |
| `avatarbending:combustion_barrage` | SHIFT (optional, only if time allows) | 3 shots in a sweeping line. |

Release before the minimum charge does nothing except a short fizzle (no free spam).

## Misfire rule (pure + tested)
- During the charge (not after the release), if the caster takes damage, or water touches the head
  (head in water, rain does NOT count, a water ability hit counts through the damage rule), the charge is
  cancelled and a MISFIRE explosion happens at the caster's head: radius about 1.5-2, it hurts the caster
  too (about a third of the main damage), and the full cooldown is used.
- Pure class `core/fire/CombustionRules` (Minecraft-free): constants and `misfires(boolean charging,
  boolean tookDamage, boolean headInWater)`, damage/radius falloff, charge thresholds. JUnit tests.
- GameTest: a charging caster that is hurt misfires (caster health falls, no explosion at the target,
  the charge ends); a caster that is not hurt hits the target 15 blocks away.

## Blocks and griefing
Block damage only when `mobGriefing` is on, and through the mod's existing grief gate (find how
Lavabending / Leg Forms fire bomb / earth abilities check "may edit world": claim, cap, config). Use
vanilla `Explosion` with `Level.ExplosionInteraction.NONE` when grief is not allowed, else a capped
block interaction. No block damage in GameTests unless the test is about griefing.

## Gate (mirror Lavabending)
- `requiredTier()` = MASTER, element FIRE.
- Pure `core/fire/CombustionLesson` like `LavabendingLesson` (verdicts TEACH, NOT_MASTER, ALREADY_KNOWN;
  optional gate family: none, or Lightning, implementer may choose and must write the ruling).
- Teacher: an ORIGINAL master NPC. Name: **Master Vessa Kaitan** (`npc.avatarbending.name.master_vessa_kaitan`).
  Look: an older Fire Nation hermit-artisan with a plain red-ochre headband over the forehead mark, ash-grey
  robe, soot on the hands. Not any show character. Marked like the lava master
  (`isCombustionMaster()`, `becomeCombustionMaster()`), teaches combustion and nothing else.
  Placed by the Caldera Town roster (SettlementPopulator `Slot` with that master name) or the Sun Warrior
  ruins, whichever exists as a spawn path; ordinary fire masters never teach combustion.
- Scroll: `scroll_combustion` registered in `ElementScrolls` (FIRE, MASTER), rare in an existing fire
  adept/master scroll loot table, in the Fire Nation creative tab (`registry/ModCreativeTabs.java`), model
  + original texture. `CreativeTabsGameTests` and every scroll-count test must stay green (update counts
  only where they count scrolls on purpose, and say so).
- Lang (fire block): `ability.avatarbending.combustion(.desc)`, `_spark`, `_barrage` if built, item name,
  NPC name, refusal messages.

## VFX (VfxRamp ids 50 and 51 ONLY)
- `COMBUSTION_BLAST(50)` mid #f9e144, `COMBUSTION_CORE(51)` core #fef8d1. Add to `VfxRampTest` and the
  exception list in `src/test/java/com/avatarbending/world/earth/LavaLookTest.java`.
- Charge: a bright glow dot on the forehead (third eye) and 2-3 thin concentric rings around the head,
  facing the aim line, plus sparkles. Must read from a side camera.
- Streak: thin fast bright line forehead -> hit point (2-4 ticks).
- Explosion: reuse `FireProjectileVfx.impact` pieces scaled about 4x; total visible ball about 5-7 blocks
  across, yellow, core white-yellow, short smoke after. Must not hide the caster.
- Misfire: same explosion small at the head, with a smoke puff.

## Animation (Player Animator, `assets/avatarbending/player_animation/`)
- `combustion_charge.json`: wide stance, chest out (torso pitched back a little), head forward/up, arms
  low and out. `combustion_release.json`: head snaps forward, small recoil. `combustion_spark.json` may
  reuse the release. Strike beat of each clip equals the constant in `CombustionRules` (there is a
  clip-timing test pattern for lavabending; copy it). The RigAttachment guard test must stay green.

## Sounds (max 3 new cues; sub-task separate)
`combustion_charge` (rising high whine), `combustion_release` (sharp crack/snap), `combustion_explosion`
(big deep fireball boom). Through `build_scripts/generate_fire_sounds.py` with `ELEVENLABS_KEY_VIA_PROXY=1`,
one cue first, never regenerate a cue that succeeded; registered in `FireSounds` + sounds.json, manifest updated.
If generation fails: use vanilla `generic.explode` etc. and report.

## Showcase
Add showcase takes so `build_scripts/showcase/run_showcase.sh combustion` records: a wide side camera,
a target dummy about 15 blocks away (charge glow, streak, full explosion), and a misfire take (something
hurts the caster during the charge). Contact sheets at 10 fps go to `docs/superpowers/evidence/fire/combustion/`.

## Done
`./gradlew test --max-workers=2 -q` and `./gradlew runGameTestServer` green; sheets seen and judged;
merge origin/dev; READY message to the coordinator.
