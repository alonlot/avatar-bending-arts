# Fight feel: specification (round 3)

Owner request (2026-12-03): "i want the full fighting to feel just like the show with the amazing style of attack
cleanness and vfx".

Sources: three measurement reports in this folder, made from the owner's reference footage (the footage and every
frame stay outside git):
- `fight_feel_fire.md`: 38 beats, 7 fights.
- `fight_feel_water_earth.md`: 39 beats, 8 fights.
- `fight_feel_air_avatar.md`: 36 beats, 8 fights.

Units: 20 ticks = 1 s. 1 body height (bh) = about 1.8 blocks. The show is drawn at about 12 drawings/s, so a single
measurement has an error of about 2 ticks.

## 0. Decisions where the reports disagree

| Topic | Reports | Decision |
|---|---|---|
| Hit-stop (freeze on hit) | Fire and air: none seen. Water/earth: recommends 2-4 ticks, but its own evidence shows only a 1-sample white flash, plus stylised 20-25 tick stills in the Earth Rumble only. | NOT a MUST. Optional client setting `hitStopTicks` (default 0, max 3) that holds caster and target animation poses. No server freeze. |
| Camera shake | All three: barely or never visible on hits. | Shake only for earthquakes, big landings and explosions close to the camera. Every other hit uses flash, not shake. |
| Fire meets water | Fire report: fire dies in 6-10 ticks, no steam. Water report: equal contact gives a head-size steam puff for 7 ticks; fire on ice gives a 30-tick steam cloud. | Bigger mass swallows the smaller with no steam. Equal contact: small steam puff, 7 ticks. Fire on ice: steam cloud, 30 ticks. |

## 1. Rules for all elements (owned by lane-combat-core)

### 1.1 Attack timing
A shared timing table (one entry per ability variant): windup, strike, hold, recovery and cancel point, in two classes.

| Class | Windup | Strike | Hold | Recovery | Cancel into next cast |
|---|---|---|---|---|---|
| Light (jab, kick, crescent, quick water shot) | 3-10 t (fire 6-10) | 2-3 t | 4-6 t | total gap to next attack 8-13 t | after 5 t |
| Heavy (charged blast, big wave, boulder) | 10-18 t (big gathers up to 32 t) | 2-4 t | 4-6 t | gap about 40 t | after hold |
| Ultimate (Avatar moves, lightning, combustion) | 18-60 t, with a visible tell | 2-4 t | 6-10 t | per ability | no |

- The element shows on the strike tick at the latest, with a tell (glow, rising water, lifted rock) during the windup.
  No empty ticks between the pose and the effect.
- Every attack that can hurt has a windup tell of at least 6 ticks, so a dodge is possible (fire report rule 10),
  except light air counters (2-4 t, air report rule 2).
- Input buffer: one cast pressed in the last 4 ticks of a hold or recovery is queued and fires at the cancel point.

### 1.2 Projectile travel
Shots cross a 10-15 block duel gap in 4-8 ticks (1.5-3 blocks/tick). Nothing that a dodge should beat may be
hit-scan (today Water Whip applies its whole path in one tick).

### 1.3 Hit reactions (players and mobs)
| Reaction | When | Motion | Duration |
|---|---|---|---|
| Flinch | light hit | pushed back 0.5-1 block | 15-25 t, interrupts the target's windup |
| Skid | medium hit, or heavy hit on a guarding target | slide 1-3 blocks | about 15 t |
| Knockdown | heavy hit | launch about 0.6-0.9 blocks/t horizontal, 0.4 up; air heavy hits 6-15 blocks | airborne 7-20 t, then roll or slide 10-12 t with dust, down 24-60 t, get-up |
| Trap | ice ring, frozen feet, ice to the neck, pinned to a wall, earth shackles | held | 60-120 t; break-out gives a 12-tick white burst |

For players, the down state means: no casting, slowed movement, a short get-up animation. The duration is
configurable (server config), so PvP servers can shorten it.

### 1.4 Impact flash (replaces most camera shake)
- Target flash: the hit entity renders white for 1-2 ticks on every damaging bending hit.
- Screen flash: a flat bright fill (element colour, mostly white) for 2-7 ticks when a heavy hit lands within
  about 8 blocks of the camera, or when the local player is hit hard. Lightning release: 2 ticks of pure white.
- A client setting can reduce or turn off flashes (accessibility: flashing light).

### 1.5 Clashes
Every bending projectile, stream and wall gets an element, a strength (mass) and a shape class.

| Meeting | Outcome |
|---|---|
| Two shots, about equal strength | both destroyed; two-colour spiky starburst at the meeting point, 10-20 t; 4-tick flash; both casters pushed 1-2 blocks if close |
| Two streams | push struggle 40-55 t; the stronger (charge, chi, skill) wins and continues |
| Strength ratio about 2:1 or more | the bigger swallows the smaller and continues, a little weakened |
| Blue fire meets orange fire | white flash 4-7 t |
| Fire meets water (equal) | small steam puff, 7 t; fire meets ice: steam cloud, 30 t |
| Spin, shield or block meets a shot | the shot splits around the defender; defender slides back 0.3-0.6 block; clears in 7-20 t; counter allowed within 0-10 t |
| Air or water stream held on fire | the fire breaks into embers in 12-17 t |
| Earth wall meets a shot | blocks it; the wall can then be shoved forward as an attack |
| Water meets water (master) | the defender may catch the incoming water and send it back (reuse rule 2.2) |

