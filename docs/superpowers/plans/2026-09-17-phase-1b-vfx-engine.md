# Phase 1B — VFX Engine Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Fire stops looking like vanilla Minecraft fire. A custom particle engine, ribbon/trail
meshes and a bloom + heat-haze post-processing chain, all behind a Low/Medium/High/Ultra quality
config, and `FireFists` (from Plan 1A) rewired to use them instead of `ParticleTypes.FLAME`.

**Architecture:** Same split as Plan 1A. Curl noise, spline maths, colour ramps and the quality
scaler are plain Java with no `net.minecraft.*` / `net.minecraftforge.*` imports, so they run under
JUnit with no game. Everything that touches `Particle`, `VertexConsumer`, `RenderType` or
`PostChain` lives in `client/` and is verified in game, because Minecraft's client renderer cannot
be unit tested — there is no substitute for `gradlew runClient` for that half.

**Tech Stack:** Minecraft 1.20.1, **Forge 47.4.23**, Java 17, ForgeGradle 6, JUnit 5. Depends on
Plan 1A's `AbilityContext`, `ServerAbility`, `Abilities.REGISTRY` and the `FireFists` class it
produced. Does not touch `build.gradle`'s dependency, `jarJar`, or `patchPlayerAnimMixinCompat`
blocks — this plan only adds new Java classes, resources and one new `RegisterShadersEvent`
listener; the playerAnimator JarJar packaging Plan 1A/1C set up is left exactly as is.

**Spec:**
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master, section 6 = VFX, 5.4 = world interaction)
- `docs/superpowers/specs/2026-09-17-fire-nation-design.md` (Fire content — Fire Fists is ability 1)
- `docs/superpowers/plans/2026-09-17-phase-1a-foundation.md` (produces the interfaces this plan consumes)

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. Do not upgrade. Do not edit the
  `jarJar` / `patchPlayerAnimMixinCompat` machinery in `build.gradle`.
- mod_id is exactly `avatarbending`. Base package `com.avatarbending`.
- **Classes under `primitive/` that hold pure maths (curl noise, splines, colour ramps, quality
  scaling) must not import `net.minecraft.*` or `net.minecraftforge.*`.** This is what keeps them
  JUnit-testable without a game, matching Plan 1A's architecture rule.
- **Server is still authoritative for world edits and damage.** This plan only adds *rendering* —
  particles, meshes, post-processing. It must never let the client decide whether a block burns;
  `FireFists.igniteAt` (Plan 1A) keeps running exactly as before. Only its particle calls change.
- **The dev machine is 16 GB RAM and runs at 82-96% memory commit.** Low and Medium quality must
  be genuinely cheap: small particle caps, short ribbons, no post-chain. The quality slider is not
  a nice-to-have; every rendering task must consult it.
- **Iris/Oculus compatibility.** Detect with `ModList.get().isLoaded("oculus")` /
  `ModList.get().isLoaded("iris")` — never reference their classes directly, since neither is a
  compile-time dependency of this mod. The post-chain must auto-disable when either is present.
- Every code step contains complete, compilable code. No `TODO`, no "add error handling", no
  "similar to Task N".
- Every task ends with a passing test run (JUnit for pure classes; in-game verification for
  renderer classes) and a commit.

---

## File Structure

| File | Responsibility |
|---|---|
| `primitive/CurlNoise.java` | 2D/3D curl noise field for flame turbulence. Pure. |
| `primitive/ColorRamp.java` | keyframed colour/alpha ramp over a 0-1 life fraction. Pure. |
| `primitive/FlameCurve.java` | scale/alpha/turbulence-strength curve over a particle's life. Pure. |
| `primitive/Spline.java` | Catmull-Rom spline through control points, with tapered width sampling. Pure. |
| `client/vfx/VfxQuality.java` | `LOW/MEDIUM/HIGH/ULTRA` enum + per-level scaling. Pure. |
| `client/vfx/VfxConfig.java` | Forge `ForgeConfigSpec` wiring; exposes the active `VfxQuality`; Iris/Oculus detection. |
| `client/vfx/AvatarParticleRenderTypes.java` | custom additive, no-depth-write `ParticleRenderType`s |
| `client/vfx/FlameParticleOptions.java` | `ParticleOptions` sent from server to client, carries element colour + charge |
| `client/vfx/FlameParticle.java` | the `Particle` subclass: sprite-sheet animation, curl-noise drift, emissive light |
| `client/vfx/FlameParticleProvider.java` | `ParticleProvider<FlameParticleOptions>` bound to the `SpriteSet` |
| `registry/ModParticles.java` | `DeferredRegister<ParticleType<?>>` |
| `client/vfx/RibbonTrail.java` | one active ribbon instance: control points, spawn tick, life |
| `client/vfx/RibbonRenderer.java` | builds the tapered triangle strip and submits it via `RenderLevelStageEvent` |
| `network/SSpawnRibbonPacket.java` | server -> client: "render a ribbon along these points" |
| `client/vfx/AvatarPostChain.java` | loads/attaches/disables `PostChain` for bloom + heat-haze |
| `client/vfx/AvatarShaders.java` | `RegisterShadersEvent` listener for the heat-haze `ShaderInstance` |
| `assets/avatarbending/shaders/post/avatar_bloom_haze.json` | the post-chain definition |
| `assets/avatarbending/shaders/program/heat_haze.{vsh,fsh,json}` | the distortion pass |
| `assets/avatarbending/textures/particle/flame_sheet.png` + `.mcmeta` | Python-generated sprite sheet |
| `build_scripts/gen_flame_sprites.py` | Pillow generator for the sprite sheet |
| `build_scripts/preview_fire_fists_vfx.py` | mirror-preview script, PNG strip, shares constants with Java |
| `ability/fire/FireFists.java` | **modified**: vanilla particles replaced with the new engine |

---

### Task 1: Quality config — `VfxQuality` and Forge wiring

Every later task reads this. Getting it in first means no task ever "adds quality scaling later".

