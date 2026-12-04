# lane-combat-core: brief

Spec: `SPEC.md` sections 0 and 1 (this folder). Numbers and sources: `fight_feel_fire.md`,
`fight_feel_water_earth.md`, `fight_feel_air_avatar.md`. Code map: `docs/superpowers/HANDOFF.md`.
Branch `lane-combat-core` from `dev` 41fe07fe. Section 2 (per-element look and timing) belongs to the element
lanes: this lane does not restyle element VFX. It builds shared systems and wires abilities in only where the edit is
mechanical (one or two lines per file), because lane-show-fire, -water, -earth, -air, lane-combustion and
lane-ability-ui edit ability files at the same time.

## Package layout

- Pure logic: `com.avatarbending.core.combat` (no Minecraft types where possible; unit tests in
  `src/test/java/com/avatarbending/core/combat/`).
- Forge glue (server): `com.avatarbending.server.combat`.
- Client glue: `com.avatarbending.client.combat`.
- Config: `com.avatarbending.config.CombatConfig` (SERVER spec) and the client flags in a new
  `com.avatarbending.vfx.CombatClientConfig` (CLIENT spec, common package, no client imports, same pattern as
  `VfxConfig`).
- Network: new messages appended at the END of `network/Net.java`.
- VfxRamp ids 52-55 only (see "VFX ids"). Add them to the exception list in `LavaLookTest` and to `VfxRampTest`.

## Tasks

### T1 Timing table, input buffer, cancel points (SPEC 1.1)
- `AttackTiming` record: windup, strike, hold, recovery, cancelAfter, class (LIGHT, HEAVY, ULTIMATE). Validation
  per class from the SPEC table (unit-tested; out-of-range entries are listed as known deviations, not rejected,
  because the element lanes fix them in section 2).
- `AttackTimingTable`: one entry per ability id. Register every ability with its CURRENT values (read them from
  the ability code: windup delays, cooldowns). Abilities with no entry are not gated.
- `CastBuffer` (pure): after a fired cast the player is committed until the cancel point (`castTick +
  windup + strike + hold` for heavy, `castTick + 5` for light, never for ultimate until its recovery ends).
  A press during the lock is dropped, except a press in the last 4 ticks before the cancel point: it is queued
  (one slot, newest wins) and fires on the cancel tick.
- Glue: the gate lives in the PLAYER INPUT path (`CUseAbilityPacket.release`), not in `AbilityCaster.cast`, so
  NPCs and GameTests that call the caster directly keep their behaviour. A server tick handler fires queued casts.
- Lock and queue must clear on death, logout and dimension change.

### T2 Shake policy (SPEC 0)
- `ShakePolicy` (pure): admits only earthquakes, big landings and explosions close to the camera. Survey every
  `new VfxSpec.Shake` / `.shake(` caller (about 50) and tabulate strength and radius per caller in the progress
  file. Prefer a central rule in `CameraShaker.impulse` (thresholds on strength/radius) over edits in element files.
  If a threshold cannot separate the cases, add an optional `kind` to `VfxSpec.Shake` with a default that is
  filtered out, and set the kind only at the earthquake / landing / explosion call sites.

### T3 Hit reactions (SPEC 1.3)
- `HitReaction` pure: kinds FLINCH, SKID, KNOCKDOWN, TRAP; classification from damage, a heavy flag, the
  target's guard state and the element (air heavy hits throw farther); motion vectors and phase lengths from the
  SPEC table; the knockdown phases AIRBORNE (7-20 t) -> SLIDE (10-12 t, dust) -> DOWN (24-60 t, server config,
  default 40) -> GETUP (about 10 t).
- `ReactionState` per entity (players and mobs) on the server; a sync packet to every tracking client so the
  pose animates. Flinch interrupts a windup (clear the charge start, stop the charge loop). Down: no casting
  (`AbilityCaster.canAct` and the NPC caster), slowed movement (attribute modifier, removed on get-up), get-up
  animation. Trap: held 60-120 t, break-out gives a 12-tick white burst. API:
  `HitReactions.apply(target, kind, from, element)` and `HitReactions.trap(target, ticks)`.
- Central wiring: a damage event handler for the six bending damage types picks the reaction from the damage
  when no ability marked one. It must not double the knockback an ability already applied: flinch and skid only
  top the push up to the minimum distance; knockdown replaces the velocity.
- Client: players use new player_animation clips (flinch, knockdown fall, ground roll, get-up); mobs get a pose
  transform (tilt back on flinch, lie flat while down, rise on get-up). Flat beige two-tone dust on the slide.
- Server config `CombatConfig`: downTicks (24-60, default 40), knockdown enabled for players (PvP).

