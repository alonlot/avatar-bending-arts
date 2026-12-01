# Review of lane-air 4B families (opus reviewer, read-only, verified against code)

## Major
1. Air pushes and Yangchen's daze ignore PvP, teams, creative. AirForce.push (AirForce.java ~253-265) has no
   canHarmPlayer/creative/invulnerable check. Callers: AirPull (~107, ~137), AirBlast push channel (~188-194),
   AirShield (~198 close push, ~260 cocoon fling), AirProjectileConstruct (~407: damage()==0 skips the PvP refusal,
   so the levitation sphere still knocks players). YangchenSuffocation (~141-158) seizes any raycast target incl.
   PvP-off players, teammates, creative. Fix: one AirForce.mayAffect(bender, target): Player target needs
   bender.canHarmPlayer(target); skip creative/spectator/invulnerable; call in push() and before the seize (same rule
   as FireBreathConstruct.mayBlind).
2. Aircupressure clears target.invulnerableTime BEFORE the hit is accepted (AirProjectileConstruct ~406): a refused
   hit leaves the target without i-frames; it also resets lastHurt so a following heavy hit lands nearly full. Fix:
   no raw field write; give bullets their own damage type tagged minecraft:bypasses_cooldown (data damage_type +
   tag), or save/restore invulnerableTime and lastHurt around the bullet hit.
3. Aircupressure Catch makes chi from nothing (Aircupressure ~145 refunds 4/bullet; catch costs 3; creative throwers
   pay nothing). Fix: refund at most the catch's own cost per cast (or a per-bullet "chi carried" set at launch, 0 for
   creative); ignore bullets from creative owners and teammates.
4. Air deflects destroy Lightning: AirForce (~313, ~332, ~360) absorb() any FireProjectileConstruct, incl.
   LightningBoltConstruct (and FireBladeDisc, FireDart). Fix: never absorb/redirect LightningBoltConstruct (also in
   canTouch); absorb plain fireballs only (decide for blade disc / dart: deflect not absorb is fine).
5. Avatar State: AirTechnique (~74-76) overwrites the engine's quarter cooldown in Avatar State; AirChannels drainFor
   (~219-224) drains chi in Avatar State though the spec spends none. Fix: skip/scale the re-set and drain 0 when
   ctx.state().avatar().inAvatarState().
6. Levitation can leave an entity floating forever (AirProjectileConstruct carry ~244, releaseCarried ~536): double
   carry records the other sphere's noGravity; no release on /kill or chunk unload. Fix: store original gravity once
   in the carried entity's persistent data, refuse already-carried entities, release in remove(RemovalReason).
## Minor
m1 Levitate/Gather take vehicles/passengers (AirBall ~125, AirPull ~185): reject isVehicle()||isPassenger().
m2 AirStrikes global cap 256 (~256, ~277): add a per-player cap; a dropped strike must not have charged chi (or refund).
m3 Shield/cocoon push the bender's own mount (AirShield ~198, ~260): exclude getRootVehicle() and same-vehicle passengers.
m4 Swipe redirect steals Loyalty tridents (AirForce ~339, ~367 setOwner): keep a ThrownTrident's owner.
m5 Push kills never credited (AirForce.push): on a living push by a player call setLastHurtByPlayer/setLastHurtByMob
   so fall/lava kills give credit, XP, loot and the 4A kill accounting (also when the cast is NON_OFFENSIVE).
m6 Server stop skips channel cleanup (AirChannels ~428-433 clears RUNNING without end(); AirMotion GRANTS never
   cleared): stopAll per online player + AirMotion.forget, clear GRANTS, on server stopping.
m7 AirGuard STEADIED map (~305, ~348) leaks one entry per player: remove on logout and death.