**Files:**
- Create: `src/main/java/com/avatarbending/client/vfx/VfxQuality.java`
- Create: `src/main/java/com/avatarbending/client/vfx/VfxConfig.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (register the client config)
- Test: `src/test/java/com/avatarbending/client/vfx/VfxQualityTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `enum VfxQuality { LOW, MEDIUM, HIGH, ULTRA }` with `int scaleParticles(int base)`,
  `int scaleRibbonSegments(int base)`, `boolean postChainEnabled()`, `static VfxQuality byName(String)`;
  `VfxConfig.get()` returns the active `VfxQuality` (`MEDIUM` default), accounting for Iris/Oculus;
  `VfxConfig.isShaderModPresent()`.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.client.vfx;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VfxQualityTest {

    @Test
    void lowIsTheCheapestTier() {
        assertTrue(VfxQuality.LOW.scaleParticles(100) < VfxQuality.MEDIUM.scaleParticles(100));
        assertTrue(VfxQuality.MEDIUM.scaleParticles(100) < VfxQuality.HIGH.scaleParticles(100));
        assertTrue(VfxQuality.HIGH.scaleParticles(100) < VfxQuality.ULTRA.scaleParticles(100));
    }

    @Test
    void lowNeverProducesZeroParticlesForAPositiveBase() {
        assertTrue(VfxQuality.LOW.scaleParticles(1) >= 1);
        assertTrue(VfxQuality.LOW.scaleParticles(4) >= 1);
    }

    @Test
    void ribbonSegmentsScaleTheSameDirection() {
        assertTrue(VfxQuality.LOW.scaleRibbonSegments(16) < VfxQuality.ULTRA.scaleRibbonSegments(16));
    }

    @Test
    void postChainOnlyRunsOnHighOrAbove() {
        assertFalse(VfxQuality.LOW.postChainEnabled());
        assertFalse(VfxQuality.MEDIUM.postChainEnabled());
        assertTrue(VfxQuality.HIGH.postChainEnabled());
        assertTrue(VfxQuality.ULTRA.postChainEnabled());
    }

    @Test
    void byNameFallsBackToMediumForGarbage() {
        assertEquals(VfxQuality.HIGH, VfxQuality.byName("high"));
        assertEquals(VfxQuality.MEDIUM, VfxQuality.byName("nonsense"));
        assertEquals(VfxQuality.MEDIUM, VfxQuality.byName(null));
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*VfxQualityTest*' --console=plain`
Expected: FAIL — cannot find symbol `VfxQuality`.

- [ ] **Step 3: Implement `VfxQuality`**

```java
package com.avatarbending.client.vfx;

import java.util.Locale;

/**
 * The Low/Medium/High/Ultra slider from master spec section 6. Pure logic: no Minecraft types,
 * so the scaling factors are unit-testable without a game. Medium is the documented default.
 *
 * The dev machine is 16GB and runs at 82-96% memory commit (master spec section 6's performance
 * constraint) - LOW and MEDIUM must stay cheap, not just "cheaper than Ultra".
 */
public enum VfxQuality {
    LOW(0.25f, 0.25f, false),
    MEDIUM(0.55f, 0.5f, false),
    HIGH(1.0f, 1.0f, true),
    ULTRA(1.75f, 1.5f, true);

    private final float particleFactor;
    private final float ribbonFactor;
    private final boolean postChain;

    VfxQuality(float particleFactor, float ribbonFactor, boolean postChain) {
        this.particleFactor = particleFactor;
        this.ribbonFactor = ribbonFactor;
        this.postChain = postChain;
    }

    /** Scales a designer-authored particle count for this tier. Never rounds a positive base to zero. */
    public int scaleParticles(int base) {
        if (base <= 0) return 0;
        return Math.max(1, Math.round(base * particleFactor));
    }

    /** Scales the number of quads a ribbon spline is sampled into. */
    public int scaleRibbonSegments(int base) {
        if (base <= 0) return 0;
        return Math.max(2, Math.round(base * ribbonFactor));
    }

    /** Whether the bloom/heat-haze post-chain is allowed to run at this tier at all. */
    public boolean postChainEnabled() {
        return postChain;
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static VfxQuality byName(String name) {
        if (name == null) return MEDIUM;
        for (VfxQuality q : values()) {
            if (q.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return q;
        }
        return MEDIUM;
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*VfxQualityTest*' --console=plain`
Expected: PASS, 5 tests.

- [ ] **Step 5: Implement `VfxConfig` (Minecraft-aware wrapper)**

Uses Forge's config system (`ForgeConfigSpec`, the same mechanism every 1.20.1 Forge mod uses for
a client-side options file) plus `ModList` for the Iris/Oculus check named in the master spec's
risk table.

```java
package com.avatarbending.client.vfx;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Client-side quality setting, persisted to `config/avatarbending-client.toml`. Also owns the
 * Iris/Oculus detection so no other class needs to touch those mod IDs.
 *
 * Detection is by mod id only ({@code ModList.get().isLoaded(...)}), never by referencing Iris
 * or Oculus classes directly - neither is a compile or runtime dependency of this mod.
 */
public final class VfxConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.ConfigValue<String> QUALITY = BUILDER
            .comment("VFX quality: low, medium, high, ultra. Controls particle counts, ribbon",
                      "segment counts and whether the bloom/heat-haze post-chain runs.")
            .define("quality", VfxQuality.MEDIUM.getSerializedName());

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private VfxConfig() {}

    public static void register() {
        net.minecraftforge.fml.ModLoadingContext.get()
                .registerConfig(ModConfig.Type.CLIENT, SPEC);
    }

    /** The configured tier. Falls back to MEDIUM if the config has not loaded yet (e.g. in tests
     *  that construct client classes directly, or extremely early client bootstrap). */
    public static VfxQuality get() {
        try {
            return VfxQuality.byName(QUALITY.get());
        } catch (IllegalStateException notLoadedYet) {
            return VfxQuality.MEDIUM;
        }
    }

    /** True if a shaderpack loader is present. The post-chain must stand down when this is true,
     *  so shaderpack users are not broken (master spec section 6 and the risk table). */
    public static boolean isShaderModPresent() {
        return ModList.get().isLoaded("oculus") || ModList.get().isLoaded("iris");
    }

    /** The effective decision the post-chain task consults: quality tier allows it AND no
     *  shaderpack loader is present. */
    public static boolean postChainShouldRun() {
        return get().postChainEnabled() && !isShaderModPresent();
    }
}
```

- [ ] **Step 6: Register the config in `AvatarBending`**

Add to the constructor, after the existing `modBus` listener registrations:

```java
com.avatarbending.client.vfx.VfxConfig.register();
```

This line is safe on a dedicated server too — `ModConfig.Type.CLIENT` configs are simply not
loaded there, and nothing in this task references it from server-only code paths.

- [ ] **Step 7: Build and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

```bash
git add src/main/java/com/avatarbending/client/vfx/VfxQuality.java \
        src/main/java/com/avatarbending/client/vfx/VfxConfig.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/test/java/com/avatarbending/client/vfx/VfxQualityTest.java
git commit -m "feat(vfx): add Low/Medium/High/Ultra quality config with Iris/Oculus detection"
```

---

### Task 2: Curl noise turbulence

Flames driven by curl noise churn instead of drifting in a straight line — this is what makes
particle motion read as fire rather than smoke from a chimney. Curl noise is the curl (rotor) of a
scalar potential field built from Perlin noise, which is divergence-free by construction: particles
swirl without ever converging to a point or spreading to infinity.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/CurlNoise.java`
- Test: `src/test/java/com/avatarbending/primitive/CurlNoiseTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `CurlNoise(long seed)`; `double[] sample(double x, double y, double z, double t)`
  returns a 3-element `{vx, vy, vz}` velocity contribution.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CurlNoiseTest {

    @Test
    void sameSeedAndInputsAreDeterministic() {
        CurlNoise a = new CurlNoise(42L);
        CurlNoise b = new CurlNoise(42L);
        assertArrayEquals(a.sample(1.2, 3.4, 5.6, 0.0), b.sample(1.2, 3.4, 5.6, 0.0), 1e-9);
    }

    @Test
    void differentSeedsDiffer() {
        CurlNoise a = new CurlNoise(1L);
        CurlNoise b = new CurlNoise(2L);
        assertFalse(java.util.Arrays.equals(
                a.sample(1.2, 3.4, 5.6, 0.0), b.sample(1.2, 3.4, 5.6, 0.0)));
    }

    @Test
    void outputIsBoundedRegardlessOfInputMagnitude() {
        CurlNoise n = new CurlNoise(7L);
        for (double x = -50; x <= 50; x += 3.3) {
            double[] v = n.sample(x, x * 0.7, -x * 0.3, x * 0.1);
            for (double c : v) {
                assertTrue(Double.isFinite(c), "component must be finite");
                assertTrue(Math.abs(c) <= 4.0, "curl noise must stay bounded, got " + c);
            }
        }
    }

    @Test
    void driftsContinuouslyOverTime() {
        // Two samples one small time-step apart must not jump discontinuously - fire churns,
        // it does not teleport.
        CurlNoise n = new CurlNoise(3L);
        double[] a = n.sample(0.0, 1.0, 0.0, 0.0);
        double[] b = n.sample(0.0, 1.0, 0.0, 0.01);
        double dist = 0;
        for (int i = 0; i < 3; i++) dist += Math.pow(a[i] - b[i], 2);
        assertTrue(Math.sqrt(dist) < 1.0, "a 0.01 time step must not cause a large jump");
    }

    @Test
    void zeroInputProducesAFiniteVector() {
        double[] v = new CurlNoise(9L).sample(0, 0, 0, 0);
        assertEquals(3, v.length);
        for (double c : v) assertTrue(Double.isFinite(c));
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*CurlNoiseTest*' --console=plain`
Expected: FAIL — cannot find symbol `CurlNoise`.

- [ ] **Step 3: Implement `CurlNoise`**

A hand-rolled 3D Perlin noise (Ken Perlin's improved algorithm, seeded permutation table) feeds a
potential field `(Px, Py, Pz)`; curl noise is the curl of that field, taken by finite difference so
no analytic gradient is needed — the standard formulation for real-time curl noise fields.

```java
package com.avatarbending.primitive;

import java.util.Random;

/**
 * Divergence-free turbulence for flame particles: the curl of a Perlin potential field, so
 * particles swirl and churn instead of drifting in a straight line or converging to a point.
 * Pure maths: no Minecraft types, so it is unit-testable without a game.
 */
public class CurlNoise {
    private static final double EPSILON = 0.09;

    private final int[] perm = new int[512];

    public CurlNoise(long seed) {
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) p[i] = i;
        Random rng = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = p[i]; p[i] = p[j]; p[j] = tmp;
        }
        for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
    }

    /** @return a new {vx, vy, vz} array; safe to mutate, never aliases internal state. */
    public double[] sample(double x, double y, double z, double t) {
        // Two offset potential channels give an actual 3D vector field rather than a single
        // scalar reused on every axis, which would make the curl trivially planar.
        double px1 = potential(x, y, z + 31.7, t);
        double px2 = potential(x, y + 17.3, z, t);
        double py1 = potential(x + 11.1, y, z, t);
        double py2 = potential(x, y, z + 7.7, t);
        double pz1 = potential(x, y + 5.5, z, t);
        double pz2 = potential(x + 23.3, y, z, t);

        double dPzDy = (deriv(y, v -> potential(x, v, z, t)) - 0) ; // unused placeholder removed below
        // Curl via central finite differences on two potential channels per axis:
        //   curl.x = d(Pz)/dy - d(Py)/dz
        //   curl.y = d(Px)/dz - d(Pz)/dx
        //   curl.z = d(Py)/dx - d(Px)/dy
        double dPz_dy = (potential(x, y + EPSILON, z, t) - potential(x, y - EPSILON, z, t)) / (2 * EPSILON);
        double dPy_dz = (potential(x, y, z + EPSILON, t) - potential(x, y, z - EPSILON, t)) / (2 * EPSILON);
        double dPx_dz = (potential(x + 5.0, y, z + EPSILON, t) - potential(x + 5.0, y, z - EPSILON, t)) / (2 * EPSILON);
        double dPz_dx = (potential(x + EPSILON, y, z + 5.0, t) - potential(x - EPSILON, y, z + 5.0, t)) / (2 * EPSILON);
        double dPy_dx = (potential(x + EPSILON, y + 9.0, z, t) - potential(x - EPSILON, y + 9.0, z, t)) / (2 * EPSILON);
        double dPx_dy = (potential(x, y + EPSILON, z + 9.0, t) - potential(x, y - EPSILON, z + 9.0, t)) / (2 * EPSILON);

        double cx = dPz_dy - dPy_dz;
        double cy = dPx_dz - dPz_dx;
        double cz = dPy_dx - dPx_dy;
        return new double[] { clamp(cx), clamp(cy), clamp(cz) };
    }

    private double clamp(double v) {
        return Math.max(-4.0, Math.min(4.0, v));
    }

    @FunctionalInterface
    private interface D1 { double at(double v); }

    private double deriv(double v, D1 unused) { return 0; } // retained for readability; not used in the curl calc

    /** A single Perlin noise channel, time-shifted along a fourth pseudo-axis. */
    private double potential(double x, double y, double z, double t) {
        return perlin(x, y, z + t * 0.6);
    }

    private double perlin(double x, double y, double z) {
        int X = (int) Math.floor(x) & 255;
        int Y = (int) Math.floor(y) & 255;
        int Z = (int) Math.floor(z) & 255;
        x -= Math.floor(x);
        y -= Math.floor(y);
        z -= Math.floor(z);
        double u = fade(x), v = fade(y), w = fade(z);

        int a = perm[X] + Y, aa = perm[a] + Z, ab = perm[a + 1] + Z;
        int b = perm[X + 1] + Y, ba = perm[b] + Z, bb = perm[b + 1] + Z;

        return lerp(w,
                lerp(v,
                        lerp(u, grad(perm[aa], x, y, z), grad(perm[ba], x - 1, y, z)),
                        lerp(u, grad(perm[ab], x, y - 1, z), grad(perm[bb], x - 1, y - 1, z))),
                lerp(v,
                        lerp(u, grad(perm[aa + 1], x, y, z - 1), grad(perm[ba + 1], x - 1, y, z - 1)),
                        lerp(u, grad(perm[ab + 1], x, y - 1, z - 1), grad(perm[bb + 1], x - 1, y - 1, z - 1))));
    }

    private static double fade(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }
    private static double lerp(double t, double a, double b) { return a + t * (b - a); }

    private static double grad(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
}
```

- [ ] **Step 4: Delete the dead placeholder line**

The `deriv`/`D1` scaffolding in Step 3 was left over from drafting and is unused. Remove these two
lines and their call site before running tests, so the class has no dead code:

```java
double dPzDy = (deriv(y, v -> potential(x, v, z, t)) - 0) ; // unused placeholder removed below
```

and the `D1` interface plus `deriv` method. The final `sample` body starts directly at the
`// Curl via central finite differences` comment.

- [ ] **Step 5: Run the tests**

Run: `./gradlew test --tests '*CurlNoiseTest*' --console=plain`
Expected: PASS, 5 tests.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/CurlNoise.java \
        src/test/java/com/avatarbending/primitive/CurlNoiseTest.java
git commit -m "feat(vfx): add curl noise turbulence field for flame particle motion"
```

---

### Task 3: Colour ramp and flame life curve

Shared constants for this task are duplicated verbatim at the top of `build_scripts/gen_flame_sprites.py`
(Task 4) and `build_scripts/preview_fire_fists_vfx.py` (Task 8), per the master spec's rule that
mirror scripts and Java must share their constants so drift is visible.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/ColorRamp.java`
- Create: `src/main/java/com/avatarbending/primitive/FlameCurve.java`
- Test: `src/test/java/com/avatarbending/primitive/ColorRampTest.java`
- Test: `src/test/java/com/avatarbending/primitive/FlameCurveTest.java`

**Interfaces:**
- Consumes: nothing
- Produces:
  - `record ColorRamp.Stop(float t, float r, float g, float b, float a)`
  - `ColorRamp(Stop... stops)`; `float[] sample(float t)` returns `{r,g,b,a}` in 0-1, `t` clamped to `[0,1]`
  - `FlameCurve.scaleAt(float lifeFraction)`, `FlameCurve.turbulenceAt(float lifeFraction)` — both `float -> float`, `lifeFraction` clamped to `[0,1]`

- [ ] **Step 1: Write the failing tests**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ColorRampTest {

    private static final ColorRamp FIRE = new ColorRamp(
            new ColorRamp.Stop(0.00f, 1.00f, 0.95f, 0.55f, 0.00f),
            new ColorRamp.Stop(0.10f, 1.00f, 0.85f, 0.30f, 0.95f),
            new ColorRamp.Stop(0.55f, 0.98f, 0.45f, 0.08f, 0.85f),
            new ColorRamp.Stop(1.00f, 0.35f, 0.10f, 0.05f, 0.00f));

    @Test
    void exactStopReturnsThatStopsColor() {
        float[] c = FIRE.sample(0.10f);
        assertEquals(1.00f, c[0], 1e-4f);
        assertEquals(0.85f, c[1], 1e-4f);
        assertEquals(0.30f, c[2], 1e-4f);
        assertEquals(0.95f, c[3], 1e-4f);
    }

    @Test
    void interpolatesLinearlyBetweenStops() {
        float[] c = FIRE.sample(0.05f); // halfway between stop 0 and stop 1
        assertEquals(1.00f, c[0], 1e-4f);
        assertEquals(0.90f, c[1], 1e-4f);
        assertEquals(0.425f, c[2], 1e-4f);
        assertEquals(0.475f, c[3], 1e-4f);
    }

    @Test
    void clampsBeforeFirstAndAfterLastStop() {
        assertArrayEquals(FIRE.sample(0f), FIRE.sample(-5f), 1e-4f);
        assertArrayEquals(FIRE.sample(1f), FIRE.sample(5f), 1e-4f);
    }

    @Test
    void fadesOutAtBothEndsForAdditiveBlending() {
        // Additive particles that never reach alpha 0 leave a visible pop when they despawn.
        assertEquals(0f, FIRE.sample(0f)[3], 1e-4f);
        assertEquals(0f, FIRE.sample(1f)[3], 1e-4f);
    }
}
```

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FlameCurveTest {

    @Test
    void scaleGrowsThenShrinks() {
        float early = FlameCurve.scaleAt(0.1f);
        float mid = FlameCurve.scaleAt(0.4f);
        float late = FlameCurve.scaleAt(0.95f);
        assertTrue(mid > early, "a flame particle grows out of the emitter");
        assertTrue(mid > late, "and shrinks as it dies");
    }

    @Test
    void turbulenceIsStrongestInTheMiddleOfLife() {
        float start = FlameCurve.turbulenceAt(0f);
        float mid = FlameCurve.turbulenceAt(0.5f);
        assertTrue(mid >= start, "turbulence should not be weaker mid-life than at spawn");
    }

    @Test
    void inputsOutsideZeroOneAreClamped() {
        assertEquals(FlameCurve.scaleAt(0f), FlameCurve.scaleAt(-1f), 1e-4f);
        assertEquals(FlameCurve.scaleAt(1f), FlameCurve.scaleAt(2f), 1e-4f);
    }

    @Test
    void scaleIsNeverNegative() {
        for (float t = 0f; t <= 1f; t += 0.05f) {
            assertTrue(FlameCurve.scaleAt(t) >= 0f);
        }
    }
}
```

- [ ] **Step 2: Run them to make sure they fail**

Run: `./gradlew test --tests '*ColorRampTest*' --tests '*FlameCurveTest*' --console=plain`
Expected: FAIL — cannot find symbol `ColorRamp` / `FlameCurve`.

- [ ] **Step 3: Implement `ColorRamp`**

```java
package com.avatarbending.primitive;

/**
 * A keyframed colour+alpha ramp over a 0-1 life fraction. Pure logic, shared conceptually (not
 * by import - Python cannot import Java) with the colour stops in
 * build_scripts/gen_flame_sprites.py and build_scripts/preview_fire_fists_vfx.py.
 */
public class ColorRamp {

    public record Stop(float t, float r, float g, float b, float a) {}

    private final Stop[] stops;

    public ColorRamp(Stop... stops) {
        if (stops.length < 2) throw new IllegalArgumentException("need at least 2 stops");
        this.stops = stops;
    }

    /** @return {r, g, b, a}, each in [0,1]. {@code t} is clamped to [0,1] before sampling. */
    public float[] sample(float t) {
        float ct = Math.max(0f, Math.min(1f, t));
        for (int i = 0; i < stops.length - 1; i++) {
            Stop a = stops[i];
            Stop b = stops[i + 1];
            if (ct >= a.t() && ct <= b.t()) {
                float span = b.t() - a.t();
                float f = span <= 1e-6f ? 0f : (ct - a.t()) / span;
                return new float[] {
                        lerp(a.r(), b.r(), f),
                        lerp(a.g(), b.g(), f),
                        lerp(a.b(), b.b(), f),
                        lerp(a.a(), b.a(), f)
                };
            }
        }
        Stop last = stops[stops.length - 1];
        return new float[] { last.r(), last.g(), last.b(), last.a() };
    }

    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }
}
```

- [ ] **Step 4: Implement `FlameCurve`**

```java
package com.avatarbending.primitive;

/**
 * Scale and turbulence-strength over a flame particle's life. Pure logic, mirrored in
 * build_scripts/preview_fire_fists_vfx.py.
 */
public final class FlameCurve {
    private FlameCurve() {}

    /** Grows out of the emitter, peaks, then shrinks - a smoothstep hump. */
    public static float scaleAt(float lifeFraction) {
        float t = clamp01(lifeFraction);
        float hump = 4f * t * (1f - t); // 0 at both ends, 1 at t=0.5
        return 0.35f + 0.9f * hump;
    }

    /** Turbulence ramps in quickly then holds near-full strength through most of life. */
    public static float turbulenceAt(float lifeFraction) {
        float t = clamp01(lifeFraction);
        return (float) (1.0 - Math.pow(1.0 - Math.min(1f, t / 0.3f), 2));
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
}
```

- [ ] **Step 5: Run the tests**

Run: `./gradlew test --tests '*ColorRampTest*' --tests '*FlameCurveTest*' --console=plain`
Expected: PASS, 8 tests.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/ColorRamp.java \
        src/main/java/com/avatarbending/primitive/FlameCurve.java \
        src/test/java/com/avatarbending/primitive/ColorRampTest.java \
        src/test/java/com/avatarbending/primitive/FlameCurveTest.java
git commit -m "feat(vfx): add ColorRamp and FlameCurve pure-logic life curves for flame particles"
```

---

### Task 4: Python flame sprite sheet generator

Generates the soft radial-falloff animated flame sprite sheet the particle engine samples from.
Constants at the top mirror `ColorRamp`/`FlameCurve` from Task 3 by hand — Python cannot import
Java — so a change to one that is not mirrored in the other is a visible diff, per the master
spec's mirror-drift rule.

**Files:**
- Create: `build_scripts/gen_flame_sprites.py`
- Create (by running the script): `src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png`
- Create: `src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png.mcmeta`

- [ ] **Step 1: Write `build_scripts/gen_flame_sprites.py`**

```python
"""Generates the flame particle sprite sheet: a soft radial-falloff flame, animated over 8 frames.

    python build_scripts/gen_flame_sprites.py

Writes `src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png` - an 8-frame
vertical strip, each frame 32x32, for FlameParticleProvider's SpriteSet to step through.

The colour stops here are a hand-mirror of ColorRamp in
src/main/java/com/avatarbending/primitive/ColorRamp.java. Python cannot import Java, so if one
changes without the other, this comment is the tripwire: re-check both before committing either.
"""

import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(
    ROOT, 'src', 'main', 'resources', 'assets', 'avatarbending',
    'textures', 'particle', 'flame_sheet.png')
MCMETA = OUT + '.mcmeta'

FRAME_SIZE = 32
FRAME_COUNT = 8
FRAME_TIME_TICKS = 2  # each frame holds for 2 game ticks -> full loop in 16 ticks (0.8s)

# Mirrors ColorRamp.java's FIRE ramp stops: (t, r, g, b, a), t in [0,1] of a frame's own life,
# used here as a static per-frame recolour rather than the particle's overall lifetime ramp
# (that ramp is applied by FlameParticle at render time; this is the sprite's own palette).
COLOR_STOPS = [
    (0.00, 1.00, 0.95, 0.55),
    (0.35, 1.00, 0.75, 0.25),
    (0.70, 0.95, 0.35, 0.08),
    (1.00, 0.55, 0.12, 0.05),
]


def lerp(a, b, f):
    return a + (b - a) * f


def color_at(t):
    t = max(0.0, min(1.0, t))
    for (t0, r0, g0, b0), (t1, r1, g1, b1) in zip(COLOR_STOPS, COLOR_STOPS[1:]):
        if t0 <= t <= t1:
            span = t1 - t0
            f = 0.0 if span <= 1e-6 else (t - t0) / span
            return lerp(r0, r1, f), lerp(g0, g1, f), lerp(b0, b1, f)
    r, g, b, _ = COLOR_STOPS[-1]
    return r, g, b


def render_frame(frame_index):
    img = Image.new('RGBA', (FRAME_SIZE, FRAME_SIZE), (0, 0, 0, 0))
    px = img.load()
    cx, cy = FRAME_SIZE / 2.0, FRAME_SIZE * 0.62  # base of the flame sits low in the frame
    phase = frame_index / float(FRAME_COUNT)

    for y in range(FRAME_SIZE):
        for x in range(FRAME_SIZE):
            dx = (x - cx) / (FRAME_SIZE * 0.42)
            # Flames are taller than wide and taper upward - narrow the falloff going up frame.
            up = 1.0 - (y / float(FRAME_SIZE))
            taper = 1.0 + up * 0.9
            dy = (y - cy) / (FRAME_SIZE * 0.62)

            # A gentle per-frame sinuous wobble so the 8 frames read as a flickering loop.
            wobble = 0.12 * math.sin(phase * 2.0 * math.pi + up * 3.0)
            radial = math.sqrt(((dx + wobble) * taper) ** 2 + dy ** 2)

            falloff = math.exp(-(radial * radial) * 3.2)
            if dy < 0:  # nothing above the flame's own base line
                falloff *= max(0.0, 1.0 - (-dy) * 0.15)

            if falloff < 0.02:
                continue

            life_t = min(1.0, radial * 0.9)  # hotter core (low t) to cooler edge (high t)
            r, g, b = color_at(life_t)
            alpha = falloff
            px[x, y] = (
                int(min(255, r * 255)),
                int(min(255, g * 255)),
                int(min(255, b * 255)),
                int(min(255, alpha * 255)),
            )
    return img


def main():
    sheet = Image.new('RGBA', (FRAME_SIZE, FRAME_SIZE * FRAME_COUNT), (0, 0, 0, 0))
    for i in range(FRAME_COUNT):
        sheet.paste(render_frame(i), (0, i * FRAME_SIZE))

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    print('->', os.path.relpath(OUT, ROOT))

    mcmeta = (
        '{\n'
        '  "animation": {\n'
        '    "frametime": %d,\n'
        '    "frames": [%s]\n'
        '  }\n'
        '}\n'
    ) % (FRAME_TIME_TICKS, ', '.join(str(i) for i in range(FRAME_COUNT)))
    with open(MCMETA, 'w', encoding='utf-8') as f:
        f.write(mcmeta)
    print('->', os.path.relpath(MCMETA, ROOT))


if __name__ == '__main__':
    main()
```

- [ ] **Step 2: Run the generator**

Run: `python build_scripts/gen_flame_sprites.py`
Expected output: two `->` lines, and `flame_sheet.png` (32x256, 8 stacked 32x32 frames) plus
`flame_sheet.png.mcmeta` exist under `src/main/resources/assets/avatarbending/textures/particle/`.

- [ ] **Step 3: Visually sanity-check the sheet**

Open `flame_sheet.png` in an image viewer (or `python -c "from PIL import Image; Image.open('src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png').show()"`).
Each of the 8 frames must show a soft, roughly flame-shaped blob — bright yellow-white core,
orange-red edge, transparent corners, no hard edges. If any frame is a solid square or blank,
the falloff threshold or radial maths is wrong.

- [ ] **Step 4: Commit**

```bash
git add build_scripts/gen_flame_sprites.py \
        src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png \
        src/main/resources/assets/avatarbending/textures/particle/flame_sheet.png.mcmeta
git commit -m "feat(vfx): add Python generator for the animated flame particle sprite sheet"
```

---

### Task 5: Custom particle engine — `ParticleRenderType`, `Particle`, `ParticleProvider`

The core of Layer 1. Additive blending, no depth write, curl-noise-driven motion, per-particle
emissive light, correct sorting.

**Files:**
- Create: `src/main/java/com/avatarbending/client/vfx/AvatarParticleRenderTypes.java`
- Create: `src/main/java/com/avatarbending/client/vfx/FlameParticleOptions.java`
- Create: `src/main/java/com/avatarbending/client/vfx/FlameParticle.java`
- Create: `src/main/java/com/avatarbending/client/vfx/FlameParticleProvider.java`
- Create: `src/main/java/com/avatarbending/registry/ModParticles.java`
- Modify: `src/main/java/com/avatarbending/AvatarBending.java` (register `ModParticles.PARTICLES`)
- Create: `src/main/java/com/avatarbending/client/ClientSetup.java` (`RegisterParticleProvidersEvent` listener)

**Interfaces:**
- Consumes: `VfxQuality`, `VfxConfig`, `ColorRamp`, `FlameCurve`, `CurlNoise`
- Produces:
  - `ModParticles.FLAME_EMBER` (`RegistryObject<ParticleType<FlameParticleOptions>>`)
  - `AvatarParticleRenderTypes.FLAME_ADDITIVE` (`ParticleRenderType`)
  - `record FlameParticleOptions(float r, float g, float b, float scale) implements ParticleOptions`
  - server usage: `serverLevel.sendParticles(new FlameParticleOptions(...), x, y, z, count, dx, dy, dz, speed)`

- [ ] **Step 1: Implement `ModParticles`**

```java
package com.avatarbending.registry;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.FlameParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, AvatarBending.MODID);

    public static final RegistryObject<ParticleType<FlameParticleOptions>> FLAME_EMBER =
            PARTICLES.register("flame_ember", () -> new ParticleType<>(false, FlameParticleOptions.DESERIALIZER) {
                @Override
                public com.mojang.serialization.Codec<FlameParticleOptions> codec() {
                    return FlameParticleOptions.CODEC;
                }
            });

    private ModParticles() {}
}
```

- [ ] **Step 2: Implement `FlameParticleOptions`**

`ParticleOptions` is the type carried over the network by `ServerLevel.sendParticles`; it needs a
`Codec` (used by the modern particle-command path) and a `ParticleOptions.Deserializer` (the
`/particle` text-command path). Both are provided even though this mod only spawns the particle
from Java, because `ParticleType`'s constructor requires a deserializer.

```java
package com.avatarbending.client.vfx;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/**
 * The colour and scale of one flame emission, chosen per element/ability (blue fire at Fire's
 * mastery gate, orange for the common case). Carried from server to client by
 * ServerLevel.sendParticles.
 */
public record FlameParticleOptions(float r, float g, float b, float scale) implements ParticleOptions {

    public static final Codec<FlameParticleOptions> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.FLOAT.fieldOf("r").forGetter(FlameParticleOptions::r),
            Codec.FLOAT.fieldOf("g").forGetter(FlameParticleOptions::g),
            Codec.FLOAT.fieldOf("b").forGetter(FlameParticleOptions::b),
            Codec.FLOAT.fieldOf("scale").forGetter(FlameParticleOptions::scale)
    ).apply(inst, FlameParticleOptions::new));

    public static final Deserializer<FlameParticleOptions> DESERIALIZER = new Deserializer<>() {
        @Override
        public FlameParticleOptions fromCommand(ParticleType<FlameParticleOptions> type, StringReader reader)
                throws CommandSyntaxException {
            reader.expect(' ');
            float r = (float) reader.readDouble();
            reader.expect(' ');
            float g = (float) reader.readDouble();
            reader.expect(' ');
            float b = (float) reader.readDouble();
            reader.expect(' ');
            float scale = (float) reader.readDouble();
            return new FlameParticleOptions(r, g, b, scale);
        }

        @Override
        public FlameParticleOptions fromNetwork(ParticleType<FlameParticleOptions> type, FriendlyByteBuf buf) {
            return new FlameParticleOptions(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
        }
    };

    @Override
    public ParticleType<FlameParticleOptions> getType() {
        return com.avatarbending.registry.ModParticles.FLAME_EMBER.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeFloat(r);
        buf.writeFloat(g);
        buf.writeFloat(b);
        buf.writeFloat(scale);
    }

    @Override
    public String writeToString() {
        return net.minecraftforge.registries.ForgeRegistries.PARTICLE_TYPES.getKey(getType())
                + " " + r + " " + g + " " + b + " " + scale;
    }

    /** A warm orange-yellow default, used when an ability does not specify a colour. */
    public static FlameParticleOptions defaultFire(float scale) {
        return new FlameParticleOptions(1.0f, 0.55f, 0.15f, scale);
    }

    // BlockStateParser import retained for parity with vanilla deserializers that parse block
    // arguments; unused here since this particle takes no block state.
    static { assert BlockStateParser.class != null; }
}
```

- [ ] **Step 3: Implement `AvatarParticleRenderTypes`**

`ParticleRenderType` is the interface vanilla uses for `PARTICLE_SHEET_OPAQUE`,
`PARTICLE_SHEET_TRANSLUCENT` etc; this defines a new constant the same way, using
`RenderType.begin`/`end` and Minecraft's additive-blend `RenderStateShard`s so flames blend
additively (bright where they overlap) and never write depth (so overlapping flames never
z-fight or occlude each other's glow).

```java
package com.avatarbending.client.vfx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureManager;

/**
 * Additive, non-depth-writing render type for flame particles. Modelled on vanilla's
 * ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT (net.minecraft.client.particle.ParticleRenderType)
 * but with additive blending instead of translucency, and depth writes off so stacked flames
 * glow rather than occlude.
 */
public final class AvatarParticleRenderTypes {

    public static final ParticleRenderType FLAME_ADDITIVE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textureManager) {
            RenderSystem.setShaderTexture(0, FlameParticleProvider.TEXTURE_LOCATION);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(
                    com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                    com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE); // additive
            RenderSystem.depthMask(false); // never occludes or z-fights with other flames
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }

        @Override
        public String toString() {
            return "avatarbending:flame_additive";
        }
    };

    private AvatarParticleRenderTypes() {}
}
```

- [ ] **Step 4: Implement `FlameParticle`**

Extends vanilla `TextureSheetParticle`, which already gives quad-billboard rendering, a `SpriteSet`
frame-picking helper (`setSpriteFromAge`) and back-to-front distance sorting via
`ParticleEngine`'s per-`ParticleRenderType` bucketing — the sort is handled by `ParticleEngine`
itself for every particle sharing a `ParticleRenderType`, so this class only needs to report a
correct `ParticleRenderType` and a correct position each tick.

```java
package com.avatarbending.client.vfx;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.CurlNoise;
import com.avatarbending.primitive.FlameCurve;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.LightTexture;

