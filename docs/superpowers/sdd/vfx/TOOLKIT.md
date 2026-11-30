# VFX toolkit: a guide for the element lanes

How to make an ability look spectacular with the VFX engine (branches `vfx-engine`, `vfx-polish`).
Fire is the worked example (`ability/fire/FireLook.java` and the 13 `*Vfx.java` builders). Read
`progress.md` next to this file for the rulings and the measured costs.

## 1. The rule: abilities describe, the client draws

Server code never touches GL. An ability or a construct builds a `VfxSpec` (pure data) and hands it
to its emitter:

```java
ctx.vfx().play(spec);                        // one-shot, world coordinates (from an ability)
vfx().play(spec);                            // one-shot (from a BendingConstruct)
VfxHandle h = vfx().startAnchored(spec);     // held, every position is an OFFSET from the entity
h.update(nextSpec);                          // re-aim / resize (also renews the 10 s lease)
h.stop();                                    // fades out; ALWAYS stop it on every way out
```

A spec has six part lists; use the builder:

| Part | What it is | One-shot | Held (anchored) |
|---|---|---|---|
| `Emitter` | a particle burst over a shape (point, line, cone, sphere, ring) | `baseCount` particles | `baseCount` per client tick (keep 1-6) |
| `Ribbon` | a textured scrolling strip along points, or an anchor trail | lives `lifetimeTicks` | held, fades on stop |
| `HeatSource` | heat haze strength at a point | pulse | settles at its intensity |
| `Mesh` | a volume: orb, cone, shell, wall, ring, crescent, bolt, shockwave, flash | lives `lifetimeTicks` (orbs and rings swell) | drawn by the construct's renderer |
| `Shake` | camera impulse felt within a radius | yes | ignored |
| `Decal` | a mark on the struck block face (scorch, frost, wet, crack) | yes | ignored |

Caps (enforced, fail loudly in GameTests): 32 emitters, 16 ribbons, 16 heat, 16 meshes, 4 shakes,
16 decals per spec.

## 2. Meshes (`primitive/MeshKind`)

```java
VfxSpec.builder()
    // a ball of water at the construct, 0.5 wide, drawn by the construct's renderer
    .mesh(VfxSpec.Mesh.of(MeshKind.ORB, Vec3.ZERO).radius(0.5f).lifetime(4).ramp(VfxRamp.WATER))
    // a cone of air from the hand along the aim, 6 blocks long, 1.5 wide at the end
    .mesh(VfxSpec.Mesh.of(MeshKind.CONE, hand).axis(aim).length(6f).radius(1.5f).lifetime(8).ramp(VfxRamp.VAPOR))
    // a spinning vortex shell (whole sphere = 180 degrees; 90 = a dome)
    .mesh(VfxSpec.Mesh.of(MeshKind.SHELL, Vec3.ZERO).axis(UP).radius(2f).arc(180f).spin(0.5f).lifetime(8).ramp(r))
    // an upright wall facing `normal`, 3 wide (radius = half width), 2.5 tall
    .mesh(VfxSpec.Mesh.of(MeshKind.WALL, base).axis(normal).radius(1.5f).length(2.5f).lifetime(8).ramp(r))
    // a standing ring (one-shot: it races outward from the centre over its life)
    .mesh(VfxSpec.Mesh.of(MeshKind.RING, feet).axis(UP).radius(3.5f).length(2f).lifetime(14).ramp(r))
    // a crescent in the plane normal to `axis`, its middle pointing at `side`; spin = turns/s
    .mesh(VfxSpec.Mesh.of(MeshKind.CRESCENT, centre).axis(planeNormal).side(forward)
          .radius(3f).length(1.2f).arc(120f).lifetime(8).ramp(r))
    // branching lightning, re-jagged every 2 ticks (anchored: it reaches back along the path flown)
    .mesh(VfxSpec.Mesh.of(MeshKind.BOLT, from).axis(to.subtract(from)).length((float) from.distanceTo(to))
          .radius(0.2f).lifetime(8).ramp(VfxRamp.LIGHTNING))
    // impact beats
    .mesh(VfxSpec.Mesh.of(MeshKind.FLASH, point).radius(1.5f).lifetime(5).ramp(r))
    .mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point).axis(faceNormal).radius(2f).length(0.4f).lifetime(7).ramp(r))
    .build();
```

`intensity` (0..4, default 1) brightens a mesh and its bloom. Anchored effects: origins are
offsets; DIRECTIONS are not rotated with the entity, so `update()` the spec to re-aim.

A construct gets the geometry for free once its anchored effect carries meshes: register its
entity type with `ConstructVfxRenderer::new` (fire: `client/ConstructRenderers.java`; water has
`client/water/WaterConstructRenderers.java`, which still uses its own renderer).

## 3. Colour ramps (`primitive/VfxRamp`)

Everything is greyscale art tinted by a ramp, so one sheet serves every element. A ramp is a
`ColorRamp` of stops over a particle's life; meshes take three colours from it (hot = 0.12,
body = 0.5, rim = 0.8 of the ramp). Existing ramps: `FIRE`, `BLUE_FIRE`, `LIGHTNING`, `SMOKE`,
`WATER`, `ICE`, `VAPOR`, `HEALING`, `BLOOD` (water stops live in `primitive/water/WaterRamps`).

Adding one: append an enum constant with a NEW wire id (fire 0-15, water 16-31; earth and air,
pick an unused block of 16 and say so in your ledger) and its stops. The top value band of every
texture turns white-hot in the shader (still tinted 45 %), so design the ramp's 0.12 stop as the
"heart" colour (yellow-white for fire, cyan-white for water, pale grey-green for air...).

