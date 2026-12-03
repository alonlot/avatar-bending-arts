# Camera shake survey (T2, SPEC section 0)

Rule: the camera shakes only for earthquakes, big landings and explosions close to the camera. Every other hit uses
the flash (T4), not shake.

Every `VfxSpec.Builder.shake(...)` / `new VfxSpec.Shake(...)` caller in `src/main` (lines as of this commit,
`src/main/java/com/avatarbending/` prefix dropped). Strength 0..1, radius in blocks. `p` is the ability power or
charge 0..1.

## Why a threshold on strength/radius cannot do it

Hits and events overlap: a charged fire impact is 0.18-0.48 at radius 10-20, an air bomb blast is 0.2-0.65 at 8+r, a
lightning strike 0.45-0.75 at 28, a heavy boulder impact 0.08-0.38 at 5-15, an earth wave slam 0.15-0.45 at 9-18.
No cut on strength or radius separates the first group from the second. So `VfxSpec.Shake` carries a `kind`
(`HIT` default, `EARTHQUAKE`, `LANDING`, `EXPLOSION`), encoded as one extra byte per shake in `VfxSpecCodec` (an
unknown id reads as `HIT`). `ShakePolicy` (`primitive/vfx`) is applied in `CameraShaker.impulse`:

| Kind | Min strength | Reach (also capped by the impulse radius) |
|---|---|---|
| HIT | never | 0 |
| EARTHQUAKE | 0.15 | 40 blocks |
| LANDING | 0.20 | 16 blocks |
| EXPLOSION | 0.20 | 24 blocks |

Kind is set only at the 11 call sites marked below (a one-token edit each).

## Table

| File:line | Strength | Radius | Event | Kind |
|---|---|---|---|---|
| world/earth/LavabendingVfx.java:204 | 0.15 | 20 | lava eruption at the foot | HIT |
| world/earth/LavabendingVfx.java:332 | 0.15 | 16 | lava moat strike | HIT |
| world/earth/DustCloudVfx.java:59 | 0.08+0.02n | 7 | dust stamp (stomp step) | HIT |
| world/earth/DustCloudVfx.java:74 | 0.10 | 8 | dust billow | HIT |
| world/earth/EarthLook.java:187 | 0.08+0.30m (clamped) | 5+10m | thrown rock impact (by mass) | HIT |
| world/earth/EarthLook.java:216 | stompShake(p) | 6+8p | earth stomp by the bender's weight | LANDING |
| world/earth/EarthLook.java:236 | 0.55+0.3p | 14 | meteor fall landing | LANDING |
| world/earth/EarthLook.java:300 | 0.14 | 8 | earth billow | HIT |
| world/earth/EarthWaveVfx.java:265 | by speed | 7 | travelling wave rumble | HIT |
| world/earth/EarthWaveVfx.java:270 | 0.07 | 5 | wave grind rumble | HIT |
| world/earth/EarthWaveVfx.java:280 | 0.15+0.3p | 9+9p | earth wave slam | LANDING |
| world/earth/MetalbendingVfx.java:77 | 0.12+0.15p | 9 | metal strike (by mass) | HIT |
| world/earth/MetalbendingVfx.java:138 | 0.15+0.2p | 10 | heavy metal impact | HIT |
| avatar/AvatarStateVfx.java:58 | 0.45 | 24 | Avatar State awakening burst | EXPLOSION |
| ability/earth/EarthquakeStompVfx.java:108 | 0.29-0.46 | 14+2r (max 40) | the quake itself | EARTHQUAKE |
| ability/earth/EarthquakeStompVfx.java:171 | 0.20 | 14 | fissure end | EARTHQUAKE |
| ability/earth/EarthquakeStompVfx.java:209 | hold ramp | 8 | tremble while charging | HIT |
| ability/earth/EarthquakeStompVfx.java:245 | 0.5-0.8 | 24 | earth bomb slam | EXPLOSION |
| ability/earth/RockColumnVfx.java:199 | by height | 10+2h | column erupts | HIT |
| ability/earth/RockColumnVfx.java:205 | 0.16 | 8 | column shoves a target | HIT |
| ability/earth/SandSpoutVfx.java:102 | 0.08 | 6 | sand compaction | HIT |
| ability/earth/SandSpoutVfx.java:113 | 0.25 | 10 | sand spout impact | HIT |
| ability/earth/EarthGauntletVfx.java:156 | 0.2 / 0.4 (both) | 6 / 10 | gauntlet punch impact | HIT |
| ability/earth/EarthGauntletVfx.java:181 | 0.08 | 4 | earth writing glyph | HIT |
| ability/fire/FireLook.java:64 | 0.18+0.3p | 10+10p | heavy fire impact | HIT |
| ability/fire/FlameChargeVfx.java:45 | 0.2 | 10 | flame charge launch | HIT |
| ability/fire/FlameChargeVfx.java:97 | 0.15 | 8 | flame charge impact | HIT |
| ability/fire/FlameChargeVfx.java:130 | 0.22 | 10 | flame charge recoil | HIT |
| ability/fire/FireWhipVfx.java:249 | 0.08+0.1p | 8 | whip crack | HIT |
| ability/fire/BlazingRingVfx.java:79 | 0.2 | 12 | blazing ring sweep | HIT |
| ability/fire/LegFormsVfx.java:70 | 0.15 | 10 | leg forms spiral | HIT |
| ability/fire/LegFormsVfx.java:93 | 0.15 | 10 | dropkick landing | HIT |
| ability/fire/LegFormsVfx.java:150 | 0.3 | 12 | fire bomb blast | EXPLOSION |
| ability/fire/LightningVfx.java:77 | 0.12+0.1p | 8 | lightning cast at the hand | HIT |
| ability/fire/LightningVfx.java:138 | 0.45+0.3p | 28 | lightning strike impact | EXPLOSION |
| ability/fire/LightningVfx.java:239 | 0.12 | 6 | lightning absorbed at the belly | HIT |
| ability/fire/JetPropulsionVfx.java:47 | 0.18 | 10 | jet liftoff | HIT |
| ability/air/AirAreaVfx.java:105 | 0.2+0.3p (+0.15 sphere) | 8+r | air bomb blast | EXPLOSION |
| ability/air/AirAreaVfx.java:244 | 0.12+0.1p | r+4 | twisting breath | HIT |
| ability/air/AirAreaVfx.java:335 | 0.1+0.2p | 10 | concussive wake release | HIT |
| ability/water/WaterLook.java:107 | 0.16+0.2p | 12+10p | heavy water splash | HIT |
| ability/water/WaterLook.java:132 | 0.18+0.22p | 12+10p | heavy ice shatter | HIT |
| ability/water/WaterWardVfx.java:233 | 0.28 | 16 | ice wall rises | HIT |
| showcase/AvatarAwakenScene.java:133 | 0.25 | 12 | showcase awakening burst | EXPLOSION |

43 call sites; 11 now carry an event kind, 32 stay `HIT` and no longer move the camera. Not call sites:
`VfxSpec.java` (the record and builder), `VfxSpecCodec.java` (wire), `CameraShaker.java` (the single consumer, via
`ClientVfxHandler`).

Judgement calls a lane may revisit by adding one token at the site: the lava eruption (0.15 is below the
explosion minimum anyway), rock column eruption and the earth wave rumble (ground effects that are not earthquakes
in the show).