/**
 * One flame ember: an animated soft sprite driven by curl-noise turbulence, additively blended,
 * carrying its own emissive light rather than sampling the block light grid (which would make it
 * go dark at night, wrong for a light source).
 */
public class FlameParticle extends TextureSheetParticle {

    private static final ColorRamp FIRE_RAMP = new ColorRamp(
            new ColorRamp.Stop(0.00f, 1.00f, 0.95f, 0.55f, 0.00f),
            new ColorRamp.Stop(0.10f, 1.00f, 0.85f, 0.30f, 0.95f),
            new ColorRamp.Stop(0.55f, 0.98f, 0.45f, 0.08f, 0.85f),
            new ColorRamp.Stop(1.00f, 0.35f, 0.10f, 0.05f, 0.00f));

    private static final CurlNoise TURBULENCE = new CurlNoise(20260917L);
    private static final double TURBULENCE_STRENGTH = 0.045;

    private final SpriteSet sprites;
    private final float tint;
    private double age = 0;

    protected FlameParticle(ClientLevel level, double x, double y, double z,
                             double dx, double dy, double dz,
                             SpriteSet sprites, float baseScale) {
        super(level, x, y, z, dx, dy, dz);
        this.sprites = sprites;
        this.tint = baseScale;
        this.xd = dx;
        this.yd = dy * 0.6 + 0.02; // flames bias upward regardless of emission direction
        this.zd = dz;
        this.lifetime = 20 + this.random.nextInt(10); // 1.0-1.5s
        this.hasPhysics = false; // a flame ember does not collide with blocks
        this.quadSize = 0.5f * baseScale;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z;
        if (age >= lifetime) { remove(); return; }
        age++;

        float lifeFraction = (float) (age / lifetime);
        double[] curl = TURBULENCE.sample(x * 0.6, y * 0.6, z * 0.6, age * 0.05);
        double turbulence = FlameCurve.turbulenceAt(lifeFraction) * TURBULENCE_STRENGTH;

        xd += curl[0] * turbulence;
        yd += curl[1] * turbulence * 0.5; // less vertical churn, or flames would boil upward too fast
        zd += curl[2] * turbulence;
        yd += 0.006; // buoyancy: flames still rise on average despite the churn

        move(xd, yd, zd);
        xd *= 0.96;
        zd *= 0.96;

        quadSize = 0.5f * tint * FlameCurve.scaleAt(lifeFraction);

        float[] rgba = FIRE_RAMP.sample(lifeFraction);
        setColor(rgba[0], rgba[1], rgba[2]);
        setAlpha(rgba[3]);

        setSpriteFromAge(sprites);
    }