## 4. Particle types (`vfx/VfxSprite`)

Use the id in an emitter: `.sprite(VfxSprite.SMOKE.id())`. Each has its own motion:

| Sprite | Look and motion | Light |
|---|---|---|
| `SMOKE` | cartoon puffs that rise, swell and thin; pair with `VfxRamp.SMOKE`, `.emissive(0f)` | lit by the world |
| `EMBER` | tiny glowing flecks drifting up on curl noise, flickering | emissive |
| `SPARK` | streaks stretched along their velocity, falling and bouncing | emissive |
| `FLASH` | a short starburst | emissive |
| `SPRAY` | droplet clusters falling under gravity (water) | lit |
| `MIST` | soft wisps that drift and spread (water, steam, air) | lit |
| `DUST` | earthy puffs that settle (earth, air) | lit |
| `DEBRIS` | tumbling rock chips (earth) | lit |
| `WIND` | curved streaks along their velocity (air) | emissive, faint |

`VfxSpec.FLAME_EMBER` is the 16-frame flame tongue (its frame follows its age). Vanilla
`SimpleParticleType` ids (e.g. `minecraft:splash`) still work for anything else. The art is
generated by `build_scripts/vfx/gen_particles.py` (add a sheet there: a frame function, a
`write_sheet` line, a `VfxSprite` constant, done - the type, its codec and provider register
themselves from the enum).

## 5. Make your element's look like `FireLook`

Write one small class of BEATS your element's abilities share, then build every `*Vfx` from it.
Fire's beats: `windup` (orb + inward embers at the hand), `release` (flash + thrown cone + sparks),
`impact` (flash, swelling orb, sparks, embers, smoke, heat, optional shake), `scorch` (decal +
shockwave in the face's plane), `smokeWisps`. A water version might be:

```java
public final class WaterLook {
    public static VfxSpec.Builder gather(VfxSpec.Builder b, Vec3 hand, float power) {
        return b.mesh(VfxSpec.Mesh.of(MeshKind.ORB, hand).radius(0.15f + 0.2f * power).lifetime(6).ramp(VfxRamp.WATER))
                .emitter(VfxSpec.Emitter.sphere(hand, 0.5f).sprite(VfxSprite.SPRAY.id()).count(6).speed(-0.05f)
                        .lifetime(12).ramp(VfxRamp.WATER).emissive(0f));
    }

    public static VfxSpec.Builder splash(VfxSpec.Builder b, Vec3 point, Vec3 faceNormal, float power, boolean heavy) {
        b.mesh(VfxSpec.Mesh.of(MeshKind.SHOCKWAVE, point).axis(faceNormal).radius(1.5f + power).length(0.5f)
                        .lifetime(8).ramp(VfxRamp.WATER))
                .emitter(VfxSpec.Emitter.sphere(point, 0.2f).sprite(VfxSprite.SPRAY.id()).count(16).speed(0.3f)
                        .lifetime(16).ramp(VfxRamp.WATER).emissive(0f))
                .emitter(VfxSpec.Emitter.sphere(point, 0.4f).sprite(VfxSprite.MIST.id()).count(4).speed(0.03f)
                        .lifetime(30).ramp(VfxRamp.VAPOR).emissive(0f))
                .decal(point, faceNormal, 0.6f, DecalKind.WET, 400);
        if (heavy) b.shake(point, 0.2f + 0.2f * power, 12f);
        return b;
    }
}
```

Checklist that made fire read well on the recorder sheets:
- Every move has the four beats: windup at the hands/feet, release burst, a body in travel (a
  mesh, not just particles), and an impact (flash + debris/sparks + lingering smoke/mist + decal).
- Shapes must be BIG enough to read at 7-10 blocks: projectile orbs 0.3+ radius, ribbons 0.3+ wide,
  crescents 1+ wide. Thin and yellow-white was the first-pass failure everywhere.
- Prefer BODY layers in the ramp's body colour; keep additive glow to small hearts and halos.
- Shake only on heavy moves (0.15 heavy cast, 0.4 big impact) and with a radius (10-28 blocks).
- Keep held emitter counts per tick small (1-6); give meshes the volume instead.
- Test the spec as data (JUnit, see `FireLookTest`, `FireVfxAssert.followsRamp`) and LOOK at it with
  the recorder (`build_scripts/showcase/run_showcase.sh <ability>`), every time.

## 6. Client pieces you might touch

| Class | Role |
|---|---|
| `client/vfx/MeshPainter` | how each `MeshKind` is layered and textured (add a kind here + in `MeshKind`) |
| `client/vfx/VfxDrawQueue` | the frame batch; styles `DECAL`, `BODY`, `SOFT`, `GLOW`, `GLOW_ONLY` |
| `client/vfx/GlowPipeline` | bloom + heat haze (only the mod's emissive geometry blooms) |
| `client/vfx/DecalRenderer`, `CameraShaker`, `DynamicLights` | decals, shake, client-side light blocks |
| `client/vfx/ChargeEmberCue` | the generic windup cue while a key is held (fire: orb; lightning: arcs) |
| `client/vfx/RibbonRenderer` | textured ribbons; the ramp picks flame vs electric strands |

Pure maths (meshes, shake, bloom weights, decal tiles, light picking) is in `primitive/vfx` with
JUnit tests; keep new geometry there so it stays testable without a game.