### 1.6 Visible dodges
The current air evasion is an invisible damage cancel (core/air/Evasion.java). Replace it with real moves:
- All benders: sidestep 0.8-1 block in 4-6 t (double-tap a direction, configurable).
- Air: back-flip in 4-6 t; air leap 3-5 blocks up, 20-32 t in the air. The air passive becomes an occasional
  automatic sidestep with a cooldown, which the player can see.
- A dodge started 0-3 ticks before contact must make the attack miss by 0.5-1 block.

### 1.7 Clean VFX rules
- One solid main shape per attack, 2-4 flat tones plus a darker rim (fire) or a bright edge (water, air).
- At most 3-8 bold sparks or chunks. No clouds of tiny particles.
- Shapes stop or break up fast: air strokes in 2-4 t; fire blooms to 1.5-2x target height in 3-5 t and is gone by
  20-25 t; water splash is 5-10 big blobs gone in 14 t or less, nothing left on the floor; earth: 6-10 chunks
  from a head-size rock, 3-4 slabs from a boulder.
- Dust and smoke: flat two-tone puffs (beige or brown for dust), 10-55 t, never grey particle smoke, except smoke
  from heavy fire hits on the ground.

### 1.8 Proof: duel showcase
No duel scene exists (the npc_fight_* scenes use a pinned dummy). lane-combat-core adds scripted duels of 20-30 s,
recorded at 10 fps from a wide side camera:
fire vs fire (Agni Kai), fire vs water, earth vs air, and the Avatar vs a firebender. The duels are the
acceptance evidence for this whole spec: the reviewer checks timing, reactions, clashes and cleanliness on them.

## 2. Element passes (owned by the element lanes, after their current round)

### 2.1 Fire
- Palette: one solid shape in 4 flat tones plus a darker rim: #fcf7af, #f5d34b, #f8991a, #c14b11, rim #af2809.
  Blue fire: #e0f9fc, #a4f4fc, #59d8f9, #5191ba. Today VfxRamp.FIRE is additive and reads white-hot.
- FireLook.impact sprays 23-48 particles: cut to 3-8 bold sparks plus the bloom.
- Remove empty ticks: charged fire fist (CHARGED_LAUNCH_DELAY_TICKS 8), lightning (STRIKE_SECONDS 0.4),
  the stream's 6-tick gap after release. Fire fist recovery 20 t -> 4-6 t.
- Cadence: jabs every 8-13 t, kicks every 13-15 t with a step forward.

### 2.2 Water
- Water is visible before and after every strike: it rises from the source 5-32 t before the strike (this is the
  owner's SOURCE-DRAW request, already in progress) and coils back onto the bender for 20-40 t, or sets as ice.
- Reuse: the held mass goes from move to move (whip and bullet take it and return it; WaterBullet.java line 93
  discards it today).
- Water Whip: travels, no hit-scan.
- Two speeds: a fast snap (windup 3-10 t) next to the big gathers.
- Traps end fights: ice ring, frozen feet, ice to the neck, wall pin; freeze reads in 2-4 t.

### 2.3 Earth
- Start from the ground: a knee raise and stomp (5-10 t), the rock comes out in 1-2 t, hovers 10-22 t, launches in
  2-3 t. Feet stay planted during the strike.
- Debris and dust per 1.7. Spikes, ridges and pillars stay as terrain that fighters can ride or climb.
- Knockback today is 0.45-0.6 (EarthFists.PUNCH_KNOCKBACK, RockColumn.LAUNCH_BASE): use the 1.3 reactions.

### 2.4 Air
- 1-3 strokes per attack, hard edge, one tone plus a bright edge. Crescent 0.9-1.3 blocks long, lives 3-5 t.
  The big blast is one tube up to 16 blocks long, visible for about 17 t. Today the cocoon has dozens of lines, each
  blade has 4-5 stacked arcs, and Air Bomb leaves grey smoke.
- A ground gust throws a V of flat beige dust on both sides of its path, for 10-20 t.
- Faster: counters land 2-4 t after input; air crescents can repeat every 5 t (Air Blades cooldown is 24 t today);
  release clips under 1.0 s, with the cancel point from 1.1.

### 2.5 Avatar
- Switch elements in 4 ticks or less, with no menu, during the Avatar State (coordinate with lane-ability-ui:
  the bending bar can hold one slot per element while in the Avatar State).
- Fire ring, air loop and rocks orbit together; the Avatar flies inside the sphere.
- Big moves: 25-60 t windup, then control of the target (carry about 58 t, pin about 50 t).

## 3. Order of work
1. lane-combat-core builds 1.1-1.6 and 1.8 as shared code (timing table, reactions, flash, clash registry, dodge,
   duel scenes), with the current abilities wired in where the change is mechanical.
   VfxRamp ids 52-55 are reserved for it.
2. Each element lane applies section 2 for its element after its current show round, using the core API, and
   proves the result on the duel sheets.
3. The coordinator reviews every duel sheet at 10 fps before a merge.