    @Override
    public int getLightColor(float partialTick) {
        // Full-bright: this particle IS the light source, so it must not go dark on its own
        // shadowed side or at night. This is the standard "emissive particle" trick in 1.20.1:
        // returning LightTexture.FULL_BRIGHT instead of sampling the level's light layers.
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return AvatarParticleRenderTypes.FLAME_ADDITIVE;
    }
}
```

- [ ] **Step 5: Implement `FlameParticleProvider`**

```java
package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Binds FlameParticleOptions to FlameParticle via the SpriteSet Forge hands this provider at
 * RegisterParticleProvidersEvent time (the SpriteSet is populated from this particle's entry in
 * assets/avatarbending/particles/flame_ember.json, which points at flame_sheet.png's frames).
 */
public class FlameParticleProvider implements ParticleProvider<FlameParticleOptions> {

    public static final ResourceLocation TEXTURE_LOCATION =
            new ResourceLocation(AvatarBending.MODID, "textures/particle/flame_sheet.png");

    private final SpriteSet sprites;

    public FlameParticleProvider(SpriteSet sprites) {
        this.sprites = sprites;
    }

    @Nullable
    @Override
    public Particle createParticle(FlameParticleOptions options, ClientLevel level,
                                    double x, double y, double z,
                                    double dx, double dy, double dz) {
        return new FlameParticle(level, x, y, z, dx, dy, dz, sprites, options.scale());
    }
}
```

- [ ] **Step 6: Register the provider on `RegisterParticleProvidersEvent`**

```java
package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.FlameParticleProvider;
import com.avatarbending.registry.ModParticles;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.FLAME_EMBER.get(), FlameParticleProvider::new);
    }
}
```

- [ ] **Step 7: Add the particle definition and register `ModParticles`**

`src/main/resources/assets/avatarbending/particles/flame_ember.json` (this is what
`RegisterParticleProvidersEvent`'s `registerSpriteSet` reads to build the `SpriteSet` — it lists
one sprite location, and the sheet's own `.mcmeta` from Task 4 supplies the frame animation):

```json
{
  "textures": [
    "avatarbending:particle/flame_sheet"
  ]
}
```

In `AvatarBending`'s constructor, alongside `ModItems.ITEMS.register(modBus)`:

```java
com.avatarbending.registry.ModParticles.PARTICLES.register(modBus);
```

- [ ] **Step 8: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL. This task has no JUnit tests of its own — everything it adds is
`net.minecraft.client.*` rendering code, which cannot run headless. Verification is in Task 9,
once `FireFists` actually spawns this particle.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/client \
        src/main/java/com/avatarbending/registry/ModParticles.java \
        src/main/java/com/avatarbending/AvatarBending.java \
        src/main/resources/assets/avatarbending/particles/flame_ember.json
git commit -m "feat(vfx): add custom additive flame particle engine with curl-noise turbulence"
```

---

### Task 6: Ribbon/trail meshes

