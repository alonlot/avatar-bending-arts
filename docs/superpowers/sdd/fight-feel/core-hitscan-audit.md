# Hit-scan audit (T7, SPEC 1.2)

Question: which damaging abilities apply their whole path or area in a single tick, so a dodge cannot beat them.
Method: every `.hurt(` / construct-damage site under `ability/` and `world/` was traced back to the tick it runs in
and to how the target is chosen (grep of `Targeting.raycastEntity / cone / sphere`, `getEntitiesOfClass`, then a read
of each caller). Lines are as of this commit, prefix `src/main/java/com/avatarbending/` dropped. "Beat" is the
release clip strike delay (`Abilities.ANIMATIONS.strikeTicks`), which delays the hit but does not make it travel.

Pure helper for the conversion: `core.combat.timing.TravelPath` (front advancing 1.5-3 blocks/tick, segment per tick).
Nothing was converted here; the element lanes own the abilities.

## A. Real hit-scan at range: convert (a dodge must beat these)

| # | Ability | File:line | What happens in one tick | Range | Suggested conversion |
|---|---|---|---|---|---|
| 1 | Water Whip (crack + body sweep) | ability/water/WaterWhip.java:120-141, 153-171 | Raycast picks the target, the crack hits it and `sweepBody` hurts everything along the whole path, same tick | 6-10 | Advance a `TravelPath` along `path`; hurt what the front crosses each tick (about 3 ticks at 3 b/t); re-check the target box at the front |
| 2 | Water Whip ice variant (haul) | ability/water/WaterWhip.java:181-186 | Raycast then hurt plus haul on the cast tick | 12 | Same: front travels, the hit and haul land when it reaches the target's current box |
| 3 | Fire Stream | ability/fire/FireStream.java:158-176 | `struckCreatures` sweeps the whole jet (muzzle to range end) and hurts every creature in it at once | 14 (26 charged) | Jet front travels at 2-3 b/t, hurt on the tick the front reaches each creature (up to 5-10 ticks), the flame already draws as a moving ribbon |
| 4 | Ice Spear spike | ability/water/IceSpear.java:135, 189-191 | Ice columns placed and the target hurt and launched on the cast tick at the raycast point | 24 | Erupt the columns in a line toward the aim point at the front speed; hurt the target when its column erupts, only if it is still on it |
| 5 | Rock Column (erupt) | ability/earth/RockColumn.java:129, 284-296 | Raycast target (16), column rises under it and hurts and launches it on the cast/beat tick | 16 | Hurt only if the target is still over the base when the column peaks; a 6 tick eruption tell already exists on the VFX, tie damage to its last tick |
| 6 | Plantbending seize | ability/water/Plantbending.java:124, 137-139 | Target picked by raycast on the cast tick; the squeeze lands on the beat on that target wherever it went (alive check only) | 16 | Re-check range and line to the vines at the beat; miss if the target left the vine radius |

## B. Area pulses around the caster or a point: acceptable with a tell, list only

Instant sphere or box damage at the strike beat. A dodge is leaving the radius or jumping during the windup. They
need the SPEC windup tell (6+ ticks) rather than a front, except where noted.

| Ability | File:line | Radius | Note |
|---|---|---|---|
| Earthquake Stomp | ability/earth/EarthquakeStomp.java:172-177 | stomp radius (only `onGround` targets) | jump dodges it, keep; the fissure variant (264-267) already travels per cell |
| Earth Bomb slam | ability/earth/EarthquakeStompEarthBomb.java:91 (construct damage) | impact point | thrown projectile, travels |
| Blazing Ring sweep | ability/fire/BlazingRing.java:160-170 | `BlazingRingMath.SWEEP_RADIUS` | kick sweep at the beat; fine with the tell |
| Leg Forms spiral | ability/fire/LegForms.java:188 | 2.5 | melee-radius PBAoE |
| Leg Forms fire bomb | ability/fire/LegFormsFireBomb.java:134 | 3.0 | thrown at a point, instant burst; keep |
| Air Bomb | ability/air/AirBomb.java:158 | by charge | ball travels first, burst at the end |
| Meteor Fall landing | world/earth/MeteorFallBehaviour.java:99 | `RADIUS` | lands after a fall, area on landing; keep |
| Summon the Storm | world/earth/SummonTheStormBehaviour.java:54 | `STORM_RADIUS` | repeated pulses, keep |
| Ice Breath cone | ability/water/IceBreath.java:104-105 | 6 blocks, 25 deg | short cone, effectively melee |

## C. Melee at the strike beat (reach 2.5-4): not hit-scan in the SPEC sense

Flame Knives (ability/fire/FlameKnives.java:75, reach 3.5), Fire Blade arc (ability/fire/FireBlade.java:127-139, 4.0),
Leg Forms somersault (ability/fire/LegForms.java:151) and dropkick (ability/fire/LegFormsDropkick.java:70), Ice Claws
rake (ability/water/IceClaws.java:99, 3.5), Earth Gauntlet punch (ability/earth/EarthGauntlet.java:128-136, reach
after a 5 tick strike delay), Water Whip kick (ability/water/WaterWhip.java:243-258, 1 block sweep).

## D. Already travelling (checked, no action)

Fire Fists, Fireball Barrage, Flame Charge projectiles (entity/fire/FireProjectileConstruct, per-tick movement);
Lightning (ability/fire/Lightning.java:122-132, `FireProjectileConstruct` at `LightningCurve.SPEED`); Fire Breathing
(`FireBreathConstruct`, cone over time); Fire Blade disc (24 range, a construct); all air projectiles
(AirBlast, AirBall, AirSwipe, AirBlades, Aircupressure, ConcussiveWake: `AirProjectileConstruct`); all earth rock
throws (EarthFists, Metalbending hurl, Sand Spout compaction, Mire mudbending, Rock Gloves: `EarthBlockConstruct.damage`);
Water Bullet, Phase Change shots, Ice Claws darts, Ice Spear discs (`WaterProjectileConstruct`);
Metalbending Creeping Metal (ability/earth/MetalbendingCreepingMetal.java:110-114: ripple travels, the target is
hurt only if it is still at the end cell); Earthquake fissure (EarthquakeStomp.java:263-267) and Rock Column ground
shift (RockColumn.java:399-406): hurt per cell as the front passes.

## Not verified

- The truncated part of the grep output for fire/air `Targeting.*` callers was re-read only for the damaging sites;
  support abilities (Healing, Air Pull, Breath of Wind push, Seismic Sense) were not audited for damage.
- Ranges quoted are the constants in the `*Rules` / `*Curve` classes at this commit.