### T4 Flash (SPEC 1.4) and hit-stop (SPEC 0)
- Target flash: the hit entity renders white for 2 ticks on every damaging bending hit (server packet ->
  client). Suggested method without mixins: in `RenderLivingEvent.Pre`, cancel and re-render through the same
  renderer with a wrapped `MultiBufferSource` whose vertex consumers force the white overlay coordinates
  (re-entrancy guard). Must work on players (playerAnimator rig) and mobs.
- Screen flash: flat fill, element colour (mostly white), 2-7 t, when a heavy hit lands within 8 blocks of the
  camera or the local player is hit hard; lightning release 2 t pure white (expose `ScreenFlash.trigger` for the
  fire lane).
- Client config: `flashStrength` (0.0-1.0, default 1.0; 0 = off) and `hitStopTicks` (0-3, default 0). Hit-stop
  holds the caster and target animation poses on the client only. No server freeze.

### T5 Clashes (SPEC 1.5)
- Pure `ClashResolver`: input two `ClashBody` (element, strength, shape SHOT / STREAM / WALL / SHIELD / SPIN,
  flags blue fire, ice), output an outcome (BOTH_DESTROYED, STRUGGLE, SWALLOW, SPLIT, BLOCK, EMBERS, STEAM_PUFF,
  STEAM_CLOUD, WHITE_FLASH, CATCH) with durations and the winner. One unit test per table row and per section 0
  fire-vs-water rule.
- `ClashRegistry` (server, per level): live constructs register a body, a position supplier, a radius and
  callbacks (destroy, weaken, split, push back). A tick handler finds overlapping pairs of different owners and
  applies the outcome. Stream struggle 40-55 t; the stronger continues.
- Wiring: tag the existing projectile, stream and wall constructs with one register call each.
- VFX per SPEC 1.7: two-colour spiky starburst 10-20 t, 4-tick flash, steam puff 7 t / cloud 30 t, embers.

### T6 Visible dodges (SPEC 1.6)
- Sidestep for every bender: double-tap left/right/back (window configurable on the client, default 6 t),
  0.8-1 block in 4-6 t, short cooldown, animation clip. Air: back-flip (4-6 t) and air leap (3-5 blocks up,
  20-32 t airborne; reuse `ability/air/AirLeap` motion if it fits).
- Replace the invisible air evasion: `Evasion` decides as before, but a DODGE outcome now performs a visible
  automatic sidestep (motion + clip) with a cooldown; WHIFF stays a melee-only miss. Keep the existing
  AirPassives GameTests meaningful; update them only where the behaviour changes on purpose.
- A dodge started 0-3 ticks before contact makes a travelling attack miss by 0.5-1 block (GameTest).

### T7 No hit-scan (SPEC 1.2)
- Audit every damaging ability that applies its whole path in one tick; list them in the progress file.
- Provide `TravelPath` (pure): advance a segment 1.5-3 blocks/tick and report what it crossed per tick.
- Water Whip conversion is also SPEC 2.2 (lane-show-water). Convert only if the edit is small; otherwise list it.

### T8 Clean VFX helpers (SPEC 1.7)
- `CleanVfx` helpers: bold sparks (clamped 3-8), flat two-tone puffs (beige/brown dust, 10-55 t), lifetimes
  capped per element rule. Used by T3/T5/T6 effects. No element restyle.

### T9 Duel showcase (SPEC 1.8)
- `showcase/DuelScenes.java`: four scripted 20-30 s duels from a wide side camera: Agni Kai (fire vs fire,
  original characters), fire vs water, earth vs air, Avatar vs firebender. Each shows attacks, one clash, one
  block or split, one dodge, one knockdown with get-up. Recorded with `build_scripts/showcase/run_showcase.sh`,
  10 fps contact sheets committed to `docs/superpowers/evidence/fight-feel/` (JPEG q80, width <= 1600).

## VFX ids
52 CLASH_FLASH (white core, starburst and break-out burst), 53 STEAM (flat white-grey puff), 54 DUST_LIGHT
(beige), 55 DUST_DARK (brown rim of the dust puff).

## Sounds
At most 3 new cues (clash burst, body-hit thud, get-up), only if no existing cue fits. Generated once through the
existing pipeline with `ELEVENLABS_KEY_VIA_PROXY=1`; never print or commit keys.

## Process
- Coding by sub-agents; the lane session plans and reviews. One Gradle build at a time (lock file
  `/tmp/claude-0/s/290672373712/scratchpad/gradle.lock` through `flock`).
- `./gradlew test --max-workers=2 -q` and `./gradlew runGameTestServer` green before READY. GameTests for
  reactions, clashes and dodges. Never weaken a test.
- Merge `origin/dev` (no rebase) right before READY.

Ruling C-1: the cast lock lives in the player input path only. Cost if wrong: NPC duels have no cadence limit
(their own AI timers already space casts).
Ruling C-2: reactions are chosen centrally from bending damage, abilities may override. Cost if wrong: some
abilities get a weaker or stronger reaction than the show until their lane marks them.