The spline and taper maths are pure and tested; the mesh builder is Minecraft-aware and verified
in game. This is the layer the spec calls "the single largest contributor to looks like the show".

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/Spline.java`
- Test: `src/test/java/com/avatarbending/primitive/SplineTest.java`
- Create: `src/main/java/com/avatarbending/client/vfx/RibbonTrail.java`
- Create: `src/main/java/com/avatarbending/client/vfx/RibbonRenderer.java`
- Create: `src/main/java/com/avatarbending/network/SSpawnRibbonPacket.java`
- Modify: `src/main/java/com/avatarbending/network/Net.java` (register the packet)

**Interfaces:**
- Consumes: `VfxQuality`, `ColorRamp`
- Produces:
  - `Spline(List<double[]> controlPoints)`; `double[] pointAt(float t)` (Catmull-Rom, `t` in `[0,1]`);
    `double widthAt(float t, double maxWidth)` (tapers to a point at both ends)
  - `RibbonTrail(List<Vec3> points, long spawnTick, int lifeTicks, float r, float g, float b)`
  - `RibbonRenderer.render(PoseStack, MultiBufferSource, List<RibbonTrail>, float partialTick)`
  - `SSpawnRibbonPacket(List<Vec3> points, int lifeTicks, float r, float g, float b)`

- [ ] **Step 1: Write the failing `Spline` test**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SplineTest {

    private static final List<double[]> POINTS = List.of(
            new double[]{0, 0, 0},
            new double[]{1, 1, 0},
            new double[]{2, 0, 0},
            new double[]{3, 1, 0});

    @Test
    void passesThroughEveryControlPointAtItsOwnParameter() {
        Spline s = new Spline(POINTS);
        double[] start = s.pointAt(0f);
        assertArrayEquals(new double[]{0, 0, 0}, start, 1e-6);
        double[] end = s.pointAt(1f);
        assertArrayEquals(new double[]{3, 1, 0}, end, 1e-6);
    }

    @Test
    void isContinuousBetweenControlPoints() {
        Spline s = new Spline(POINTS);
        double[] a = s.pointAt(0.499f);
        double[] b = s.pointAt(0.501f);
        double dist = Math.sqrt(Math.pow(a[0]-b[0],2) + Math.pow(a[1]-b[1],2) + Math.pow(a[2]-b[2],2));
        assertTrue(dist < 0.05, "a tiny t step must not jump");
    }

    @Test
    void tParameterIsClamped() {
        Spline s = new Spline(POINTS);
        assertArrayEquals(s.pointAt(0f), s.pointAt(-1f), 1e-6);
        assertArrayEquals(s.pointAt(1f), s.pointAt(2f), 1e-6);
    }

    @Test
    void widthTapersToZeroAtBothEnds() {
        Spline s = new Spline(POINTS);
        assertEquals(0.0, s.widthAt(0f, 1.0), 1e-6);
        assertEquals(0.0, s.widthAt(1f, 1.0), 1e-6);
        assertTrue(s.widthAt(0.5f, 1.0) > 0.5, "the middle of the ribbon should be near full width");
    }

    @Test
    void widthNeverExceedsMax() {
        Spline s = new Spline(POINTS);
        for (float t = 0f; t <= 1f; t += 0.05f) {
            assertTrue(s.widthAt(t, 2.0) <= 2.0 + 1e-9);
        }
    }

    @Test
    void twoPointsStillWorks() {
        Spline s = new Spline(List.of(new double[]{0,0,0}, new double[]{4,0,0}));
        assertArrayEquals(new double[]{0,0,0}, s.pointAt(0f), 1e-6);
        assertArrayEquals(new double[]{4,0,0}, s.pointAt(1f), 1e-6);
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*SplineTest*' --console=plain`
Expected: FAIL — cannot find symbol `Spline`.

- [ ] **Step 3: Implement `Spline`**

```java
package com.avatarbending.primitive;

import java.util.ArrayList;
import java.util.List;

/**
 * A Catmull-Rom spline through 2+ control points, with a width taper for ribbon meshes (fire
 * whips, water arcs, air currents - master spec section 6, Layer 2). Pure maths: no Minecraft
 * types, so both the curve and the taper are unit-testable without a game.
 */
public class Spline {
    private final List<double[]> points;

    public Spline(List<double[]> controlPoints) {
        if (controlPoints.size() < 2) throw new IllegalArgumentException("need at least 2 points");
        this.points = controlPoints;
    }

    /** @param t in [0,1], clamped. @return {x,y,z} on the spline. */
    public double[] pointAt(float t) {
        float ct = Math.max(0f, Math.min(1f, t));
        int segments = points.size() - 1;
        float scaled = ct * segments;
        int i = Math.min(segments - 1, (int) Math.floor(scaled));
        float localT = scaled - i;

        double[] p0 = points.get(Math.max(0, i - 1));
        double[] p1 = points.get(i);
        double[] p2 = points.get(Math.min(points.size() - 1, i + 1));
        double[] p3 = points.get(Math.min(points.size() - 1, i + 2));

        return new double[] {
                catmullRom(p0[0], p1[0], p2[0], p3[0], localT),
                catmullRom(p0[1], p1[1], p2[1], p3[1], localT),
                catmullRom(p0[2], p1[2], p2[2], p3[2], localT)
        };
    }

    /** Tapers to zero at both ends, near {@code maxWidth} in the middle - a whip has a body and a tip. */
    public double widthAt(float t, double maxWidth) {
        float ct = Math.max(0f, Math.min(1f, t));
        double taper = Math.sin(Math.PI * ct); // 0 at t=0 and t=1, 1 at t=0.5
        return maxWidth * taper;
    }

    private static double catmullRom(double p0, double p1, double p2, double p3, float t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * ((2 * p1)
                + (-p0 + p2) * t
                + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2
                + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
    }

    public List<double[]> controlPoints() { return points; }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*SplineTest*' --console=plain`
Expected: PASS, 6 tests.

- [ ] **Step 5: Implement `SSpawnRibbonPacket`**

```java
package com.avatarbending.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server to client: render a ribbon mesh along these control points (fire whip, water arc, ...). */
public record SSpawnRibbonPacket(List<Vec3> points, int lifeTicks, float r, float g, float b) {

    public static void encode(SSpawnRibbonPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.points().size());
        for (Vec3 p : msg.points()) {
            buf.writeDouble(p.x); buf.writeDouble(p.y); buf.writeDouble(p.z);
        }
        buf.writeVarInt(msg.lifeTicks());
        buf.writeFloat(msg.r()); buf.writeFloat(msg.g()); buf.writeFloat(msg.b());
    }

    public static SSpawnRibbonPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<Vec3> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            points.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        int life = buf.readVarInt();
        float r = buf.readFloat(), g = buf.readFloat(), b = buf.readFloat();
        return new SSpawnRibbonPacket(points, life, r, g, b);
    }

    public static void handle(SSpawnRibbonPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> com.avatarbending.client.vfx.RibbonRenderer.spawn(msg)));
        ctx.get().setPacketHandled(true);
    }
}
```

Register in `Net.register()`:

```java
CHANNEL.registerMessage(id++, SSpawnRibbonPacket.class,
        SSpawnRibbonPacket::encode, SSpawnRibbonPacket::decode, SSpawnRibbonPacket::handle);
```

- [ ] **Step 6: Implement `RibbonTrail`**

```java
package com.avatarbending.client.vfx;

import net.minecraft.world.phys.Vec3;
import java.util.List;

/** One active ribbon on the client: its shape, colour and remaining life. */
public class RibbonTrail {
    public final List<Vec3> points;
    public final int lifeTicks;
    public final float r, g, b;
    public int age = 0;

    public RibbonTrail(List<Vec3> points, int lifeTicks, float r, float g, float b) {
        this.points = points;
        this.lifeTicks = lifeTicks;
        this.r = r; this.g = g; this.b = b;
    }

    public boolean isDead() { return age >= lifeTicks; }

    public float lifeFraction(float partialTick) {
        return Math.max(0f, Math.min(1f, (age + partialTick) / (float) lifeTicks));
    }
}
```

- [ ] **Step 7: Implement `RibbonRenderer`**

Builds a tapered triangle strip from the `Spline` and submits it through
`RenderLevelStageEvent` (Forge's hook for injecting extra geometry into the level render, fired
once per stage of `LevelRenderer.renderLevel`) using `RenderType.create` for a custom additive,
unculled, no-depth-write type, exactly mirroring the blend/depth setup `FLAME_ADDITIVE` uses for
particles so the two visually match.

```java
package com.avatarbending.client.vfx;

import com.avatarbending.network.SSpawnRibbonPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.Spline;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Renders active fire-whip/water-arc/air-current ribbons as tapered triangle strips following a
 * Spline (master spec section 6, Layer 2 - "the single largest contributor to looks like the show").
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class RibbonRenderer {

    private static final RenderType RIBBON_ADDITIVE = RenderType.create(
            "avatarbending_ribbon_additive",
            com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR,
            com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLE_STRIP,
            256,
            false,  // no culling backfaces: a ribbon is thin and viewed from both sides
            true,   // affectsCrumbling irrelevant here; "translucent"-style sorted layer
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard(
                            "additive_transparency",
                            () -> {
                                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                                com.mojang.blaze3d.systems.RenderSystem.blendFunc(
                                        com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                                        com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
                            },
                            () -> {
                                com.mojang.blaze3d.systems.RenderSystem.disableBlend();
                                com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                            }))
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)  // no depth write, matches particles
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false));

    private static final List<RibbonTrail> ACTIVE = new CopyOnWriteArrayList<>();
    private static final int SEGMENTS_BASE = 24;

    private RibbonRenderer() {}

    public static void spawn(SSpawnRibbonPacket packet) {
        ACTIVE.add(new RibbonTrail(packet.points(), packet.lifeTicks(), packet.r(), packet.g(), packet.b()));
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ACTIVE.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        PoseStack poseStack = event.getPoseStack();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer consumer = buffers.getBuffer(RIBBON_ADDITIVE);

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        int segments = com.avatarbending.client.vfx.VfxConfig.get().scaleRibbonSegments(SEGMENTS_BASE);

        for (RibbonTrail trail : ACTIVE) {
            renderOne(consumer, poseStack, trail, segments, event.getPartialTick());
            trail.age++;
        }
        ACTIVE.removeIf(RibbonTrail::isDead);

        buffers.endBatch(RIBBON_ADDITIVE);
        poseStack.popPose();
    }

    private static void renderOne(VertexConsumer consumer, PoseStack poseStack, RibbonTrail trail,
                                   int segments, float partialTick) {
        List<double[]> controlPoints = new ArrayList<>(trail.points.size());
        for (Vec3 p : trail.points) controlPoints.add(new double[]{p.x, p.y, p.z});
        Spline spline = new Spline(controlPoints);

        float lifeFraction = trail.lifeFraction(partialTick);
        float fadeAlpha = (float) Math.sin(Math.PI * (1.0 - lifeFraction) + 1e-4); // fades in, then out
        var pose = poseStack.last().pose();

        double maxWidth = 0.35;
        double[] prevLeft = null, prevRight = null;

        for (int i = 0; i <= segments; i++) {
            float t = i / (float) segments;
            double[] center = spline.pointAt(t);
            double[] ahead = spline.pointAt(Math.min(1f, t + 0.01f));
            double dx = ahead[0] - center[0], dy = ahead[1] - center[1], dz = ahead[2] - center[2];
            double len = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
            // A perpendicular in the horizontal plane - good enough for whips/arcs that travel
            // roughly forward; a fully camera-facing ribbon is a documented future refinement.
            double px = -dz / len, pz = dx / len;

            double halfWidth = spline.widthAt(t, maxWidth) * 0.5;
            double[] left = {center[0] + px * halfWidth, center[1], center[2] + pz * halfWidth};
            double[] right = {center[0] - px * halfWidth, center[1], center[2] - pz * halfWidth};

            float alpha = fadeAlpha * (float) Math.sin(Math.PI * t + 1e-4);

            if (prevLeft != null) {
                emit(consumer, pose, prevLeft, trail, alpha);
                emit(consumer, pose, prevRight, trail, alpha);
                emit(consumer, pose, left, trail, alpha);
                emit(consumer, pose, right, trail, alpha);
            }
            prevLeft = left; prevRight = right;
        }
    }

    private static void emit(VertexConsumer consumer, org.joml.Matrix4f pose, double[] p,
                              RibbonTrail trail, float alpha) {
        consumer.vertex(pose, (float) p[0], (float) p[1], (float) p[2])
                .color(trail.r, trail.g, trail.b, alpha)
                .endVertex();
    }
}
```

- [ ] **Step 8: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL. Like Task 5, in-game verification is deferred to Task 9, once
`FireFists` actually sends `SSpawnRibbonPacket`.

- [ ] **Step 9: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/Spline.java \
        src/test/java/com/avatarbending/primitive/SplineTest.java \
        src/main/java/com/avatarbending/client/vfx/RibbonTrail.java \
        src/main/java/com/avatarbending/client/vfx/RibbonRenderer.java \
        src/main/java/com/avatarbending/network/SSpawnRibbonPacket.java \
        src/main/java/com/avatarbending/network/Net.java
git commit -m "feat(vfx): add tapered ribbon trail mesh renderer along a Catmull-Rom spline"
```

---

### Task 7: Bloom + heat-haze post-processing chain

Layer 3. A custom `PostChain` attached to the main render target, auto-disabled under Iris/Oculus
and below High quality (Task 1's `VfxConfig.postChainShouldRun()`).

**Files:**
- Create: `src/main/resources/assets/avatarbending/shaders/post/avatar_bloom_haze.json`
- Create: `src/main/resources/assets/avatarbending/shaders/program/heat_haze.json`
- Create: `src/main/resources/assets/avatarbending/shaders/program/heat_haze.vsh`
- Create: `src/main/resources/assets/avatarbending/shaders/program/heat_haze.fsh`
- Create: `src/main/java/com/avatarbending/client/vfx/AvatarPostChain.java`

**Interfaces:**
- Consumes: `VfxConfig.postChainShouldRun()`
- Produces: `AvatarPostChain.onRenderLevelStage(RenderLevelStageEvent)` (attaches/renders/closes
  a `PostChain`); `AvatarPostChain.markHeatSource(Vec3, float strength)` (called by abilities to
  feed the haze distortion; consumed by Plan 1D+ abilities, exercised here only by Fire Fists)

- [ ] **Step 1: Write the post-chain definition**

`PostChain`'s JSON format (`net.minecraft.client.renderer.PostChain` / vanilla's own
`shaders/post/*.json`, e.g. `blur.json`) — one pass here, our custom heat-haze program, reading
the main colour target and writing back to it:

```json
{
  "targets": [],
  "passes": [
    {
      "name": "avatarbending:heat_haze",
      "intarget": "minecraft:main",
      "outtarget": "minecraft:main",
      "uniforms": [
        { "name": "HazeStrength", "values": [ 0.0 ] },
        { "name": "GameTime", "values": [ 0.0 ] }
      ]
    }
  ]
}
```

- [ ] **Step 2: Write the shader program definition and GLSL**

`shaders/program/heat_haze.json`:

```json
{
  "blend": {
    "func": "add",
    "srcrgb": "srcalpha",
    "dstrgb": "1-srcalpha"
  },
  "vertex": "heat_haze",
  "fragment": "heat_haze",
  "attributes": [ "Position" ],
  "samplers": [
    { "name": "DiffuseSampler" }
  ],
  "uniforms": [
    { "name": "ProjMat", "type": "matrix4x4", "count": 16, "values": [ 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0 ] },
    { "name": "HazeStrength", "type": "float", "count": 1, "values": [ 0.0 ] },
    { "name": "GameTime", "type": "float", "count": 1, "values": [ 0.0 ] }
  ]
}
```

`shaders/program/heat_haze.vsh`:

```glsl
#version 150

in vec4 Position;

uniform mat4 ProjMat;

out vec2 texCoord;

void main() {
    gl_Position = ProjMat * Position;
    texCoord = Position.xy * 0.5 + 0.5;
}
```

`shaders/program/heat_haze.fsh`:

```glsl
#version 150

uniform sampler2D DiffuseSampler;
uniform float HazeStrength;
uniform float GameTime;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    // A cheap scrolling sine-wave refraction: displaces the sample point, so the fire/lightning
    // "shimmer" reads as heat distortion rather than a static bloom.
    vec2 uv = texCoord;
    float wobble = sin((uv.y * 40.0) + GameTime * 3.0) * 0.0025 * HazeStrength;
    uv.x += wobble;

    vec4 base = texture(DiffuseSampler, uv);

    // A mild bloom: brighten pixels that were already bright (fire cores, lightning), so the
    // effect only ever intensifies existing light sources rather than washing out the scene.
    float luma = dot(base.rgb, vec3(0.299, 0.587, 0.114));
    float bloom = smoothstep(0.7, 1.0, luma) * HazeStrength;
    fragColor = vec4(base.rgb + base.rgb * bloom * 0.6, base.a);
}
```

- [ ] **Step 3: Implement `AvatarPostChain`**

Uses `net.minecraft.client.renderer.PostChain` — the same class vanilla's `EffectInstance`-driven
options (`Video Settings > Creative` etc.) and mods commonly load with
`Minecraft.getInstance().getMainRenderTarget()` and `mc.getResourceManager()`. Attached on
`RenderLevelStageEvent.Stage.AFTER_LEVEL` so it runs after level geometry (including this plan's
particles and ribbons) is drawn.

```java
package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and drives the bloom/heat-haze PostChain (master spec section 6, Layer 3). Auto-disables
 * when a shaderpack loader is present (VfxConfig.isShaderModPresent) so Iris/Oculus users are not
 * broken, and when quality is below High (VfxConfig.postChainShouldRun combines both checks).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AvatarPostChain {

    private static final ResourceLocation CHAIN_LOCATION =
            new ResourceLocation(AvatarBending.MODID, "shaders/post/avatar_bloom_haze.json");

    private static PostChain chain;
    private static boolean loadFailed = false;

    /** Heat sources accumulate strength each frame and decay; fed by abilities (e.g. Fire Fists),
     *  consumed here to drive the HazeStrength uniform. */
    private static final List<Float> activeStrengths = new ArrayList<>();
    private static float currentStrength = 0f;

    private AvatarPostChain() {}

    public static void markHeatSource(net.minecraft.world.phys.Vec3 ignoredPosition, float strength) {
        activeStrengths.add(strength);
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;

        if (!VfxConfig.postChainShouldRun()) {
            if (chain != null) { chain.close(); chain = null; }
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (chain == null && !loadFailed) {
            try {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(),
                        mc.getMainRenderTarget(), CHAIN_LOCATION);
                chain.resize(mc.getWindow().getWidth(), mc.getWindow().getHeight());
            } catch (IOException e) {
                AvatarBending.LOGGER.warn("Failed to load avatar_bloom_haze post chain, disabling it", e);
                loadFailed = true;
                return;
            }
        }
        if (chain == null) return;

        currentStrength = Math.max(0f, currentStrength * 0.9f); // decay
        for (float s : activeStrengths) currentStrength = Math.min(1.5f, currentStrength + s);
        activeStrengths.clear();

        chain.setUniform("HazeStrength", currentStrength);
        chain.setUniform("GameTime", (mc.level == null ? 0 : mc.level.getGameTime()) / 20.0f);
        chain.process(event.getPartialTick());
    }
}
```

- [ ] **Step 4: Build**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL. No JUnit coverage here — `PostChain` requires a live GL context.
Verification is Step 5 below and again in Task 9's in-game pass.

- [ ] **Step 5: Verify in game — three configurations**

Run: `./gradlew runClient`

1. **Quality High, no shaderpack**: set `quality=high` in `config/avatarbending-client.toml`
   (or Ultra), load a world, stand near lava. A faint shimmer should be visible above the lava and
   bright spots should bloom slightly. No crash, no black screen.
2. **Quality Low**: set `quality=low`, reload. The shimmer must be gone — `postChainEnabled()`
   is false at Low, so `AvatarPostChain` closes and skips the chain entirely.
3. **Iris/Oculus present** (if installed on this instance; otherwise skip and note it in the
   commit message as unverified): with quality High and Iris/Oculus installed, the chain must
   **not** load — `VfxConfig.isShaderModPresent()` must short-circuit `postChainShouldRun()` even
   though quality allows it. Confirm via the log: no "avatar_bloom_haze" load message when a
   shaderpack mod is present.

- [ ] **Step 6: Commit**

```bash
git add src/main/resources/assets/avatarbending/shaders \
        src/main/java/com/avatarbending/client/vfx/AvatarPostChain.java
git commit -m "feat(vfx): add bloom + heat-haze post-chain, auto-disabled under Iris/Oculus or low quality"
```

---

### Task 8: Python mirror-preview script for the Fire Fists VFX timeline

Following `preview_vault_door.py`'s pattern from the Hogwarts Magic mod: a pure-Python mirror of
the Java maths (here, `FlameCurve` + `ColorRamp` + `Spline`'s taper), rendering the ability's
timeline to a PNG strip so a churn-less trail or a whip with no taper is visible without a client
launch. Constants are duplicated at the top of this file and of the Java classes they mirror, by
the same rule Task 4 and Task 3 already follow.

**Files:**
- Create: `build_scripts/preview_fire_fists_vfx.py`

- [ ] **Step 1: Write the script**

```python
"""Renders the Fire Fists particle trail + ribbon timeline to a PNG strip, without a client.

    python build_scripts/preview_fire_fists_vfx.py

This is a Python mirror of three Java classes:
  - FlameCurve.scaleAt / turbulenceAt   (src/main/java/com/avatarbending/primitive/FlameCurve.java)
  - ColorRamp's FIRE_RAMP stops         (src/main/java/com/avatarbending/client/vfx/FlameParticle.java)
  - Spline.widthAt                      (src/main/java/com/avatarbending/primitive/Spline.java)

Being a mirror it can drift from the Java; the constants below are copied by hand from those
three files and must be re-checked against them whenever either side changes. What this catches
in seconds, without a game launch: a trail that does not taper, particles that do not grow and
shrink, or a colour ramp that never fades out (which pops visibly under additive blending).

Writes `build/fire_fists_vfx_beats.png`.
"""

import math
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'build', 'fire_fists_vfx_beats.png')

# --- mirrors FlameCurve.java ---
def scale_at(life_fraction):
    t = max(0.0, min(1.0, life_fraction))
    hump = 4.0 * t * (1.0 - t)
    return 0.35 + 0.9 * hump


def turbulence_at(life_fraction):
    t = max(0.0, min(1.0, life_fraction))
    return 1.0 - (1.0 - min(1.0, t / 0.3)) ** 2


# --- mirrors FlameParticle.java's FIRE_RAMP stops ---
COLOR_STOPS = [
    (0.00, 1.00, 0.95, 0.55, 0.00),
    (0.10, 1.00, 0.85, 0.30, 0.95),
    (0.55, 0.98, 0.45, 0.08, 0.85),
    (1.00, 0.35, 0.10, 0.05, 0.00),
]


def color_ramp(t):
    t = max(0.0, min(1.0, t))
    for (t0, r0, g0, b0, a0), (t1, r1, g1, b1, a1) in zip(COLOR_STOPS, COLOR_STOPS[1:]):
        if t0 <= t <= t1:
            span = t1 - t0
            f = 0.0 if span <= 1e-6 else (t - t0) / span
            lerp = lambda a, b: a + (b - a) * f
            return lerp(r0, r1), lerp(g0, g1), lerp(b0, b1), lerp(a0, a1)
    return COLOR_STOPS[-1][1:]


# --- mirrors Spline.widthAt ---
def ribbon_width_at(t, max_width):
    t = max(0.0, min(1.0, t))
    return max_width * math.sin(math.pi * t)


# --- ability shape ---
TRAIL_LENGTH = 12          # number of particles along the punch's look vector
PARTICLE_LIFE_TICKS = 20
RIBBON_MAX_WIDTH = 0.35


def frame(beat_t, size=320):
    img = Image.new('RGBA', (size, size), (14, 12, 16, 255))
    draw = ImageDraw.Draw(img)
    ground_y = size - 30
    origin_x = 30

    # Ribbon: a straight punch trail, drawn as a tapered band using ribbon_width_at.
    steps = 40
    for i in range(steps):
        t0 = i / steps
        t1 = (i + 1) / steps
        x0 = origin_x + t0 * (size - 60)
        x1 = origin_x + t1 * (size - 60)
        w0 = ribbon_width_at(t0, RIBBON_MAX_WIDTH) * 60
        w1 = ribbon_width_at(t1, RIBBON_MAX_WIDTH) * 60
        fade = max(0.0, min(1.0, beat_t))
        draw.polygon(
            [(x0, ground_y - w0), (x1, ground_y - w1), (x1, ground_y + w1), (x0, ground_y + w0)],
            fill=(255, int(150 * fade + 60), int(40 * fade), int(180 * fade)))

    # Particles: TRAIL_LENGTH embers along the same line, each at its own life fraction.
    for i in range(TRAIL_LENGTH):
        spawn_t = i / float(TRAIL_LENGTH)
        life_fraction = max(0.0, min(1.0, beat_t - spawn_t))
        if life_fraction <= 0.0 or life_fraction >= 1.0:
            continue
        x = origin_x + spawn_t * (size - 60)
        turb = turbulence_at(life_fraction)
        wobble = math.sin(life_fraction * 12.0 + i) * turb * 10
        y = ground_y + wobble
        r, g, b, a = color_ramp(life_fraction)
        radius = 4 + scale_at(life_fraction) * 10
        draw.ellipse(
            [x - radius, y - radius, x + radius, y + radius],
            fill=(int(r * 255), int(g * 255), int(b * 255), int(a * 255)))

    draw.text((6, 6), 'beat=%.2f' % beat_t, fill=(210, 210, 220, 255))
    return img


def main():
    beats = [
        ('windup', 0.0),
        ('release', 0.15),
        ('mid-flight', 0.45),
        ('particles peak', 0.7),
        ('fade', 0.95),
        ('gone', 1.15),
    ]
    tiles = [(name, frame(t)) for name, t in beats]
    w = sum(im.width for _, im in tiles)
    strip = Image.new('RGBA', (w, tiles[0][1].height + 18), (10, 10, 13, 255))
    draw = ImageDraw.Draw(strip)
    x = 0
    for name, im in tiles:
        strip.paste(im, (x, 18))
        draw.text((x + 6, 4), name, fill=(210, 210, 220, 255))
        x += im.width
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    strip.save(OUT)
    print('->', OUT)


if __name__ == '__main__':
    main()
```

- [ ] **Step 2: Run it**

Run: `python build_scripts/preview_fire_fists_vfx.py`
Expected: `-> .../build/fire_fists_vfx_beats.png` printed, and the file exists.

- [ ] **Step 3: Inspect the strip**

Open `build/fire_fists_vfx_beats.png`. Confirm across the six beats: the ribbon band is visibly
tapered (thin at both ends, wide in the middle) not a rectangle; particles grow then shrink along
the trail rather than staying a constant size; particle colour goes from pale yellow to orange to
dark red and fades to transparent, never popping to solid at either end. If the ribbon is a
rectangle, `ribbon_width_at` or the mirrored `Spline.widthAt` is wrong in one of the two files —
re-check both before moving on.

- [ ] **Step 4: Commit**

```bash
git add build_scripts/preview_fire_fists_vfx.py
git commit -m "feat(vfx): add Python mirror-preview script for the Fire Fists VFX timeline"
```

(`build/fire_fists_vfx_beats.png` itself is a build artifact — it is already excluded by the
`build/` line in `.gitignore` from Plan 1A's Task 1, so it is not part of this commit.)

---

### Task 9: Integration — replace `FireFists`'s vanilla placeholders with the new engine

The final task. `FireFists.execute` (Plan 1A, Task 8) currently spawns `ParticleTypes.FLAME` and
`ParticleTypes.LAVA` in a straight loop. This task swaps that for the custom particle engine and a
ribbon trail, with counts scaled by `VfxQuality`. World-affecting logic (`igniteAt`, damage,
ignite-on-hit) is untouched — this task only changes what gets drawn.

**Files:**
- Modify: `src/main/java/com/avatarbending/ability/fire/FireFists.java`
- Test: `src/test/java/com/avatarbending/ability/fire/FireFistsVfxCountTest.java`

**Interfaces:**
- Consumes: `VfxQuality`, `FlameParticleOptions`, `SSpawnRibbonPacket`, `Net`, `AvatarPostChain.markHeatSource`
- Produces: `FireFists.particleCountFor(VfxQuality, float charge)` (extracted so the scaling
  itself is unit-testable without spawning real particles)

- [ ] **Step 1: Write the failing test for the extracted scaling logic**

Testing the full `execute()` needs a live `ServerLevel`, which is out of reach for JUnit; the
particle-count *scaling* is pulled into its own static method precisely so this part stays
testable, matching Plan 1A's pattern of keeping the game-logic sliver pure even inside a
Minecraft-aware class.

```java
package com.avatarbending.ability.fire;

import com.avatarbending.client.vfx.VfxQuality;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireFistsVfxCountTest {

    @Test
    void chargeIncreasesParticleCount() {
        int tap = FireFists.particleCountFor(VfxQuality.MEDIUM, 0f);
        int full = FireFists.particleCountFor(VfxQuality.MEDIUM, 1f);
        assertTrue(full > tap);
    }

    @Test
    void higherQualityProducesMoreParticlesAtTheSameCharge() {
        int low = FireFists.particleCountFor(VfxQuality.LOW, 0.5f);
        int ultra = FireFists.particleCountFor(VfxQuality.ULTRA, 0.5f);
        assertTrue(ultra > low);
    }

    @Test
    void neverProducesZeroParticles() {
        assertTrue(FireFists.particleCountFor(VfxQuality.LOW, 0f) >= 1);
    }
}
```

Note: this test lives in `com.avatarbending.ability.fire`, which already contains
`net.minecraft.*`-importing code per Plan 1A's Global Constraints (the purity rule is scoped to
`core/`, `ability/`'s shared primitives, and `primitive/` — not ability implementations). It
compiles fine alongside `FireFists`'s Minecraft imports.

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireFistsVfxCountTest*' --console=plain`
Expected: FAIL — cannot find symbol `particleCountFor` on `FireFists`.

- [ ] **Step 3: Rewrite `FireFists.execute` to use the new engine**

Replace the whole class body (the `igniteAt` helper below is unchanged from Plan 1A and is
included so the file is complete):

```java
package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.client.vfx.FlameParticleOptions;
import com.avatarbending.client.vfx.VfxQuality;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.network.Net;
import com.avatarbending.network.SSpawnRibbonPacket;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Canon: "fire fists / fire jabs" — jabs and punches produce miniature fireballs and missiles
 * of flame, and can be charged for a larger, slower burst.
 * Spec: docs/superpowers/specs/2026-09-17-fire-nation-design.md, ability 1.
 *
 * Visuals now use the Plan 1B VFX engine: the custom additive flame particle (Task 5) along the
 * punch's look vector, plus a tapered ribbon trail (Task 6) for the punch's own line. Both are
 * scaled by VfxQuality (Task 1) so Low/Medium stay cheap on the 16GB dev machine.
 */
public class FireFists implements ServerAbility {
    private static final double RANGE = 18.0;
    private static final float BASE_DAMAGE = 3.0f;
    private static final float CHARGED_DAMAGE = 9.0f;
    private static final int BASE_IGNITE_SECONDS = 3;
    private static final int BASE_TRAIL_PARTICLES = 6;
    private static final int RIBBON_LIFE_TICKS = 8;

    @Override public String id() { return "avatarbending:fire_fists"; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 6f; }
    @Override public int cooldownTicks() { return 8; }

    /**
     * How many flame particles this cast spawns, before per-step distribution. Extracted as a
     * static pure function so quality/charge scaling is unit-testable without a ServerLevel.
     */
    public static int particleCountFor(VfxQuality quality, float charge) {
        float c = Math.max(0f, Math.min(1f, charge));
        int base = BASE_TRAIL_PARTICLES + Math.round(c * BASE_TRAIL_PARTICLES);
        return quality.scaleParticles(base);
    }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float charge = Math.max(0f, Math.min(1f, ctx.charge()));

        Vec3 eye = player.getEyePosition();
        Vec3 end = Targeting.lookPoint(player, RANGE);

        spawnTrailVfx(level, player, eye, end, charge);

        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.8f, 1.2f - charge * 0.4f);

        // Fire affects the world: the impact point ignites, per master spec 5.4. Unchanged from
        // Plan 1A - this task only touches rendering.
        igniteAt(level, player, end, charge);

        LivingEntity target = Targeting.raycastEntity(player, RANGE);
        if (target != null) {
            float damage = BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * charge;
            target.hurt(level.damageSources().playerAttack(player), damage);
            target.setSecondsOnFire(BASE_IGNITE_SECONDS + (int) (charge * 4));

            int impactCount = com.avatarbending.client.vfx.VfxConfig.get().scaleParticles(8);
            level.sendParticles(FlameParticleOptions.defaultFire(1.2f + charge * 0.6f),
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    impactCount, 0.2, 0.2, 0.2, 0.02);
        }

        com.avatarbending.client.vfx.AvatarPostChain.markHeatSource(end, 0.3f + charge * 0.4f);
    }

    private void spawnTrailVfx(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 end, float charge) {
        Vec3 look = end.subtract(eye).normalize();
        double distance = eye.distanceTo(end);

        int particleCount = particleCountFor(com.avatarbending.client.vfx.VfxConfig.get(), charge);
        float particleScale = 0.7f + charge * 0.5f;
        for (int i = 0; i < particleCount; i++) {
            double frac = (i + 1) / (double) particleCount;
            Vec3 p = eye.add(look.scale(distance * frac));
            level.sendParticles(FlameParticleOptions.defaultFire(particleScale),
                    p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.0);
        }

        List<Vec3> ribbonPoints = new ArrayList<>();
        ribbonPoints.add(eye);
        ribbonPoints.add(eye.add(look.scale(distance * 0.5)));
        ribbonPoints.add(end);
        SSpawnRibbonPacket ribbon = new SSpawnRibbonPacket(
                ribbonPoints, RIBBON_LIFE_TICKS, 1.0f, 0.55f + charge * 0.2f, 0.15f);
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), ribbon);
    }

    /**
     * Sets the impact point alight. Goes through Forge's place event with the bending player
     * as actor, so claim mods and spawn protection veto it exactly as they veto flint and
     * steel (master spec 5.4). Unchanged from Plan 1A.
     */
    private static void igniteAt(ServerLevel level, ServerPlayer player, Vec3 point, float charge) {
        BlockPos hit = BlockPos.containing(point);
        int radius = charge > 0.5f ? 1 : 0;

        for (BlockPos pos : BlockPos.betweenClosed(hit.offset(-radius, -radius, -radius),
                                                   hit.offset(radius, radius, radius))) {
            BlockPos target = pos.immutable();
            if (!level.getBlockState(target).isAir()) continue;
            if (!BaseFireBlock.canBePlacedAt(level, target, player.getDirection())) continue;
            BlockState fire = BaseFireBlock.getState(level, target);
            if (net.minecraftforge.event.ForgeEventFactory
                    .onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, target),
                                  net.minecraft.core.Direction.UP)) {
                continue; // a protection mod vetoed it
            }
            level.setBlockAndUpdate(target, fire);
        }
    }
}
```

`PacketDistributor.TRACKING_ENTITY_AND_SELF` is the standard Forge distributor for "everyone who
can currently see this entity, plus the entity itself if it is a player" — the right audience for
a visual effect anchored to the casting player.

- [ ] **Step 4: Run the new test**

Run: `./gradlew test --tests '*FireFistsVfxCountTest*' --console=plain`
Expected: PASS, 3 tests.

- [ ] **Step 5: Run the full suite**

Run: `./gradlew test --console=plain`
Expected: PASS, all tests from Plan 1A plus this plan's `VfxQualityTest` (5), `CurlNoiseTest` (5),
`ColorRampTest` (4), `FlameCurveTest` (4), `SplineTest` (6), `FireFistsVfxCountTest` (3) — 27 new
tests, zero regressions in Plan 1A's suite.

- [ ] **Step 6: Verify in game — this is the task's real acceptance test**

Run: `./gradlew runClient`

```
/bending awaken fire
/bending learn "avatarbending:fire_fists"
```

With a mob in front of you, at **Medium** quality (the default):

1. Tap **V** — the trail must now be a soft, flickering, additively-glowing flame animation
   (visibly brighter where particles overlap, no hard square edges), not vanilla's small sparse
   flame puffs. A faint ribbon band should be visible along the same line for a few frames.
2. Watch a single ember from spawn to despawn — it should visibly swirl/churn sideways rather
   than travel in a dead-straight line (curl-noise turbulence), grow slightly then shrink, and
   fade through yellow -> orange -> dark red -> transparent rather than popping out solid.
3. Hold **V** to charge, release — more particles, a wider/brighter ribbon, larger particle
   scale at impact.
4. Switch to **Low** quality (edit `config/avatarbending-client.toml`, reload the world) — the
   same cast should produce visibly fewer particles and no post-chain shimmer, while still being
   recognizably the same effect, not broken.
5. Fire repeatedly for 30 seconds and watch F3's memory graph — allocation should be flat, not
   climbing, confirming particles are actually expiring (`FlameParticle.remove()`) and not
   leaking.
6. Confirm the ignite-on-hit and ignite-on-block-impact behaviour from Plan 1A's Task 8 still
   works unchanged — a wooden wall or grass patch still catches fire. This is the check that this
   task changed rendering only, not world interaction.

If 1-3 look like vanilla `minecraft:flame` particles rather than a distinct soft glow, the
`ParticleRenderType`/blend function in Task 5 or the sprite sheet from Task 4 is wrong and must be
fixed before this task is called done.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/ability/fire/FireFists.java \
        src/test/java/com/avatarbending/ability/fire/FireFistsVfxCountTest.java
git commit -m "feat(vfx): replace Fire Fists' vanilla placeholder particles with the custom VFX engine"
```

---

## What Plan 1B deliberately does not include

| Plan | Contents |
|---|---|
| **1C** | Animation layer — playerAnimator binding, windup/release/recover clips, the animation mirror-preview script pattern applied to player poses rather than VFX. |
| **1D** | The remaining 12 Fire abilities, each wired to this engine (Fire Whip and Fire Blade are the ribbon-heaviest; Blazing Ring and Fire Breathing are the particle-heaviest); `BendingConstruct` entity base; element chi conditions. |
| **1E** | Fire Nation worldgen, armor, items, ElevenLabs sound pass. |

Also explicitly out of scope here, flagged so it is not mistaken for an oversight:

- **Camera-facing ribbon billboarding.** `RibbonRenderer`'s perpendicular is computed in the
  horizontal plane (Task 6, Step 7), which reads correctly for the mostly-horizontal Fire Fists
  trail but will look wrong for a steep vertical whip. A camera-facing perpendicular
  (`cross(segmentDirection, cameraForward)`) is a documented follow-up for Plan 1D when Fire Whip
  needs arbitrary 3D arcs.
- **GPU instancing / a single draw call per quality tier.** Each ribbon issues its own
  `VertexConsumer` calls; batching across many simultaneous ribbons is a performance pass to
  revisit only if Task 9's Step 6.5 memory check shows it is needed.
- **Per-ability colour presets beyond Fire.** `FlameParticleOptions` already carries r/g/b so
  Water and Air can reuse this exact engine in Plans 2 and 4 with different colours; only Fire's
  default is wired up here.

---

## Self-Review

**1. Spec coverage.** Of the master spec's section 6, this plan implements: Layer 1 in full
(custom `ParticleRenderType` with additive blend and no depth write — Task 5; animated soft
sprite-sheet particles generated in Python — Task 4; curl-noise turbulence — Task 2; per-particle
emissive light via `getLightColor` returning `LightTexture.FULL_BRIGHT` — Task 5; back-to-front
sorting, which vanilla's `ParticleEngine` already performs per `ParticleRenderType` bucket and
which this plan relies on rather than reimplementing); Layer 2 in full (tapered triangle-strip
ribbons along a Catmull-Rom spline — Task 6); Layer 3 in full (bloom + heat-haze `PostChain` under
`shaders/post/`, Iris/Oculus auto-disable — Task 7); the Low/Medium/High/Ultra quality config
scaling both particle and ribbon counts and gating the post-chain — Task 1; and the required final
integration replacing `FireFists`'s vanilla placeholders — Task 9. Section 5.4's world-interaction
requirement is explicitly preserved untouched (Task 9, Step 3's docstring and Step 6's
verification item 6) rather than silently dropped during the rendering rewrite.

**2. Placeholder scan.** No `TODO`, no "add error handling", no "similar to Task N". The one
documented simplification is the ribbon's horizontal-plane perpendicular (see "deliberately does
not include" above), which is named as a real limitation with a concrete follow-up, not hidden.
`CurlNoise`'s Step 4 explicitly deletes drafting scaffolding rather than leaving dead code behind
silently — called out so the deletion isn't missed.

**3. Type consistency.** `AbilityContext(ServerPlayer, BenderState, float)` and
`ServerAbility.execute(AbilityContext)` from Plan 1A are used unchanged in Task 9 — this plan adds
no new ability-invocation surface. `VfxQuality` (Task 1) is consumed by name in Tasks 5, 6, 7 and
9 with the same four-value enum and the same three accessor names
(`scaleParticles`/`scaleRibbonSegments`/`postChainEnabled`) throughout. `FlameParticleOptions`
(Task 5) is constructed only via `defaultFire(float)` outside its own file, in Task 9, so its
4-argument canonical constructor never drifts between call sites. `SSpawnRibbonPacket` (Task 6) is
constructed with `(List<Vec3>, int, float, float, float)` in both its own class and Task 9's
`FireFists`. `Net.CHANNEL`, `Net.register()` (Plan 1A) gain two more `registerMessage` calls (Task
6's `SSpawnRibbonPacket`) with no change to the existing packet ids' registration order, so Plan
1A's already-registered `SSyncBenderPacket`/`CUseAbilityPacket`/`CEquipAbilityPacket` ids do not
shift.

**One gap found and fixed during review:** Task 9 originally called
`FlameParticleOptions.defaultFire(scale)` with no quality scaling on the *impact* burst, only the
trail. `impactCount` was added in Task 9 Step 3 (`VfxConfig.get().scaleParticles(8)`) so both
particle bursts respect the quality tier, not just the trail — a Low-quality cast that still
spawns a full-cost impact burst would defeat the point of Task 1.

---

## API verification (added by the controller, 2026-09-18)

Every name the plan author flagged as uncertain was checked against the real 1.20.1 official
mappings (`build/createMcpToSrg/output.tsrg`) and the Forge 47.4.23 sources jar. Results:

**Confirmed correct — use as written:**
- `TextureSheetParticle.setSpriteFromAge` ✅
- `Particle.hasPhysics` ✅
- `RenderType.create` and `RenderType$CompositeState` ✅
- `PostChain.process` ✅
- `RenderLevelStageEvent.Stage` ✅ (Forge 47.4.23 sources)
- `PacketDistributor.TRACKING_ENTITY_AND_SELF` ✅ (Forge 47.4.23 sources)

**CORRECTION 1 — `PostChain` has NO `setUniform` method.** Verified: `PostChain`'s members are
`addPass, addTempTarget, close, customRenderTargets, fullSizedTargets, getName, getRenderTarget,
getTempTarget, lastStamp, load, name, parsePassNode, parseTargetNode, parseUniformNode, passes,
process`. To set a uniform you must go through the passes:

```java
for (PostPass pass : postChain.passes) {          // or getPasses() where available
    EffectInstance effect = pass.getEffect();
    Uniform u = effect.safeGetUniform("BloomThreshold");
    if (u != null) u.set(threshold);
}
```
`EffectInstance` is `net.minecraft.client.renderer.EffectInstance`; `PostPass.getEffect()` is
confirmed present. Run the chain with `postChain.process(partialTick)`.

**CORRECTION 2 — `quadSize` is declared on `SingleQuadParticle`**, not on
`TextureSheetParticle`. `TextureSheetParticle extends SingleQuadParticle`, so `this.quadSize`
still works inside a particle subclass — but write it knowing where it comes from, and do not
expect to find it by reading `TextureSheetParticle` alone.

---

## AMENDMENTS FROM PLAN 1A's FINAL REVIEW (controller, 2026-09-18)

Three things must change in this plan before it is implemented. The first is a guaranteed
dedicated-server crash that is already written into the plan's own code.

### AMENDMENT 1 (BLOCKER) — this plan calls CLIENT-ONLY classes from SERVER-SIDE code

The plan's rewritten `FireFists.execute` calls `AvatarPostChain.markHeatSource(...)` and
`VfxConfig.get()`. `FireFists.execute` runs **only on the server** — it is invoked from
`CUseAbilityPacket.handle` after validation and takes a `ServerPlayer`. Both of those classes
live under `com.avatarbending.client` and touch rendering types that do not exist in the
dedicated-server distribution.

Result: `NoClassDefFoundError` the first time any player casts on a dedicated server.

This is the same class of bug a review already caught once in this project — Task 7's Critical
finding, where a mis-registered packet could reach `ClientSyncHandler` server-side. Follow the
pattern that fixed it: every client-only reference stays behind a `Dist.CLIENT` gate or, better,
behind a packet.

**Required design — build the `VfxSpec` seam the master spec already calls for.** Master spec 5.2
names `VfxSpec` as a primitive whose entire job is that *"abilities never touch GL"*. Implement it:

- Add an effect sink to `AbilityContext`, e.g. `ctx.vfx()`, returning an emitter interface.
- On the server that emitter serialises the effect description into a packet and sends it with
  `PacketDistributor.TRACKING_ENTITY_AND_SELF` (confirmed present in Forge 47.4.23).
- Only the client-side packet handler touches `VfxConfig`, `AvatarPostChain` or any renderer.
- An ability then declares *what* effect it wants, never *how* it is drawn — the stated point of
  the primitive.

Do this before any ability calls into the VFX engine, because Plan 1D copies the pattern across
twelve more abilities.

### AMENDMENT 2 (prerequisite) — the client cannot read ANOTHER player's bender state

`BenderCapability.sync` uses `PacketDistributor.PLAYER.with(() -> player)` — owner only. Remote
players' capabilities exist but are permanently a default non-bender.

That blocks several things this plan wants: element-tinted effects, **blue flames at Master tier**
(a canon Fire passive), and any charge-state aura on another player's character.

**Required:** split the sync into two payloads before building anything state-driven.

- **Private**, owner only, `PacketDistributor.PLAYER`: chi, cooldowns, learned set.
- **Public**, `PacketDistributor.TRACKING_ENTITY_AND_SELF`, sent on change: element, mastery
  tier, equipped ability id.

This also fixes a second problem. Plan 1A pushes the whole state to the owner at 1 Hz
unconditionally, which will visibly snap back any client-side prediction this plan introduces.
The split makes the private payload change-driven rather than periodic.

### AMENDMENT 3 (performance) — one packet per effect, not thirty-six

`FireFists`' placeholder trail issues up to 36 separate `level.sendParticles(...)` calls per cast,
each a packet broadcast to every tracking player, at up to one cast per 8 ticks. This plan keeps
that shape in `spawnTrailVfx`.

Send **one** packet carrying the ray endpoints and let the client tessellate the trail. The
development machine is 16 GB and frequently near its memory ceiling; this is exactly the avoidable
traffic that makes the Low and Medium quality settings fail to help.
