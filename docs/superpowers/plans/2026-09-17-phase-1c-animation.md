# Phase 1C — Player Animation Layer

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Bending moves stop being a particle burst tied to a keypress and become a martial-arts
technique with a body. Triggering Fire Fists windup->release->recover is one line from the
ability class, the pose is authored in Blockbench and driven by playerAnimator layered over the
vanilla pose (walking and looking still work), a bystander on another client sees the same
windup a firebender's own client predicts, and first person shows arms only.

**Architecture:** Everything that decides *what a pose looks like at a given time* — clip
bookkeeping, easing, keyframe sampling, the literal Fire Fists pose data — is plain Java with no
`net.minecraft.*`, `net.minecraftforge.*` or `dev.kosmx.*` imports, so it is JUnit-testable and so
the Python mirror-preview script can duplicate the same constants and render them without a game
(master spec 11). Everything that touches playerAnimator or Minecraft's entity/render types lives
in `client/anim/`, is client-only, and is thin: it looks up a clip name from the pure
`AnimationBinding` and hands it to playerAnimator. The server never imports a `dev.kosmx.*` class
— playerAnimator's own registry and factory classes are `@Environment(EnvType.CLIENT)`, so a
dedicated server could not load them even by accident. The server's only job is to tell every
client that can see the bender which phase to play, via a new packet pair alongside Plan 1A's
`CUseAbilityPacket`.

**Tech Stack:** Minecraft 1.20.1, Forge 47.4.23, Java 17, ForgeGradle 6, JUnit 5,
playerAnimator 1.0.2-rc1+1.20 (`dev.kosmx.player-anim:player-animation-lib-forge`), Python 3 +
Pillow for the mirror-preview script.

**Spec:**
- `docs/superpowers/specs/2026-09-17-avatar-bending-arts-design.md` (master, section 5.2 for the
  `AnimationBinding` primitive, section 7 for the animation requirement in full)
- `docs/superpowers/specs/2026-09-17-fire-nation-design.md` (ability 1, Fire Fists, whose
  "Animation reference" column is this plan's Task 3 content)

**Consumes from Plan 1A:** `Ability` / `ServerAbility` / `AbilityContext` (ability/), `BenderState`
/ `BenderData` / `BenderCapability.sync(ServerPlayer)` (core/), `Net.CHANNEL` /
`Net.register()` / `Net.sendToClient` / `Net.sendToServer` (network/), `Abilities.REGISTRY` /
`Abilities.bootstrap()` / `Abilities.FIRE_FISTS` (ability/), `KeyBinds.BEND` (client/), and the
`FireFists` ability itself (ability/fire/), whose execution this plan wraps with animation
broadcasts without changing its damage/chi/cooldown behavior.

## Global Constraints

- Minecraft **1.20.1**, Forge **47.4.23**, Java **17**. Do not upgrade. (Forge was 47.3.0 when
  Plan 1A was written; the project has since moved to 47.4.23. Nothing in this plan is
  version-sensitive to that change.)
- mod_id is exactly `avatarbending`. Base package `com.avatarbending`, matching Plan 1A.
- **playerAnimator packaging is resolved; do not re-solve it.** The only Forge 1.20.1 build of
  playerAnimator (`dev.kosmx.player-anim:player-animation-lib-forge:1.0.2-rc1+1.20`) ships
  `playerAnimator-common.mixins.json` with `"compatibilityLevel": "JAVA_16"` against Java 17
  bytecode, which crashes mixin transformation. `build.gradle`'s `patchPlayerAnimMixinCompat` task
  rewrites that one field to `JAVA_17`, and the patched jar is bundled into our mod via JarJar at
  `META-INF/jarjar/player-animation-lib-forge-patched-1.0.2-rc1-1.20.jar`. Treat a working,
  bundled playerAnimator as a given for every task below.
- **playerAnimator's real package is `dev.kosmx.playerAnim`** (singular, no trailing "ator") —
  verified against the library's own `dev` branch source, not guessed. The classes this plan
  uses, with the exact source file each was verified against:
  - `dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry` — client-only
    (`@Environment(EnvType.CLIENT)`); `getAnimation(ResourceLocation)` returns the
    `KeyframeAnimation` loaded from `assets/<modid>/player_animation/*.json`, keyed by the
    **animation's own `"name"` field inside the GeckoLib-format JSON**, not by the JSON filename.
  - `dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory` — `ANIMATION_DATA_FACTORY
    .registerFactory(ResourceLocation id, int priority, PlayerAnimationFactory factory)`; the
    factory runs once per constructed `AbstractClientPlayer` (local **and** remote — every
    player rendered on every client is an `AbstractClientPlayer`, which is exactly what makes
    "every client that can see the player" work with no extra bookkeeping) and its return value
    is auto-registered into that player's associated data under `id`.
  - `dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess` — `getPlayerAnimLayer
    (AbstractClientPlayer)` returns the player's `AnimationStack`;
    `getPlayerAssociatedData(AbstractClientPlayer).get/set(ResourceLocation, IAnimation)` reads
    back what a factory registered.
  - `dev.kosmx.playerAnim.api.layered.ModifierLayer<IAnimation>` — `setAnimation(T)`,
    `replaceAnimationWithFade(AbstractFadeModifier, T newAnimation)`,
    `replaceAnimationWithFade(..., boolean fadeFromNothing)`, `getAnimation()`.
  - `dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer` — `new
    KeyframeAnimationPlayer(KeyframeAnimation)`; `.isActive()`; `.setFirstPersonMode
    (FirstPersonMode)` and `.setFirstPersonConfiguration(FirstPersonConfiguration)`, both
    chainable (Lombok `@Accessors(chain = true)`).
  - `dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier` — `standardFadeIn(int
    lengthTicks, Ease ease)`.
  - `dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode` — `THIRD_PERSON_MODEL` renders the
    third-person arm/item meshes in first person, which is this plan's arm-only variant.
  - `dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration` — `setShowRightArm(boolean)`,
    `setShowLeftArm(boolean)`, `setShowRightItem(boolean)`, `setShowLeftItem(boolean)`, chainable.
  - `dev.kosmx.playerAnim.core.util.Ease` — the library's own easing enum, distinct from this
    plan's pure `com.avatarbending.primitive.Ease` (Task 2). Only referenced by name in comments.
  - Animation JSON accepts either playerAnimator's native "emote" format or **GeckoLib's bedrock
    animation format** (`format_version`, `animations: { "<key>": { "animation_length", "loop",
    "bones": {...} } }`) — confirmed by reading `GeckoLibSerializer.java` directly. This plan
    authors GeckoLib format because that is what Blockbench exports.
  - **Sign convention (load-bearing, easy to get backwards):** `GeckoLibSerializer.readCollection`
    negates the X and Y components of a `"rotation"` vector on import (pitch and yaw), but not Z
    (roll). A JSON `"rotation": {"vector": [90, 0, 0]}` on `right_arm` loads as **pitch = -90
    degrees** in playerAnimator's own convention. Task 3 states the sign conversion at every
    number for exactly this reason.
  - The six body parts plus the whole-player bone are exactly: `head`, `torso`, `right_arm`,
    `left_arm`, `right_leg`, `left_leg` (the model's six parts) and `body` (the extra bone that
    transforms the whole player) — confirmed against `KeyframeAnimation.AnimationBuilder`'s
    `bodyParts` map (`head`, `body`, `rightArm`, `leftArm`, `rightLeg`, `leftLeg`, `torso`, plus
    `leftItem`/`rightItem` for held-item offsets). JSON bone keys are snake_case
    (`right_arm`) and converted to this camelCase internally.
- **Pure-logic requirement, stricter than Plan 1A's:** every class under `primitive/` introduced
  by this plan (`AnimationPhase`, `AnimationClipSet`, `AnimationBinding`, `Ease`, `BoneKeyframe`,
  `BoneTrack`, `AnimationChaining`) and the ability-side pose data
  (`ability/fire/FireFistsAnimation`) must not import `net.minecraft.*`, `net.minecraftforge.*` or
  `dev.kosmx.*`. These are the classes the Python mirror script mirrors; if they touch Minecraft
  types they stop being testable without a game and the mirror script stops being able to import
  their numbers by inspection.
- **Server never touches playerAnimator.** `client/anim/` classes are the only ones that import
  `dev.kosmx.playerAnim.*`, and every file in `client/anim/` is registered with
  `Dist.CLIENT` exactly like Plan 1A's `client/KeyBinds.java`.
- **Client predicts, server confirms, matching master spec 5.1.** Windup starts on the acting
  player's own screen the instant the key goes down — zero latency — and is confirmed (and
  broadcast to everyone else who can see the player) by a packet the server sends after a cheap
  validation. The server is authoritative for whether Fire Fists actually fires (unchanged from
  Plan 1A); it is not the bottleneck for how soon the charge pose appears.
- Every task ends with a passing test run and a commit.

---

## File Structure

| File | Responsibility |
|---|---|
| `primitive/AnimationPhase.java` | enum WINDUP / LOOP / RELEASE / RECOVER / MODIFIER. Pure. |
| `primitive/AnimationClipSet.java` | one ability's four clip names. Pure. |
| `primitive/AnimationBinding.java` | ability id -> `AnimationClipSet`, the primitive named in master spec 5.2. Pure. |
| `primitive/Ease.java` | easing curve enum shared by our pose math and the JSON's `easing` strings. Pure. |
| `primitive/BoneKeyframe.java` | one (time, value, ease) sample on one axis. Pure. |
| `primitive/BoneTrack.java` | a sorted list of `BoneKeyframe`, sampled at any time. Pure. |
| `primitive/AnimationChaining.java` | the windup->loop trigger predicate. Pure. |
| `ability/fire/FireFistsAnimation.java` | Fire Fists' literal pose data in `BoneTrack`s, mirrored by the JSON and by Python. Pure. |
| `assets/avatarbending/player_animation/fire_fists_windup.json` | chamber to bow stance |
| `assets/avatarbending/player_animation/fire_fists_release.json` | corkscrew punch + snap-back recover |
| `assets/avatarbending/player_animation/fire_fists_charge_loop.json` | horse-stance double-fist breathing loop |
| `client/anim/PlayerAnimSetup.java` | registers the `ModifierLayer` factory at client setup |
| `client/anim/PlayerAnimDriver.java` | plays a phase on a given `AbstractClientPlayer`; owns the charging map and the windup->loop chain tick |
| `network/CBeginChargePacket.java` | client -> server: "I started charging ability X" |
| `network/SPlayAnimationPacket.java` | server -> client, broadcast to trackers: "entity N plays phase P of ability X" |
| `network/ClientAnimationHandler.java` | isolates `dev.kosmx.playerAnim.*` / `Minecraft.getInstance()` calls out of the packet record classes |
| `network/CUseAbilityPacket.java` | **modified**: broadcasts RELEASE on success, RECOVER on refusal |
| `network/Net.java` | **modified**: registers the two new packets |
| `client/KeyBinds.java` | **modified**: predicts WINDUP locally on key-down, sends `CBeginChargePacket` |
| `ability/Abilities.java` | **modified**: adds `Abilities.ANIMATIONS` and registers Fire Fists' clip set in `bootstrap()` |
| `build_scripts/anim_preview/fire_fists_pose.py` | Python mirror of `FireFistsAnimation`'s constants |
| `build_scripts/anim_preview/render_pose_strip.py` | generic renderer: pose function -> PNG strip |

---

### Task 1: AnimationPhase, AnimationClipSet, AnimationBinding

The primitive named in master spec 5.2: `ability -> { windup, loop, release, modifier }`. Note
there is no fifth `recover` field — a successful release's recovery is the tail of its own
`release` clip (the "sharp snap-back" is just the second half of that clip's keyframes), so it
needs no separate slot. `RECOVER` still exists as a **phase** (used over the network, Task 5) for
the one case a clip can't cover: an ability that was charging and then failed to fire (chi ran
out, cooldown ticked over mid-hold) has no "release" clip to fall back into, so `RECOVER` as a
phase means "fade whatever is playing back to nothing," looked up from no clip at all.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/AnimationPhase.java`
- Create: `src/main/java/com/avatarbending/primitive/AnimationClipSet.java`
- Create: `src/main/java/com/avatarbending/primitive/AnimationBinding.java`
- Test: `src/test/java/com/avatarbending/primitive/AnimationBindingTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `enum AnimationPhase { WINDUP, LOOP, RELEASE, RECOVER, MODIFIER }`;
  `record AnimationClipSet(String windup, String loop, String release, String modifier)`;
  `AnimationBinding.register(String abilityId, AnimationClipSet)`;
  `Optional<AnimationClipSet> AnimationBinding.get(String abilityId)`;
  `Optional<String> AnimationBinding.clipFor(String abilityId, AnimationPhase phase)`.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnimationBindingTest {

    private static final String FIRE_FISTS = "avatarbending:fire_fists";

    private AnimationBinding binding;

    @BeforeEach
    void setUp() {
        binding = new AnimationBinding();
        binding.register(FIRE_FISTS, new AnimationClipSet(
                "avatarbending:fire_fists_windup",
                "avatarbending:fire_fists_charge_loop",
                "avatarbending:fire_fists_release",
                null));
    }

    @Test
    void clipForReturnsTheRegisteredClip() {
        assertEquals("avatarbending:fire_fists_windup",
                binding.clipFor(FIRE_FISTS, AnimationPhase.WINDUP).orElseThrow());
        assertEquals("avatarbending:fire_fists_release",
                binding.clipFor(FIRE_FISTS, AnimationPhase.RELEASE).orElseThrow());
    }

    @Test
    void recoverNeverResolvesToAClip() {
        assertTrue(binding.clipFor(FIRE_FISTS, AnimationPhase.RECOVER).isEmpty(),
                "recovery is the tail of the release clip, not its own registered clip");
    }

    @Test
    void missingOptionalSlotIsEmptyNotNull() {
        assertTrue(binding.clipFor(FIRE_FISTS, AnimationPhase.MODIFIER).isEmpty());
    }

    @Test
    void unknownAbilityIsEmptyForEveryPhase() {
        for (AnimationPhase phase : AnimationPhase.values()) {
            assertTrue(binding.clipFor("avatarbending:nope", phase).isEmpty());
        }
    }

    @Test
    void registeringADuplicateIdThrows() {
        AnimationClipSet again = new AnimationClipSet("a", null, "b", null);
        assertThrows(IllegalArgumentException.class, () -> binding.register(FIRE_FISTS, again));
    }

    @Test
    void getReturnsTheWholeClipSet() {
        AnimationClipSet set = binding.get(FIRE_FISTS).orElseThrow();
        assertEquals("avatarbending:fire_fists_charge_loop", set.loop());
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*AnimationBindingTest*' --console=plain`
Expected: FAIL — cannot find symbol `AnimationBinding`.

- [ ] **Step 3: Implement `AnimationPhase`**

```java
package com.avatarbending.primitive;

/**
 * The three-beat lifecycle from master spec 7.2, plus MODIFIER for the R-click variant.
 * RECOVER is not backed by a registered clip (see AnimationBinding) — it means "fade to
 * nothing," used when a charge is abandoned instead of released.
 */
public enum AnimationPhase {
    WINDUP, LOOP, RELEASE, RECOVER, MODIFIER
}
```

- [ ] **Step 4: Implement `AnimationClipSet`**

```java
package com.avatarbending.primitive;

/**
 * One ability's four animation clips, named by the master spec 5.2 primitive:
 * {@code ability -> { windup, loop, release, modifier }}.
 * Clip names are this mod's own animation ids (e.g. {@code "avatarbending:fire_fists_windup"}),
 * resolved to a loaded {@code KeyframeAnimation} only in {@code client/anim}, which is the one
 * place allowed to import playerAnimator.
 *
 * @param windup   required: the charge-up pose.
 * @param loop     optional: held while charge continues past the windup's length. Null if the
 *                 ability has no charge-hold stance (a tap-only ability).
 * @param release  required: the strike itself, whose tail keyframes ARE the recovery.
 * @param modifier optional: the R-click variant's clip. Null until the ability has one.
 */
public record AnimationClipSet(String windup, String loop, String release, String modifier) {
    public AnimationClipSet {
        if (windup == null || windup.isBlank()) throw new IllegalArgumentException("windup clip is required");
        if (release == null || release.isBlank()) throw new IllegalArgumentException("release clip is required");
    }
}
```

- [ ] **Step 5: Implement `AnimationBinding`**

```java
package com.avatarbending.primitive;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Id to clip-set lookup. Pure logic: no Minecraft types, mirrors AbilityRegistry's shape. */
public class AnimationBinding {
    private final Map<String, AnimationClipSet> byAbility = new LinkedHashMap<>();

    public void register(String abilityId, AnimationClipSet clips) {
        if (byAbility.putIfAbsent(abilityId, clips) != null) {
            throw new IllegalArgumentException("Duplicate animation binding for: " + abilityId);
        }
    }

    public Optional<AnimationClipSet> get(String abilityId) {
        return Optional.ofNullable(byAbility.get(abilityId));
    }

    /** Empty for RECOVER always, and for any phase whose slot is null for this ability. */
    public Optional<String> clipFor(String abilityId, AnimationPhase phase) {
        AnimationClipSet clips = byAbility.get(abilityId);
        if (clips == null) return Optional.empty();
        String clip = switch (phase) {
            case WINDUP -> clips.windup();
            case LOOP -> clips.loop();
            case RELEASE -> clips.release();
            case MODIFIER -> clips.modifier();
            case RECOVER -> null;
        };
        return Optional.ofNullable(clip);
    }

    public void clear() { byAbility.clear(); }
}
```

- [ ] **Step 6: Run the tests**

Run: `./gradlew test --tests '*AnimationBindingTest*' --console=plain`
Expected: PASS, 6 tests.

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/avatarbending/primitive/AnimationPhase.java \
        src/main/java/com/avatarbending/primitive/AnimationClipSet.java \
        src/main/java/com/avatarbending/primitive/AnimationBinding.java \
        src/test/java/com/avatarbending/primitive/AnimationBindingTest.java
git commit -m "feat(primitive): add AnimationBinding, the ability-to-clip-set primitive from spec 5.2"
```

---
### Task 2: Ease, BoneKeyframe, BoneTrack — pure keyframe math

This is the "pose function" the master spec's mirror-preview pattern (section 11) needs: a way to
ask "what angle is this bone at, at this time" without a game running. Task 3's Fire Fists pose
data is built from these, and Task 7's Python script re-implements the same sampling so it can
render what Task 3 authored without launching Minecraft.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/Ease.java`
- Create: `src/main/java/com/avatarbending/primitive/BoneKeyframe.java`
- Create: `src/main/java/com/avatarbending/primitive/BoneTrack.java`
- Test: `src/test/java/com/avatarbending/primitive/BoneTrackTest.java`

**Interfaces:**
- Consumes: nothing
- Produces: `enum Ease { LINEAR, EASE_IN_QUAD, EASE_OUT_QUAD, EASE_IN_OUT_QUAD }` with `float
  apply(float t)` and `String jsonName()`; `record BoneKeyframe(float timeSeconds, float
  valueDegrees, Ease ease)`; `BoneTrack(BoneKeyframe...)` with `float sample(float timeSeconds)`.

- [ ] **Step 1: Write the failing test**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BoneTrackTest {

    @Test
    void linearInterpolatesHalfwayBetweenTwoKeyframes() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 10f, Ease.LINEAR));
        assertEquals(5f, track.sample(0.5f), 0.001f);
    }

    @Test
    void easeOutQuadFrontLoadsMotionComparedToLinear() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 100f, Ease.EASE_OUT_QUAD));
        float atHalf = track.sample(0.5f);
        assertTrue(atHalf > 50f, "ease-out should be further along than linear by the midpoint");
    }

    @Test
    void easeInQuadBackLoadsMotionComparedToLinear() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 100f, Ease.EASE_IN_QUAD));
        float atHalf = track.sample(0.5f);
        assertTrue(atHalf < 50f, "ease-in should lag behind linear by the midpoint");
    }

    @Test
    void samplingBeforeTheFirstKeyframeClampsToItsValue() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.5f, -30f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 0f, Ease.LINEAR));
        assertEquals(-30f, track.sample(0f), 0.001f);
    }

    @Test
    void samplingAfterTheLastKeyframeHoldsItsValue() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(0.5f, -30f, Ease.LINEAR));
        assertEquals(-30f, track.sample(5f), 0.001f);
    }

    @Test
    void aSingleKeyframeIsConstantEverywhere() {
        BoneTrack track = new BoneTrack(new BoneKeyframe(0.2f, 42f, Ease.LINEAR));
        assertEquals(42f, track.sample(0f), 0.001f);
        assertEquals(42f, track.sample(99f), 0.001f);
    }

    @Test
    void jsonNamesMatchBlockbenchsBedrockConvention() {
        assertEquals("linear", Ease.LINEAR.jsonName());
        assertEquals("easeInQuad", Ease.EASE_IN_QUAD.jsonName());
        assertEquals("easeOutQuad", Ease.EASE_OUT_QUAD.jsonName());
        assertEquals("easeInOutQuad", Ease.EASE_IN_OUT_QUAD.jsonName());
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*BoneTrackTest*' --console=plain`
Expected: FAIL — cannot find symbol `Ease` / `BoneKeyframe` / `BoneTrack`.

- [ ] **Step 3: Implement `Ease`**

```java
package com.avatarbending.primitive;

/**
 * A small easing set, distinct from playerAnimator's own {@code dev.kosmx.playerAnim.core.util.Ease}.
 * {@link #jsonName()} matches the strings Blockbench writes into its bedrock-format animation
 * export, so a value here and the JSON's {@code "easing"} field for the same keyframe read as
 * the same curve.
 */
public enum Ease {
    LINEAR {
        @Override public float apply(float t) { return t; }
        @Override public String jsonName() { return "linear"; }
    },
    EASE_IN_QUAD {
        @Override public float apply(float t) { return t * t; }
        @Override public String jsonName() { return "easeInQuad"; }
    },
    EASE_OUT_QUAD {
        @Override public float apply(float t) { return 1f - (1f - t) * (1f - t); }
        @Override public String jsonName() { return "easeOutQuad"; }
    },
    EASE_IN_OUT_QUAD {
        @Override public float apply(float t) {
            return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2) / 2f;
        }
        @Override public String jsonName() { return "easeInOutQuad"; }
    };

    /** @param t progress between the two keyframes, clamped to [0,1] by the caller */
    public abstract float apply(float t);

    public abstract String jsonName();
}
```

- [ ] **Step 4: Implement `BoneKeyframe`**

```java
package com.avatarbending.primitive;

/**
 * One sample on one axis of one bone.
 *
 * @param timeSeconds  when this keyframe occurs, matching the JSON's time-keyed object
 * @param valueDegrees the value at this keyframe, in degrees (this plan's convention throughout —
 *                     see Global Constraints for the sign flip playerAnimator applies on import)
 * @param ease         the curve used to approach THIS keyframe from the previous one
 */
public record BoneKeyframe(float timeSeconds, float valueDegrees, Ease ease) {}
```

- [ ] **Step 5: Implement `BoneTrack`**

```java
package com.avatarbending.primitive;

import java.util.Arrays;
import java.util.Comparator;

/** A sorted set of keyframes on one axis, sampled at any point in time. Pure logic. */
public class BoneTrack {
    private final BoneKeyframe[] keyframes;

    public BoneTrack(BoneKeyframe... keyframes) {
        if (keyframes.length == 0) throw new IllegalArgumentException("a track needs at least one keyframe");
        this.keyframes = keyframes.clone();
        Arrays.sort(this.keyframes, Comparator.comparingDouble(BoneKeyframe::timeSeconds));
    }

    public float sample(float timeSeconds) {
        if (timeSeconds <= keyframes[0].timeSeconds()) return keyframes[0].valueDegrees();
        BoneKeyframe last = keyframes[keyframes.length - 1];
        if (timeSeconds >= last.timeSeconds()) return last.valueDegrees();

        for (int i = 1; i < keyframes.length; i++) {
            BoneKeyframe after = keyframes[i];
            if (timeSeconds > after.timeSeconds()) continue;

            BoneKeyframe before = keyframes[i - 1];
            float span = after.timeSeconds() - before.timeSeconds();
            float t = span <= 0f ? 1f : (timeSeconds - before.timeSeconds()) / span;
            float eased = after.ease().apply(Math.max(0f, Math.min(1f, t)));
            return before.valueDegrees() + (after.valueDegrees() - before.valueDegrees()) * eased;
        }
        return last.valueDegrees();
    }
}
```

- [ ] **Step 6: Run the tests**

Run: `./gradlew test --tests '*BoneTrackTest*' --console=plain`
Expected: PASS, 7 tests.

- [ ] **Step 7: Run the whole suite so far and commit**

Run: `./gradlew test --console=plain`
Expected: PASS, all prior tests plus these 7.

```bash
git add src/main/java/com/avatarbending/primitive/Ease.java \
        src/main/java/com/avatarbending/primitive/BoneKeyframe.java \
        src/main/java/com/avatarbending/primitive/BoneTrack.java \
        src/test/java/com/avatarbending/primitive/BoneTrackTest.java
git commit -m "feat(primitive): add Ease/BoneKeyframe/BoneTrack pure keyframe sampling"
```

---
### Task 3: Fire Fists animation set — the worked example

Canon reference (Fire spec, ability 1, Animation reference column): *"Bow stance, hip rotation
drives a straight corkscrew punch, off-hand chambered at the ribs, sharp snap-back. Charged: both
fists chamber at the waist in a deep horse stance, then a double-palm thrust."* Northern Shaolin:
whole-body rotation driving the arm, explosive linear attack.

This task writes the same choreography twice on purpose: once as pure Java (`FireFistsAnimation`,
JUnit-testable, and what Task 7's Python script mirrors) and once as the actual Blockbench/GeckoLib
JSON playerAnimator loads. **Keep them in lockstep — this is the master spec 11 rule that mirror
scripts and the Java they mirror share their constants.** The double-palm thrust for a fully
charged release is deferred to Plan 1D alongside Fire Fists' other charge-scaling behavior; this
task's charge loop is the held stance, which is the animation-layer half of that mechanic.

**Files:**
- Create: `src/main/java/com/avatarbending/ability/fire/FireFistsAnimation.java`
- Create: `src/main/resources/assets/avatarbending/player_animation/fire_fists_windup.json`
- Create: `src/main/resources/assets/avatarbending/player_animation/fire_fists_release.json`
- Create: `src/main/resources/assets/avatarbending/player_animation/fire_fists_charge_loop.json`
- Modify: `src/main/java/com/avatarbending/ability/Abilities.java`
- Test: `src/test/java/com/avatarbending/ability/fire/FireFistsAnimationTest.java`

**Interfaces:**
- Consumes: `BoneTrack`, `BoneKeyframe`, `Ease` (primitive/), `AnimationBinding`,
  `AnimationClipSet` (primitive/)
- Produces: `FireFistsAnimation.WINDUP_SECONDS/RELEASE_SECONDS/CHARGE_LOOP_SECONDS`;
  `record Pose(float rightArmPitch, float rightArmRoll, float leftArmPitch, float torsoYaw)`;
  `FireFistsAnimation.windupPoseAt(float t)`, `.releasePoseAt(float t)`,
  `.chargeLoopPoseAt(float t)`; `Abilities.ANIMATIONS` (`AnimationBinding`)

- [ ] **Step 1: Write the failing pose test**

```java
package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireFistsAnimationTest {

    @Test
    void windupStartsNeutralAndEndsInTheBowStance() {
        FireFistsAnimation.Pose start = FireFistsAnimation.windupPoseAt(0f);
        assertEquals(0f, start.rightArmPitch(), 0.01f);

        FireFistsAnimation.Pose end = FireFistsAnimation.windupPoseAt(FireFistsAnimation.WINDUP_SECONDS);
        assertEquals(-30f, end.rightArmPitch(), 0.01f);
        assertEquals(-15f, end.torsoYaw(), 0.01f, "hips wind back before the punch");
    }

    @Test
    void releasePeaksAtFullExtensionPastTheFirstFifthOfASecond() {
        FireFistsAnimation.Pose peak = FireFistsAnimation.releasePoseAt(0.2f);
        assertEquals(-90f, peak.rightArmPitch(), 0.01f, "full corkscrew extension");
        assertEquals(90f, peak.rightArmRoll(), 0.01f, "forearm rotates through the punch");
        assertEquals(20f, peak.torsoYaw(), 0.01f, "hip rotation drives the arm, at its peak here");
    }

    @Test
    void releaseHoldsTheExtensionBrieflyBeforeSnappingBack() {
        FireFistsAnimation.Pose held = FireFistsAnimation.releasePoseAt(0.3f);
        assertTrue(held.rightArmPitch() < -80f, "still extended during the held beat");

        FireFistsAnimation.Pose recovered = FireFistsAnimation.releasePoseAt(FireFistsAnimation.RELEASE_SECONDS);
        assertEquals(-20f, recovered.rightArmPitch(), 0.01f, "sharp snap-back, recover is this clip's tail");
        assertEquals(0f, recovered.rightArmRoll(), 0.01f);
    }

    @Test
    void offHandStaysChamberedAtTheRibsThroughoutTheRelease() {
        assertEquals(-25f, FireFistsAnimation.releasePoseAt(0f).leftArmPitch(), 0.01f);
        assertEquals(-25f, FireFistsAnimation.releasePoseAt(0.35f).leftArmPitch(), 0.01f);
        assertEquals(-25f, FireFistsAnimation.releasePoseAt(FireFistsAnimation.RELEASE_SECONDS).leftArmPitch(), 0.01f);
    }

    @Test
    void chargeLoopWrapsSeamlessly() {
        FireFistsAnimation.Pose atZero = FireFistsAnimation.chargeLoopPoseAt(0f);
        FireFistsAnimation.Pose atLoopEnd = FireFistsAnimation.chargeLoopPoseAt(FireFistsAnimation.CHARGE_LOOP_SECONDS);
        assertEquals(atZero.rightArmPitch(), atLoopEnd.rightArmPitch(), 0.01f);

        FireFistsAnimation.Pose deepInHorseStance = FireFistsAnimation.chargeLoopPoseAt(0.5f);
        assertTrue(deepInHorseStance.rightArmPitch() < atZero.rightArmPitch(),
                "the breathing cycle deepens the horse stance at its midpoint");
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*FireFistsAnimationTest*' --console=plain`
Expected: FAIL — cannot find symbol `FireFistsAnimation`.

- [ ] **Step 3: Implement `FireFistsAnimation`**

```java
package com.avatarbending.ability.fire;

import com.avatarbending.primitive.BoneKeyframe;
import com.avatarbending.primitive.BoneTrack;
import com.avatarbending.primitive.Ease;

/**
 * Fire Fists' pose data (Fire spec, ability 1): "Bow stance, hip rotation drives a straight
 * corkscrew punch, off-hand chambered at the ribs, sharp snap-back. Charged: both fists chamber
 * at the waist in a deep horse stance."
 * <p>
 * Pure Java, no Minecraft or playerAnimator types — mirrored by the three JSON clips in
 * {@code assets/avatarbending/player_animation/} (Blockbench/GeckoLib format, loaded by
 * playerAnimator) and by {@code build_scripts/anim_preview/fire_fists_pose.py} (Task 7). All
 * three MUST agree; see the JSON files' header comments for the sign conversion between this
 * class's convention and the raw Blockbench rotation vectors.
 */
public final class FireFistsAnimation {
    private FireFistsAnimation() {}

    public static final float WINDUP_SECONDS = 0.5f;
    public static final float RELEASE_SECONDS = 0.7f;
    public static final float CHARGE_LOOP_SECONDS = 1.0f;

    // --- windup: chamber to the ribs, hips wind back into a bow stance ---
    private static final BoneTrack WINDUP_RIGHT_ARM_PITCH = new BoneTrack(
            new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
            new BoneKeyframe(0.3f, -35f, Ease.EASE_OUT_QUAD),
            new BoneKeyframe(0.5f, -30f, Ease.EASE_IN_OUT_QUAD));
    private static final BoneTrack WINDUP_TORSO_YAW = new BoneTrack(
            new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
            new BoneKeyframe(0.5f, -15f, Ease.EASE_IN_OUT_QUAD));

    // --- release: corkscrew punch, held beat at full extension, sharp snap-back (= recover) ---
    private static final BoneTrack RELEASE_RIGHT_ARM_PITCH = new BoneTrack(
            new BoneKeyframe(0.0f, -30f, Ease.LINEAR),
            new BoneKeyframe(0.2f, -90f, Ease.EASE_OUT_QUAD),
            new BoneKeyframe(0.35f, -85f, Ease.EASE_IN_QUAD),
            new BoneKeyframe(0.7f, -20f, Ease.EASE_IN_OUT_QUAD));
    private static final BoneTrack RELEASE_RIGHT_ARM_ROLL = new BoneTrack(
            new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
            new BoneKeyframe(0.2f, 90f, Ease.EASE_OUT_QUAD),
            new BoneKeyframe(0.35f, 90f, Ease.LINEAR),
            new BoneKeyframe(0.7f, 0f, Ease.EASE_IN_OUT_QUAD));
    private static final BoneTrack RELEASE_LEFT_ARM_PITCH = new BoneTrack(
            new BoneKeyframe(0.0f, -25f, Ease.LINEAR),
            new BoneKeyframe(0.7f, -25f, Ease.LINEAR));
    private static final BoneTrack RELEASE_TORSO_YAW = new BoneTrack(
            new BoneKeyframe(0.0f, -15f, Ease.LINEAR),
            new BoneKeyframe(0.2f, 20f, Ease.EASE_OUT_QUAD),
            new BoneKeyframe(0.7f, 0f, Ease.EASE_IN_OUT_QUAD));

    // --- charge loop: horse stance, both fists at the waist, subtle breathing ---
    private static final BoneTrack CHARGE_ARM_PITCH = new BoneTrack(
            new BoneKeyframe(0.0f, -40f, Ease.EASE_IN_OUT_QUAD),
            new BoneKeyframe(0.5f, -44f, Ease.EASE_IN_OUT_QUAD),
            new BoneKeyframe(1.0f, -40f, Ease.EASE_IN_OUT_QUAD));

    /** @param rightArmPitch/leftArmPitch degrees, 0 = hanging, negative = raised forward
     *  @param rightArmRoll degrees of forearm corkscrew, 0 = neutral
     *  @param torsoYaw degrees, negative = wound back, positive = rotated into the punch */
    public record Pose(float rightArmPitch, float rightArmRoll, float leftArmPitch, float torsoYaw) {}

    public static Pose windupPoseAt(float t) {
        return new Pose(WINDUP_RIGHT_ARM_PITCH.sample(t), 0f, 0f, WINDUP_TORSO_YAW.sample(t));
    }

    public static Pose releasePoseAt(float t) {
        return new Pose(
                RELEASE_RIGHT_ARM_PITCH.sample(t),
                RELEASE_RIGHT_ARM_ROLL.sample(t),
                RELEASE_LEFT_ARM_PITCH.sample(t),
                RELEASE_TORSO_YAW.sample(t));
    }

    public static Pose chargeLoopPoseAt(float t) {
        float loopT = t % CHARGE_LOOP_SECONDS;
        return new Pose(CHARGE_ARM_PITCH.sample(loopT), 0f, CHARGE_ARM_PITCH.sample(loopT), 0f);
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*FireFistsAnimationTest*' --console=plain`
Expected: PASS, 5 tests.

- [ ] **Step 5: Author the windup JSON**

Create `src/main/resources/assets/avatarbending/player_animation/fire_fists_windup.json`. Sign
conversion applied per Global Constraints: `rotation` vector components are `[-pitch, -yaw,
roll]`, so a Java pitch of -35 becomes a JSON X of 35.

```json
{
  "format_version": "1.8.0",
  "animations": {
    "fire_fists_windup": {
      "animation_length": 0.5,
      "loop": false,
      "bones": {
        "right_arm": {
          "rotation": {
            "0.0": { "vector": [0, 0, 0] },
            "0.3": { "vector": [35, 0, 0], "easing": "easeOutQuad" },
            "0.5": { "vector": [30, 0, 0], "easing": "easeInOutQuad" }
          }
        },
        "torso": {
          "rotation": {
            "0.0": { "vector": [0, 0, 0] },
            "0.5": { "vector": [0, 15, 0], "easing": "easeInOutQuad" }
          }
        }
      }
    }
  },
  "geckolib_format_version": 2
}
```

- [ ] **Step 6: Author the release JSON**

Create `src/main/resources/assets/avatarbending/player_animation/fire_fists_release.json`. The
`0.35` hold keyframe on `right_arm` and the snap-back to `0.7` are the "recover" beat baked into
this single clip, per Task 1's design note.

```json
{
  "format_version": "1.8.0",
  "animations": {
    "fire_fists_release": {
      "animation_length": 0.7,
      "loop": false,
      "bones": {
        "right_arm": {
          "rotation": {
            "0.0": { "vector": [30, 0, 0] },
            "0.2": { "vector": [90, 0, 90], "easing": "easeOutQuad" },
            "0.35": { "vector": [85, 0, 90], "easing": "easeInQuad" },
            "0.7": { "vector": [20, 0, 0], "easing": "easeInOutQuad" }
          }
        },
        "left_arm": {
          "rotation": {
            "0.0": { "vector": [25, 0, 0] },
            "0.7": { "vector": [25, 0, 0] }
          }
        },
        "torso": {
          "rotation": {
            "0.0": { "vector": [0, 15, 0] },
            "0.2": { "vector": [0, -20, 0], "easing": "easeOutQuad" },
            "0.7": { "vector": [0, 0, 0], "easing": "easeInOutQuad" }
          }
        }
      }
    }
  },
  "geckolib_format_version": 2
}
```

- [ ] **Step 7: Author the charge loop JSON**

Create `src/main/resources/assets/avatarbending/player_animation/fire_fists_charge_loop.json`.
`"loop": true` is what makes playerAnimator treat this as `isInfinite` (Global Constraints).

```json
{
  "format_version": "1.8.0",
  "animations": {
    "fire_fists_charge_loop": {
      "animation_length": 1.0,
      "loop": true,
      "bones": {
        "right_arm": {
          "rotation": {
            "0.0": { "vector": [40, 0, 0] },
            "0.5": { "vector": [44, 0, 0], "easing": "easeInOutQuad" },
            "1.0": { "vector": [40, 0, 0], "easing": "easeInOutQuad" }
          }
        },
        "left_arm": {
          "rotation": {
            "0.0": { "vector": [40, 0, 0] },
            "0.5": { "vector": [44, 0, 0], "easing": "easeInOutQuad" },
            "1.0": { "vector": [40, 0, 0], "easing": "easeInOutQuad" }
          }
        }
      }
    }
  },
  "geckolib_format_version": 2
}
```

- [ ] **Step 8: Register the clip set on `Abilities`**

Add to `src/main/java/com/avatarbending/ability/Abilities.java` (from Plan 1A):

```java
package com.avatarbending.ability;

import com.avatarbending.ability.fire.FireFists;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;

public final class Abilities {
    public static final AbilityRegistry REGISTRY = new AbilityRegistry();
    public static final AnimationBinding ANIMATIONS = new AnimationBinding();
    public static final FireFists FIRE_FISTS = new FireFists();

    private static boolean bootstrapped = false;

    private Abilities() {}

    public static synchronized void bootstrap() {
        if (bootstrapped) return;
        REGISTRY.register(FIRE_FISTS);
        ANIMATIONS.register(FIRE_FISTS.id(), new AnimationClipSet(
                "avatarbending:fire_fists_windup",
                "avatarbending:fire_fists_charge_loop",
                "avatarbending:fire_fists_release",
                null));
        bootstrapped = true;
    }
}
```

- [ ] **Step 9: Build (resource validity check) and run the full suite**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL. This does not yet load the JSON through playerAnimator (that starts
in Task 4) — this step only confirms the JSON parses as valid JSON and the module compiles.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/avatarbending/ability/fire/FireFistsAnimation.java \
        src/main/resources/assets/avatarbending/player_animation/fire_fists_windup.json \
        src/main/resources/assets/avatarbending/player_animation/fire_fists_release.json \
        src/main/resources/assets/avatarbending/player_animation/fire_fists_charge_loop.json \
        src/main/java/com/avatarbending/ability/Abilities.java \
        src/test/java/com/avatarbending/ability/fire/FireFistsAnimationTest.java
git commit -m "feat(fire): author the Fire Fists windup/release/charge-loop animation set"
```

---
### Task 4: playerAnimator client wiring

Registers the `ModifierLayer` every player gets (local and remote alike, since
`PlayerAnimationFactory` fires for every constructed `AbstractClientPlayer`) and the driver that
plays a clip on it, with the first-person arm-only variant from the SCOPE requirement. No network
yet — this task's own verification uses a temporary client-only debug command, the same pattern
Plan 1A used before scrolls existed (1A Task 8, Step 10).

**Files:**
- Create: `src/main/java/com/avatarbending/client/anim/PlayerAnimSetup.java`
- Create: `src/main/java/com/avatarbending/client/anim/PlayerAnimDriver.java`
- Create: `src/main/java/com/avatarbending/client/anim/AnimDebugCommand.java`

**Interfaces:**
- Consumes: `AnimationPhase`, `Abilities.ANIMATIONS` (Tasks 1, 3)
- Produces: `PlayerAnimSetup.LAYER_ID` (`ResourceLocation`); `PlayerAnimDriver.play(
  AbstractClientPlayer, ResourceLocation clipId, boolean armsOnly)`;
  `PlayerAnimDriver.recoverToNeutral(AbstractClientPlayer)`

No JUnit test for this task: every class it adds is `dev.kosmx.playerAnim`/Minecraft-aware by
necessity (rendering a pose on a player entity), which is exactly the boundary Global Constraints
draws around pure code. Its correctness is checked in-game in Step 4.

- [ ] **Step 1: Implement `PlayerAnimSetup`**

```java
package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Registers the ModifierLayer every player gets for bending animations. The factory fires once
 * per constructed AbstractClientPlayer, local or remote — which is the whole mechanism behind
 * "an animation triggered on one client's screen is visible on every client that renders that
 * player": each client's own rendering of a remote player IS an AbstractClientPlayer there too.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class PlayerAnimSetup {

    /** Id the bending layer is stored under in every player's animation-associated data. */
    public static final ResourceLocation LAYER_ID = new ResourceLocation(AvatarBending.MODID, "bending");
    private static final int PRIORITY = 1000; // above vanilla and any lower-priority mod layers

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID, PRIORITY, PlayerAnimSetup::createLayer);
    }

    private static IAnimation createLayer(AbstractClientPlayer player) {
        return new ModifierLayer<>();
    }
}
```

- [ ] **Step 2: Implement `PlayerAnimDriver`**

```java
package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Plays one clip on one player's bending ModifierLayer. This and PlayerAnimSetup are the only
 * classes allowed to import dev.kosmx.playerAnim.* (Global Constraints) — every call here must
 * happen on the client.
 */
public final class PlayerAnimDriver {
    private static final int FADE_TICKS = 4;

    private PlayerAnimDriver() {}

    @SuppressWarnings("unchecked")
    @Nullable
    static ModifierLayer<IAnimation> layerFor(AbstractClientPlayer player) {
        IAnimation stored = PlayerAnimationAccess.getPlayerAssociatedData(player).get(PlayerAnimSetup.LAYER_ID);
        return stored instanceof ModifierLayer<?> layer ? (ModifierLayer<IAnimation>) layer : null;
    }

    /**
     * Plays {@code clipId} on {@code player}, cross-fading from whatever is currently playing.
     * {@code armsOnly} selects the first-person arm-only variant: playerAnimator's
     * THIRD_PERSON_MODEL first-person mode renders the third-person arm/item meshes in first
     * person instead of vanilla's own first-person arm, so the same clip drives both views.
     */
    public static void play(AbstractClientPlayer player, ResourceLocation clipId, boolean armsOnly) {
        ModifierLayer<IAnimation> layer = layerFor(player);
        if (layer == null) return;

        var clip = PlayerAnimationRegistry.getAnimation(clipId);
        if (clip == null) {
            AvatarBending.LOGGER.warn("No player animation registered for {}", clipId);
            return;
        }

        KeyframeAnimationPlayer clipPlayer = new KeyframeAnimationPlayer(clip);
        if (armsOnly) {
            clipPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL)
                    .setFirstPersonConfiguration(new FirstPersonConfiguration()
                            .setShowRightArm(true)
                            .setShowLeftArm(true)
                            .setShowRightItem(true)
                            .setShowLeftItem(true));
        } else {
            clipPlayer.setFirstPersonMode(FirstPersonMode.NONE);
        }

        layer.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(FADE_TICKS, dev.kosmx.playerAnim.core.util.Ease.LINEAR),
                clipPlayer);
    }

    /** AnimationPhase.RECOVER has no clip (Task 1) — this just fades back to nothing. */
    public static void recoverToNeutral(AbstractClientPlayer player) {
        ModifierLayer<IAnimation> layer = layerFor(player);
        if (layer == null) return;
        layer.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(FADE_TICKS, dev.kosmx.playerAnim.core.util.Ease.LINEAR),
                null);
    }

    /** Null if nothing is playing or the current layer holds something other than a keyframe clip. */
    @Nullable
    static KeyframeAnimationPlayer currentClip(AbstractClientPlayer player) {
        ModifierLayer<IAnimation> layer = layerFor(player);
        if (layer == null) return null;
        return layer.getAnimation() instanceof KeyframeAnimationPlayer kfp ? kfp : null;
    }
}
```

- [ ] **Step 3: Add a temporary debug command so this task is verifiable before Task 5's network exists**

`src/main/java/com/avatarbending/client/anim/AnimDebugCommand.java` — removed once Task 5 lands:

```java
package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class AnimDebugCommand {

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bendinganim")
                .then(Commands.argument("clip", StringArgumentType.word())
                    .executes(ctx -> {
                        var player = Minecraft.getInstance().player;
                        if (player == null) return 0;
                        String clip = StringArgumentType.getString(ctx, "clip");
                        PlayerAnimDriver.play(player,
                                new ResourceLocation(AvatarBending.MODID, "fire_fists_" + clip), false);
                        ctx.getSource().sendFeedback(Component.literal("Playing fire_fists_" + clip));
                        return 1;
                    })));
    }
}
```

- [ ] **Step 4: Verify in game**

Run: `./gradlew runClient`

```
/bendinganim windup
```

Your arms should chamber into the bow stance over about half a second and hold. Then:

```
/bendinganim release
```

The right arm should snap through the corkscrew punch and settle back near the guard position —
watch a third-person mirror (F5) to see the whole-body rotation. Walk and look around while the
clip plays: **you must still be able to turn your head and legs must still animate for
walking** — this is the "layered over the vanilla pose" requirement; if the whole body freezes,
the `ModifierLayer` priority or the factory registration is wrong.

```
/bendinganim charge_loop
```

Should hold the horse stance and loop seamlessly with no visible pop at the wrap point.

- [ ] **Step 5: Build and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL.

```bash
git add src/main/java/com/avatarbending/client/anim
git commit -m "feat(client): wire playerAnimator factory and driver, with a debug command to verify clips"
```

---
### Task 5: Network plumbing — animation visible to every client that can see the player

Two packets. `CBeginChargePacket` fires on key-down, before the eventual charge amount is even
known, purely so the server can broadcast the windup to bystanders while the acting client has
already started playing it with zero latency. `SPlayAnimationPacket` is that broadcast, and also
what confirms/overrides the acting client's own prediction with RELEASE or RECOVER once the
server knows whether the ability actually fired. Both are sent via
`PacketDistributor.TRACKING_ENTITY_AND_SELF`, Forge's own "every client currently rendering this
entity, plus the entity's own client" distributor — which is exactly the scope this plan's SCOPE
line asks for and requires no bookkeeping of our own about who can see whom.

**Files:**
- Create: `src/main/java/com/avatarbending/network/CBeginChargePacket.java`
- Create: `src/main/java/com/avatarbending/network/SPlayAnimationPacket.java`
- Create: `src/main/java/com/avatarbending/network/ClientAnimationHandler.java`
- Create: `src/main/java/com/avatarbending/network/AnimationSync.java`
- Modify: `src/main/java/com/avatarbending/network/CUseAbilityPacket.java` (Plan 1A)
- Modify: `src/main/java/com/avatarbending/network/Net.java` (Plan 1A)
- Modify: `src/main/java/com/avatarbending/client/KeyBinds.java` (Plan 1A)
- Delete: `src/main/java/com/avatarbending/client/anim/AnimDebugCommand.java` (Task 4's stand-in)

**Interfaces:**
- Consumes: `AnimationPhase`, `Abilities.ANIMATIONS`, `PlayerAnimDriver.play/recoverToNeutral`,
  `Net.CHANNEL`, `BenderData`, `BenderState`
- Produces: `AnimationSync.broadcastPhase(ServerPlayer, String abilityId, AnimationPhase)`;
  `CBeginChargePacket(String abilityId)`; `SPlayAnimationPacket(int entityId, String abilityId,
  AnimationPhase phase)`

- [ ] **Step 1: Implement `AnimationSync` (server-safe broadcast helper)**

```java
package com.avatarbending.network;

import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/**
 * Broadcasts an animation phase to every client tracking the player, plus the player's own
 * client, so a bystander sees the same pose the actor's own screen predicted. Never imports
 * dev.kosmx.playerAnim.* — server-safe, matching Global Constraints.
 */
public final class AnimationSync {
    private AnimationSync() {}

    public static void broadcastPhase(ServerPlayer player, String abilityId, AnimationPhase phase) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SPlayAnimationPacket(player.getId(), abilityId, phase));
    }
}
```

- [ ] **Step 2: Implement `CBeginChargePacket`**

```java
package com.avatarbending.network;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client to server: "I started charging this ability." Sent on key-down, before hold duration
 * (and therefore charge amount) is known — its only job is to let the server broadcast the
 * windup pose to bystanders. The acting client has already started playing it locally
 * (KeyBinds, Step 6) for zero-latency response, per master spec 5.1.
 */
public record CBeginChargePacket(String abilityId) {

    public static void encode(CBeginChargePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), 128);
    }

    public static CBeginChargePacket decode(FriendlyByteBuf buf) {
        return new CBeginChargePacket(buf.readUtf(128));
    }

    public static void handle(CBeginChargePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            BenderData.of(player).ifPresent(data -> {
                BenderState state = data.state();
                if (!state.getElement().isBender()) return;
                if (!state.hasLearned(msg.abilityId())) return;

                var maybe = Abilities.REGISTRY.get(msg.abilityId());
                if (maybe.isEmpty() || maybe.get().element() != state.getElement()) return;

                AnimationSync.broadcastPhase(player, msg.abilityId(), AnimationPhase.WINDUP);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
```

- [ ] **Step 3: Implement `SPlayAnimationPacket`**

```java
package com.avatarbending.network;

import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client, sent to every client tracking the entity plus the entity's own client:
 * "this entity now plays this phase of this ability's animation."
 */
public record SPlayAnimationPacket(int entityId, String abilityId, AnimationPhase phase) {

    public static void encode(SPlayAnimationPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId());
        buf.writeUtf(msg.abilityId(), 128);
        buf.writeEnum(msg.phase());
    }

    public static SPlayAnimationPacket decode(FriendlyByteBuf buf) {
        return new SPlayAnimationPacket(buf.readVarInt(), buf.readUtf(128), buf.readEnum(AnimationPhase.class));
    }

    public static void handle(SPlayAnimationPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientAnimationHandler.apply(msg.entityId(), msg.abilityId(), msg.phase()));
        ctx.get().setPacketHandled(true);
    }
}
```

- [ ] **Step 4: Implement `ClientAnimationHandler`**

```java
package com.avatarbending.network;

import com.avatarbending.ability.Abilities;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Isolated so SPlayAnimationPacket never touches client-only or dev.kosmx.playerAnim types on a
 * dedicated server, matching Plan 1A's ClientSyncHandler pattern exactly.
 */
public final class ClientAnimationHandler {
    private ClientAnimationHandler() {}

    public static void apply(int entityId, String abilityId, AnimationPhase phase) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        // Null means this client isn't currently tracking the entity (out of range, or it
        // despawned the same tick) — that IS "a client that can't see the player," and there is
        // simply nothing to animate for it.
        if (!(level.getEntity(entityId) instanceof AbstractClientPlayer player)) return;

        if (phase == AnimationPhase.RECOVER) {
            PlayerAnimDriver.recoverToNeutral(player);
            return;
        }
        Abilities.ANIMATIONS.clipFor(abilityId, phase).ifPresent(clipName ->
                PlayerAnimDriver.play(player, new ResourceLocation(clipName), true));
    }
}
```

- [ ] **Step 5: Modify `CUseAbilityPacket.handle` to broadcast RELEASE or RECOVER**

Replace the body of `CUseAbilityPacket` (Plan 1A) with:

```java
package com.avatarbending.network;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.primitive.AnimationPhase;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: "I want to fire this ability." Everything is re-checked server side. */
public record CUseAbilityPacket(String abilityId, float charge) {

    public static void encode(CUseAbilityPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.abilityId(), 128);
        buf.writeFloat(msg.charge());
    }

    public static CUseAbilityPacket decode(FriendlyByteBuf buf) {
        return new CUseAbilityPacket(buf.readUtf(128), buf.readFloat());
    }

    public static void handle(CUseAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            BenderData.of(player).ifPresent(data -> {
                boolean fired = tryFire(player, data.state(), msg);
                AnimationSync.broadcastPhase(player, msg.abilityId(),
                        fired ? AnimationPhase.RELEASE : AnimationPhase.RECOVER);
            });
        });
        ctx.get().setPacketHandled(true);
    }

    /** Unchanged validation and effects from Plan 1A, factored out so the single animation
     *  broadcast above can fire exactly once no matter which check failed. */
    private static boolean tryFire(ServerPlayer player, BenderState state, CUseAbilityPacket msg) {
        if (!state.getElement().isBender()) return false;
        if (!state.hasLearned(msg.abilityId())) return false;
        if (!state.cooldowns().isReady(msg.abilityId())) return false;

        var maybe = Abilities.REGISTRY.get(msg.abilityId());
        if (maybe.isEmpty()) return false;
        if (!(maybe.get() instanceof ServerAbility ability)) return false;
        if (ability.element() != state.getElement()) return false;
        if (!state.getTier().allows(ability.requiredTier())) return false;

        float charge = Math.max(0f, Math.min(1f, msg.charge()));
        float cost = ability.chiCost() * (1f + charge);
        if (!state.chi().spend(cost)) return false;

        state.cooldowns().set(ability.id(), ability.cooldownTicks());
        ability.execute(new AbilityContext(player, state, charge));
        BenderCapability.sync(player);
        return true;
    }
}
```

- [ ] **Step 6: Register the two new packets in `Net.register()`**

Add after the existing registrations, keeping the running `id++` sequence Plan 1A established:

```java
CHANNEL.registerMessage(id++, CBeginChargePacket.class,
        CBeginChargePacket::encode, CBeginChargePacket::decode, CBeginChargePacket::handle);
CHANNEL.registerMessage(id++, SPlayAnimationPacket.class,
        SPlayAnimationPacket::encode, SPlayAnimationPacket::decode, SPlayAnimationPacket::handle);
```

- [ ] **Step 7: Send `CBeginChargePacket` and predict the windup locally in `KeyBinds`**

Replace `KeyBinds`'s tick-tracking fields and `onClientTick` (Plan 1A):

```java
private static int heldTicks = 0;
private static boolean charging = false;

@SubscribeEvent
public static void onClientTick(TickEvent.ClientTickEvent event) {
    if (event.phase != TickEvent.Phase.END) return;
    Minecraft mc = Minecraft.getInstance();
    if (mc.player == null || mc.screen != null) { resetCharge(); return; }

    if (BEND.isDown()) {
        if (!charging) {
            charging = true;
            beginCharge(mc);
        }
        if (heldTicks < MAX_CHARGE_TICKS) heldTicks++;
        return;
    }

    if (charging) {
        float charge = Math.min(1f, heldTicks / (float) MAX_CHARGE_TICKS);
        resetCharge();
        BenderData.of(mc.player).ifPresent(data -> {
            String equipped = data.state().getEquipped();
            if (!equipped.isEmpty()) {
                Net.sendToServer(new CUseAbilityPacket(equipped, charge));
            }
        });
    }
}

/** Zero-latency local prediction (master spec 5.1): play the windup on this client immediately
 *  rather than waiting for the server's own broadcast to loop back to it. */
private static void beginCharge(Minecraft mc) {
    BenderData.of(mc.player).ifPresent(data -> {
        String equipped = data.state().getEquipped();
        if (equipped.isEmpty()) return;
        Net.sendToServer(new CBeginChargePacket(equipped));
        com.avatarbending.ability.Abilities.ANIMATIONS
                .clipFor(equipped, com.avatarbending.primitive.AnimationPhase.WINDUP)
                .ifPresent(clip -> com.avatarbending.client.anim.PlayerAnimDriver.play(
                        mc.player, new net.minecraft.resources.ResourceLocation(clip), true));
    });
}

private static void resetCharge() {
    heldTicks = 0;
    charging = false;
}
```

- [ ] **Step 8: Delete Task 4's debug command**

```bash
git rm src/main/java/com/avatarbending/client/anim/AnimDebugCommand.java
```

- [ ] **Step 9: Verify in game — single player**

Run: `./gradlew runClient`. `/bending awaken fire` and `/bending learn "avatarbending:fire_fists"`
(Plan 1A's debug command). Tap **V** at a mob: windup, corkscrew punch, snap-back should play
back to back with no visible gap or pop, and the mob still takes damage and ignites exactly as
Plan 1A verified. Hold **V**: the windup plays once and then holds its last frame (Task 6 adds the
seamless loop hand-off) until release.

- [ ] **Step 10: Verify in game — a bystander sees it too**

This is the requirement this task exists for. Start a LAN world (`Open to LAN` from the pause
menu) and join with a second Minecraft instance/account as a spectator standing near the first
player.
1. Player A holds **V** and keeps holding it. **Player B must see Player A's arms chamber into
   the bow stance at the same time Player A does** — not only once A releases the punch.
2. Player A releases. Player B sees the same corkscrew punch and snap-back A sees on their own
   screen.
3. Move Player B far enough away to unload Player A's entity, then have Player A use Fire Fists
   again — Player B's client must not error or spam the log; it simply receives nothing to
   animate, per `ClientAnimationHandler`'s null check.

If Player B only sees the punch and never the windup, `CBeginChargePacket` or its broadcast is
wrong, not the render pipeline — check that Step 2's handler actually reaches
`AnimationSync.broadcastPhase` before debugging further downstream.

- [ ] **Step 11: Run the full suite (no regressions in the pure layers) and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL, all prior tests still passing (this task adds no new pure code, so no
new test count).

```bash
git add -A
git commit -m "feat(network): broadcast bending animation phases to every client tracking the player"
```

---
### Task 6: Windup-to-loop chaining and recover-on-cancel

Task 5 leaves a gap: holding **V** past the windup's half-second plays the windup once and then
sits on its last frame — it never hands off to the charge-stance loop, and if the ability fails to
fire (chi runs dry mid-hold) the pose never resets. Both are the same missing piece: something has
to watch "is this player still charging, and did their current clip finish" **for every rendered
player**, not just the local one, since a bystander mid-charge needs to see the hand-off too.

**Files:**
- Create: `src/main/java/com/avatarbending/primitive/AnimationChaining.java`
- Create: `src/main/java/com/avatarbending/client/anim/PlayerAnimChainTicker.java`
- Modify: `src/main/java/com/avatarbending/client/anim/PlayerAnimDriver.java` (add the charging map)
- Modify: `src/main/java/com/avatarbending/network/ClientAnimationHandler.java` (drive the map)
- Test: `src/test/java/com/avatarbending/primitive/AnimationChainingTest.java`

**Interfaces:**
- Consumes: `AnimationPhase`, `Abilities.ANIMATIONS`, `KeyframeAnimationPlayer.isActive()`
- Produces: `AnimationChaining.shouldStartLoop(boolean stillCharging, boolean
  windupStillPlaying)`; `PlayerAnimDriver.beginCharging/stopCharging(AbstractClientPlayer,
  String)`; `PlayerAnimDriver.tickChaining(Iterable<AbstractClientPlayer>)`

- [ ] **Step 1: Write the failing test for the pure chaining rule**

```java
package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnimationChainingTest {

    @Test
    void startsTheLoopOnceWindupFinishesWhileStillHeld() {
        assertTrue(AnimationChaining.shouldStartLoop(true, false));
    }

    @Test
    void staysOnWindupWhileItIsStillPlaying() {
        assertFalse(AnimationChaining.shouldStartLoop(true, true));
    }

    @Test
    void doesNothingOnceTheKeyHasAlreadyBeenReleased() {
        assertFalse(AnimationChaining.shouldStartLoop(false, false));
        assertFalse(AnimationChaining.shouldStartLoop(false, true));
    }
}
```

- [ ] **Step 2: Run it to make sure it fails**

Run: `./gradlew test --tests '*AnimationChainingTest*' --console=plain`
Expected: FAIL — cannot find symbol `AnimationChaining`.

- [ ] **Step 3: Implement `AnimationChaining`**

```java
package com.avatarbending.primitive;

/**
 * The windup-to-loop hand-off rule: once a charge's windup clip has finished playing and the
 * player is still holding the ability, switch to its charge-stance loop. Pure so the condition
 * is unit-testable independent of playerAnimator's own isActive() plumbing, which is what
 * actually supplies windupStillPlaying at runtime (client/anim/PlayerAnimDriver, Step 5).
 */
public final class AnimationChaining {
    private AnimationChaining() {}

    public static boolean shouldStartLoop(boolean stillCharging, boolean windupStillPlaying) {
        return stillCharging && !windupStillPlaying;
    }
}
```

- [ ] **Step 4: Run the tests**

Run: `./gradlew test --tests '*AnimationChainingTest*' --console=plain`
Expected: PASS, 3 tests.

- [ ] **Step 5: Add the charging map to `PlayerAnimDriver`**

Add to `PlayerAnimDriver` (Task 4):

```java
// --- charging state, driven by ClientAnimationHandler and read by PlayerAnimChainTicker ---

private static final class ChargeState {
    final String abilityId;
    boolean loopStarted = false;
    ChargeState(String abilityId) { this.abilityId = abilityId; }
}

private static final java.util.Map<Integer, ChargeState> CHARGING = new java.util.HashMap<>();

public static void beginCharging(AbstractClientPlayer player, String abilityId) {
    CHARGING.put(player.getId(), new ChargeState(abilityId));
}

public static void stopCharging(AbstractClientPlayer player) {
    CHARGING.remove(player.getId());
}

/**
 * Called once per client tick (PlayerAnimChainTicker) for every currently rendered player.
 * Once a charging player's windup clip finishes, switches them to their ability's loop clip
 * exactly once, using {@link AnimationChaining#shouldStartLoop}. Self-cleans entries for
 * players no longer loaded on this client.
 */
public static void tickChaining(Iterable<AbstractClientPlayer> players) {
    var loaded = new java.util.HashSet<Integer>();
    for (AbstractClientPlayer player : players) {
        loaded.add(player.getId());
        ChargeState state = CHARGING.get(player.getId());
        if (state == null || state.loopStarted) continue;

        KeyframeAnimationPlayer current = currentClip(player);
        boolean windupStillPlaying = current != null && current.isActive();
        if (com.avatarbending.primitive.AnimationChaining.shouldStartLoop(true, windupStillPlaying)) {
            com.avatarbending.ability.Abilities.ANIMATIONS
                    .clipFor(state.abilityId, com.avatarbending.primitive.AnimationPhase.LOOP)
                    .ifPresent(clip -> {
                        play(player, new ResourceLocation(clip), true);
                        state.loopStarted = true;
                    });
        }
    }
    CHARGING.keySet().retainAll(loaded);
}
```

- [ ] **Step 6: Drive the map from `ClientAnimationHandler`**

Replace `ClientAnimationHandler.apply` (Task 5) with:

```java
public static void apply(int entityId, String abilityId, AnimationPhase phase) {
    var level = Minecraft.getInstance().level;
    if (level == null) return;
    if (!(level.getEntity(entityId) instanceof AbstractClientPlayer player)) return;

    switch (phase) {
        case RECOVER -> {
            PlayerAnimDriver.stopCharging(player);
            PlayerAnimDriver.recoverToNeutral(player);
        }
        case WINDUP -> {
            PlayerAnimDriver.beginCharging(player, abilityId);
            Abilities.ANIMATIONS.clipFor(abilityId, phase).ifPresent(clip ->
                    PlayerAnimDriver.play(player, new ResourceLocation(clip), true));
        }
        case RELEASE -> {
            PlayerAnimDriver.stopCharging(player);
            Abilities.ANIMATIONS.clipFor(abilityId, phase).ifPresent(clip ->
                    PlayerAnimDriver.play(player, new ResourceLocation(clip), true));
        }
        default -> Abilities.ANIMATIONS.clipFor(abilityId, phase).ifPresent(clip ->
                PlayerAnimDriver.play(player, new ResourceLocation(clip), true));
    }
}
```

`WINDUP` and `RELEASE` both start a clip in addition to their charging-map bookkeeping, so this is
not simplifiable to one shared branch without losing that bookkeeping — kept explicit rather than
collapsed, matching this plan's no-hidden-behavior rule.

- [ ] **Step 7: Implement `PlayerAnimChainTicker`**

```java
package com.avatarbending.client.anim;

import com.avatarbending.AvatarBending;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Once per client tick, gives every rendered player a chance to hand off windup -> loop. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public class PlayerAnimChainTicker {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        PlayerAnimDriver.tickChaining(level.players());
    }
}
```

- [ ] **Step 8: Verify in game**

Run: `./gradlew runClient`. `/bending awaken fire`, `/bending learn "avatarbending:fire_fists"`.

1. Hold **V** past half a second: the arms should visibly transition from the one-shot chamber
   motion into the breathing horse-stance loop, with **no freeze-frame in between** — the loop
   should already be running by the time the windup clip would otherwise have gone static.
2. Keep holding for several seconds: the loop must keep breathing, not freeze on the loop's own
   last frame (this is what `KeyframeAnimation.isInfinite` plus `"loop": true` buys you — if it
   freezes, the charge_loop JSON's `"loop"` field is wrong).
3. Release: the corkscrew punch plays from the loop's current pose, not from the windup's.
4. **Cancel path:** repeatedly tap **V** to drain chi to near zero (Plan 1A's Fire Fists costs 6
   chi per tap), then hold **V** until the windup/loop is visibly playing, and keep holding until
   chi hits zero and regen can't keep up — when you finally release and the server refuses to
   spend chi, your arms must **fade back to the neutral vanilla pose**, not freeze mid-stance.
   This is the `RECOVER` branch; if the pose sticks, `tryFire` returned false but the RECOVER
   broadcast or `recoverToNeutral` isn't reaching the client.
5. Repeat the LAN bystander check from Task 5, Step 10, holding long enough this time to confirm
   the bystander also sees the loop hand-off, not just the windup.

- [ ] **Step 9: Run the full suite and commit**

Run: `./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL, all prior tests plus 3 new `AnimationChainingTest` tests.

```bash
git add src/main/java/com/avatarbending/primitive/AnimationChaining.java \
        src/main/java/com/avatarbending/client/anim/PlayerAnimChainTicker.java \
        src/main/java/com/avatarbending/client/anim/PlayerAnimDriver.java \
        src/main/java/com/avatarbending/network/ClientAnimationHandler.java \
        src/test/java/com/avatarbending/primitive/AnimationChainingTest.java
git commit -m "feat(client): chain windup into the charge loop and recover cleanly on a cancelled charge"
```

---
### Task 7: Python mirror-preview script

Master spec 11: "these use the mirror script pattern... rendering an ability's timeline to a PNG
strip. A whip with no crack or a charge that does nothing becomes visible in seconds without a
game launch." This script duplicates `FireFistsAnimation`'s constants in Python (per spec: "the
constants live at the top of both files") and renders a simple front-view stick figure per frame,
so the corkscrew punch's shape can be judged before ever running `gradlew runClient`.

**Files:**
- Create: `build_scripts/anim_preview/fire_fists_pose.py`
- Create: `build_scripts/anim_preview/render_pose_strip.py`

**Interfaces:**
- Consumes: nothing (mirrors `FireFistsAnimation`'s constants by hand — see the drift-guard note
  in Step 3)
- Produces: `fire_fists_pose.windup_pose_at(t)` / `.release_pose_at(t)` / `.chargeLoopPoseAt(t)`
  (Python `Pose`); `render_pose_strip.render_strip(frames, out_path)`

- [ ] **Step 1: Set up the script directory**

```bash
mkdir -p build_scripts/anim_preview
```

`build_scripts/anim_preview/requirements.txt`:

```
Pillow==10.4.0
```

- [ ] **Step 2: Write `fire_fists_pose.py`, the Python mirror of `FireFistsAnimation`**

Every constant below must equal its `FireFistsAnimation.java` counterpart exactly (same keyframe
times, values, eases) — that equality is the whole point of the mirror pattern.

```python
"""Mirror of com.avatarbending.ability.fire.FireFistsAnimation (Java, Task 3 of Plan 1C).
Keep every constant here identical to that file and to the three JSON clips under
src/main/resources/assets/avatarbending/player_animation/ — master spec section 11: "the
constants live at the top of both files."
"""
import math

LINEAR = "linear"
EASE_IN_QUAD = "ease_in_quad"
EASE_OUT_QUAD = "ease_out_quad"
EASE_IN_OUT_QUAD = "ease_in_out_quad"


def _ease(name, t):
    if name == LINEAR:
        return t
    if name == EASE_IN_QUAD:
        return t * t
    if name == EASE_OUT_QUAD:
        return 1 - (1 - t) * (1 - t)
    if name == EASE_IN_OUT_QUAD:
        return 2 * t * t if t < 0.5 else 1 - ((-2 * t + 2) ** 2) / 2
    raise ValueError(f"unknown ease: {name}")


def sample(keyframes, t):
    """Mirrors BoneTrack.sample(float) in primitive/BoneTrack.java."""
    kf = sorted(keyframes, key=lambda k: k[0])
    if t <= kf[0][0]:
        return kf[0][1]
    if t >= kf[-1][0]:
        return kf[-1][1]
    for i in range(1, len(kf)):
        before_t, before_v, _ = kf[i - 1]
        after_t, after_v, after_ease = kf[i]
        if t > after_t:
            continue
        span = after_t - before_t
        progress = 1.0 if span <= 0 else (t - before_t) / span
        eased = _ease(after_ease, max(0.0, min(1.0, progress)))
        return before_v + (after_v - before_v) * eased
    return kf[-1][1]


WINDUP_SECONDS = 0.5
RELEASE_SECONDS = 0.7
CHARGE_LOOP_SECONDS = 1.0

WINDUP_RIGHT_ARM_PITCH = [(0.0, 0, LINEAR), (0.3, -35, EASE_OUT_QUAD), (0.5, -30, EASE_IN_OUT_QUAD)]
WINDUP_TORSO_YAW = [(0.0, 0, LINEAR), (0.5, -15, EASE_IN_OUT_QUAD)]

RELEASE_RIGHT_ARM_PITCH = [
    (0.0, -30, LINEAR), (0.2, -90, EASE_OUT_QUAD), (0.35, -85, EASE_IN_QUAD), (0.7, -20, EASE_IN_OUT_QUAD),
]
RELEASE_RIGHT_ARM_ROLL = [
    (0.0, 0, LINEAR), (0.2, 90, EASE_OUT_QUAD), (0.35, 90, LINEAR), (0.7, 0, EASE_IN_OUT_QUAD),
]
RELEASE_LEFT_ARM_PITCH = [(0.0, -25, LINEAR), (0.7, -25, LINEAR)]
RELEASE_TORSO_YAW = [(0.0, -15, LINEAR), (0.2, 20, EASE_OUT_QUAD), (0.7, 0, EASE_IN_OUT_QUAD)]

CHARGE_ARM_PITCH = [(0.0, -40, EASE_IN_OUT_QUAD), (0.5, -44, EASE_IN_OUT_QUAD), (1.0, -40, EASE_IN_OUT_QUAD)]


class Pose:
    __slots__ = ("right_arm_pitch", "right_arm_roll", "left_arm_pitch", "torso_yaw")

    def __init__(self, right_arm_pitch, right_arm_roll, left_arm_pitch, torso_yaw):
        self.right_arm_pitch = right_arm_pitch
        self.right_arm_roll = right_arm_roll
        self.left_arm_pitch = left_arm_pitch
        self.torso_yaw = torso_yaw


def windup_pose_at(t):
    return Pose(sample(WINDUP_RIGHT_ARM_PITCH, t), 0.0, 0.0, sample(WINDUP_TORSO_YAW, t))


def release_pose_at(t):
    return Pose(
        sample(RELEASE_RIGHT_ARM_PITCH, t),
        sample(RELEASE_RIGHT_ARM_ROLL, t),
        sample(RELEASE_LEFT_ARM_PITCH, t),
        sample(RELEASE_TORSO_YAW, t),
    )


def charge_loop_pose_at(t):
    loop_t = math.fmod(t, CHARGE_LOOP_SECONDS)
    v = sample(CHARGE_ARM_PITCH, loop_t)
    return Pose(v, 0.0, v, 0.0)
```

- [ ] **Step 3: Sanity-check the mirror against the Java test's own numbers**

`FireFistsAnimationTest` (Task 3) asserts `releasePoseAt(0.2f).rightArmPitch() == -90`. Confirm
the Python side agrees before writing any renderer:

```bash
python3 -c "
import sys; sys.path.insert(0, 'build_scripts/anim_preview')
import fire_fists_pose as p
assert p.release_pose_at(0.2).right_arm_pitch == -90, 'drifted from FireFistsAnimationTest'
assert p.windup_pose_at(0.5).right_arm_pitch == -30
print('mirror agrees with the Java test fixtures')
"
```

Expected: `mirror agrees with the Java test fixtures`. If this fails, the Java and Python
constants have drifted — master spec 11's known risk — and must be reconciled before continuing.

- [ ] **Step 4: Write `render_pose_strip.py`**

A simple front-view stick figure: the torso skews with `torso_yaw` (a cheap but legible stand-in
for whole-body rotation in a flat 2D render), each arm swings with its own pitch, and the right
(striking) arm gets a short perpendicular tick mark that rotates with `right_arm_roll` so the
corkscrew is visible even without a 3D view.

```python
"""Renders a Pose timeline to a PNG strip — master spec section 11's mirror-preview pattern.
Run directly: python render_pose_strip.py
"""
import math
from PIL import Image, ImageDraw

FRAME_W, FRAME_H = 120, 160
BG = (24, 24, 28)
FIGURE = (235, 235, 235)
ACCENT = (230, 90, 40)  # the striking arm


def _rotate(origin, length, degrees):
    rad = math.radians(degrees)
    ox, oy = origin
    return (ox + length * math.sin(rad), oy - length * math.cos(rad))


def draw_pose(pose, label):
    img = Image.new("RGB", (FRAME_W, FRAME_H), BG)
    draw = ImageDraw.Draw(img)

    hip = (FRAME_W / 2, FRAME_H * 0.62)
    yaw_skew = pose.torso_yaw * 0.15
    left_shoulder = (hip[0] - 14 - yaw_skew, hip[1] - 45)
    right_shoulder = (hip[0] + 14 - yaw_skew, hip[1] - 45)
    head_center = (hip[0] - yaw_skew, hip[1] - 62)

    draw.line([hip, ((left_shoulder[0] + right_shoulder[0]) / 2, hip[1] - 45)], fill=FIGURE, width=3)
    draw.line([left_shoulder, right_shoulder], fill=FIGURE, width=3)
    draw.ellipse([head_center[0] - 7, head_center[1] - 7, head_center[0] + 7, head_center[1] + 7],
                 outline=FIGURE, width=2)

    left_elbow = _rotate(left_shoulder, 22, 180 - pose.left_arm_pitch)
    draw.line([left_shoulder, left_elbow], fill=FIGURE, width=3)

    right_elbow = _rotate(right_shoulder, 22, -(180 + pose.right_arm_pitch))
    draw.line([right_shoulder, right_elbow], fill=ACCENT, width=4)
    roll_rad = math.radians(pose.right_arm_roll)
    tick = (right_elbow[0] + 6 * math.cos(roll_rad), right_elbow[1] + 6 * math.sin(roll_rad))
    draw.line([right_elbow, tick], fill=ACCENT, width=2)

    draw.text((4, FRAME_H - 14), label, fill=FIGURE)
    return img


def render_strip(frames, out_path):
    """frames: list of (Pose, label) pairs, left to right."""
    strip = Image.new("RGB", (FRAME_W * len(frames), FRAME_H), BG)
    for i, (pose, label) in enumerate(frames):
        strip.paste(draw_pose(pose, label), (i * FRAME_W, 0))
    strip.save(out_path)
    print(f"wrote {out_path} ({len(frames)} frames)")


if __name__ == "__main__":
    import fire_fists_pose as ffa

    FPS = 10
    windup_and_release = []
    for i in range(int(ffa.WINDUP_SECONDS * FPS) + 1):
        t = i / FPS
        windup_and_release.append((ffa.windup_pose_at(t), f"w{t:.2f}"))
    for i in range(int(ffa.RELEASE_SECONDS * FPS) + 1):
        t = i / FPS
        windup_and_release.append((ffa.release_pose_at(t), f"r{t:.2f}"))
    render_strip(windup_and_release, "fire_fists_windup_release.png")

    charge_loop = []
    for i in range(int(ffa.CHARGE_LOOP_SECONDS * FPS) + 1):
        t = i / FPS
        charge_loop.append((ffa.charge_loop_pose_at(t), f"c{t:.2f}"))
    render_strip(charge_loop, "fire_fists_charge_loop.png")
```

- [ ] **Step 5: Run it and eyeball the result**

```bash
cd build_scripts/anim_preview
pip install -r requirements.txt
python3 render_pose_strip.py
```

Expected console output:
```
wrote fire_fists_windup_release.png (18 frames)
wrote fire_fists_charge_loop.png (11 frames)
```

Open `fire_fists_windup_release.png`. Reading left to right: the orange (right/striking) arm
should sweep from hanging, up into a chambered rib position (windup frames), hold briefly, then
whip forward past horizontal with the tick mark spinning through the corkscrew (release frames
around `r0.20`-`r0.35`), then snap back toward the chambered position by `r0.70`. The off-hand
(white, left arm) should stay chambered throughout the release half. If the orange arm barely
moves, or moves at a constant rate with no visible fast/slow beats, the eases in Task 3's JSON (or
this mirror) are wrong — this is exactly the "charge that does nothing becomes visible in seconds"
case master spec 11 describes.

Open `fire_fists_charge_loop.png`: the arm should visibly bob between two close positions across
the strip and the last frame (`c1.00`) should look identical to the first (`c0.00`) — confirming
the loop wraps with no pop, the same property Task 6's in-game check verifies live.

- [ ] **Step 6: Commit**

```bash
git add build_scripts/anim_preview
git commit -m "feat(tools): add Python mirror-preview script for the Fire Fists animation set"
```

---

## What Plan 1C deliberately does not include

| Plan | Contents |
|---|---|
| **1B** | The custom VFX engine (particles, ribbons, bloom/heat-haze). `FireFists` still spawns vanilla `ParticleTypes.FLAME`/`LAVA` per Plan 1A — this plan only adds the body motion around that unchanged VFX call. |
| **1D** | The remaining 12 Fire abilities' animation sets, authored the same way this plan authored Fire Fists'; the `modifier` (R-click) clip's own network path (no ability has a modifier implementation yet — Plan 1A's own self-review notes this); charge-scaling the release clip itself (e.g. a true double-palm thrust at full charge) rather than only the held loop. |
| **1E** | Sound layered under these clips (master spec 10.1's tiered policy) — this plan is motion only, silent by design so the two can be judged independently. |

## Self-Review

**1. Spec coverage.** Master spec 5.2's `AnimationBinding` primitive: built exactly as named
(Task 1), with the `recover` omission from its four fields explained rather than silently
dropped. Section 7.2's three-beat commitment: windup (Task 3's `fire_fists_windup`), release
whose tail IS the recover beat (Task 3's `fire_fists_release`, held-then-snap-back keyframes),
and the charged stance loop (Task 3's `fire_fists_charge_loop`) — never a single loop, per the
in-game check in Task 6 Step 8.1-8.2. Section 7.3's "layered over the vanilla pose" requirement:
verified explicitly in Task 4 Step 4 (walking/looking still work while a clip plays). Section
7.3's first-person arm-only variant: `FirstPersonMode.THIRD_PERSON_MODEL` wired in Task 4,
applied unconditionally in `ClientAnimationHandler` since it only takes effect during an actual
first-person render pass. The network requirement ("plays on ALL clients that can see the
player"): `PacketDistributor.TRACKING_ENTITY_AND_SELF`, verified with a real two-client LAN check
in Task 5 Step 10, not just asserted. Master spec 11's mirror-preview pattern: Task 7, with an
explicit drift-guard check (Step 3) rather than trusting two hand-copied files to agree.
Fire's Northern Shaolin character (whole-body rotation driving the arm, explosive linear attack):
the release clip's torso-yaw-then-arm-extension timing in `FireFistsAnimation` is built so the
hip rotation (peaks at 0.2s) and the arm's full extension (also 0.2s) land together, per the Fire
spec's "hip rotation drives a straight corkscrew punch."

**2. Placeholder scan.** No "TODO", no "add appropriate handling", no "similar to Task N". The
one deliberately temporary artifact is `AnimDebugCommand` (Task 4), explicitly created to make
Task 4 independently verifiable before Task 5's real network path exists, and explicitly deleted
in Task 5 Step 8 once it is superseded — not left behind as dead code. The double-palm thrust for
a fully-charged Fire Fists release is named as deferred to Plan 1D (What Plan 1C deliberately does
not include), not silently approximated.

**3. Type consistency.** `AnimationPhase` is used identically as the `AnimationClipSet` phase
selector (Task 1), the network packet payload (Task 5's `SPlayAnimationPacket`), and the
charging-state driver (Task 6) — one enum, three call sites, no parallel string-based phase
tracking anywhere. `AnimationBinding.clipFor(String, AnimationPhase)` returns `Optional<String>`
consistently in Tasks 1, 5 and 6. `Abilities.ANIMATIONS` is declared once in Task 3 and consumed
unchanged by `KeyBinds` (Task 5), `ClientAnimationHandler` (Tasks 5-6) and `PlayerAnimDriver`
(Task 6). `FireFistsAnimation.Pose`'s four fields match exactly what both `FireFistsAnimationTest`
(Task 3) and `fire_fists_pose.py`'s `Pose` class (Task 7) read. Every `client/anim/` and
`network/` class that calls `dev.kosmx.playerAnim.*` does so only from a `Dist.CLIENT`-registered
class or from inside `ClientAnimationHandler`/`PlayerAnimDriver`, matching the Global Constraints
boundary; `AnimationSync` (Task 5) and `CUseAbilityPacket`/`CBeginChargePacket`'s server-side
handling never import `dev.kosmx.*`, checked by inspection against the import lists above.

**One gap found and fixed during review:** an earlier draft of `CUseAbilityPacket.handle` (Task 5)
broadcast the animation phase from inside each early-return branch of the original Plan 1A
validation chain, which meant six near-identical broadcast call sites and a real risk of a future
edit adding a seventh check without adding its broadcast. Refactored into `tryFire` returning a
single `boolean`, with exactly one `AnimationSync.broadcastPhase` call at the end of `handle` —
the version in Step 5 above.







---

## API verification (added by the controller, 2026-09-18)

The plan author verified against upstream source and flagged one soft spot: not having checked
the bundled patched jar itself. I checked it — the deobfuscated bundled artifact at
`~/.gradle/caches/forge_gradle/deobf_dependencies/avatarbending/player-animation-lib-forge-patched/`.

**ALL NINE CLASSES CONFIRMED PRESENT in the jar we actually ship:**

| Class | Path in the bundled jar |
|---|---|
| `PlayerAnimationRegistry` | `dev/kosmx/playerAnim/minecraftApi/` |
| `PlayerAnimationFactory` | `dev/kosmx/playerAnim/minecraftApi/` |
| `PlayerAnimationAccess` | `dev/kosmx/playerAnim/minecraftApi/` |
| `ModifierLayer` | `dev/kosmx/playerAnim/api/layered/` |
| `KeyframeAnimationPlayer` | `dev/kosmx/playerAnim/api/layered/` |
| `AbstractFadeModifier` | `dev/kosmx/playerAnim/api/layered/modifier/` |
| `FirstPersonMode` | `dev/kosmx/playerAnim/api/firstPerson/` |
| `FirstPersonConfiguration` | `dev/kosmx/playerAnim/api/firstPerson/` |
| `KeyframeAnimation` | `dev/kosmx/playerAnim/core/data/` |

The plan's note that the real package root is `dev.kosmx.playerAnim` (not `playerAnimator`) is
confirmed. `PacketDistributor.TRACKING_ENTITY_AND_SELF`, used for the animation broadcast, is
also confirmed present in Forge 47.4.23.

---

## AMENDMENT FROM PLAN 1A's FINAL REVIEW (controller, 2026-09-18)

### `charge` is currently a client-supplied damage multiplier the server cannot verify

`CUseAbilityPacket` accepts a `float charge` from the client. The server clamps it to `[0,1]` and
rejects non-finite values, but it has **no record of the player ever having held the key**. A
modified client sends `charge = 1.0` on every tap and gets full charged damage and the full
charged effect volume for double chi cost and the same 8-tick cooldown — removing both halves of
the trade the charge mechanic exists to create. Master spec 5.3 introduces charging specifically
to trade time for power and *"to give animations time to read"*; a cheat client defeats both.

**This plan is the right place to fix it, and it is nearly free here.** This plan already adds
`CBeginChargePacket` so the client can start the windup pose. Extend it:

1. When `CBeginChargePacket` arrives, stamp a server-side charge-start tick for that player,
   stored on `BenderData` / `BenderState` alongside cooldowns.
2. When `CUseAbilityPacket` arrives, **ignore the client's `charge` value entirely** and compute
   `charge = min(1, (serverTick - chargeStartTick) / MAX_CHARGE_TICKS)`.
3. Treat a release with no recorded start as `charge = 0`.

Keep the existing `Float.isFinite` guard and clamp as defence in depth, but the authoritative
number must come from the server's own clock.

Do this now rather than later: Plan 1D inherits `chiCost() * (1f + charge)` plus charge-scaled
damage and range across all twelve remaining fire abilities, so retrofitting afterwards means
touching thirteen abilities instead of one packet.

---

## AMENDMENTS FROM PLAN 1B's FINAL REVIEW (controller, 2026-09-18)

Plan 1B is merged. Its final review found these things that land in this plan.

### Already done in 1B — build on them, do not redo

- `SPlayVfxPacket` now carries `int casterId` and `ResourceLocation abilityId` (1B's R1).
  `AbilityContext` gained an `abilityId` component. **This is the hook this plan needs**: a
  client receiving a cast can resolve `level.getEntity(casterId)` and play that player's
  animation clip for `abilityId`. Prefer triggering animations off this existing packet over
  adding a second one per cast.
- `ClientBoundaryTest` scans compiled classes under `ability/`, `core/` and `primitive/` and fails
  on any reference to `com/avatarbending/client` or `net/minecraft/client`. Everything this plan
  adds under those packages must pass it. Animation client code lives under `client/`.

### Required in this plan

**A. Emit from the hand, not the eye (1B's R6).** Fire Fists' effect currently starts at the
caster's eye position. This plan animates a Northern Shaolin punch, so the flame must leave the
fist. With `casterId` on the packet, the client can compute the hand position from the animated
pose at render time. If animation and VFX disagree about where fire comes from, it reads as cheap
far more than any missing bloom.

**B. Effect lifecycle keyed to animation beats (1B's R2).** Every effect today is fire-and-forget,
sent once at `execute` time. Windup → release → recover means the release effect should fire on
the release beat, not on packet arrival. Decide in this plan whether the client delays the effect
to the beat, or the server sends it at the beat — and make charge-loop effects (a glow that builds
while the key is held) stoppable, since there is currently no effect handle at all.

**C. Server-authoritative charge.** Carried from Plan 1A's review and still open: the server must
compute `charge` from its own clock via the charge-start tick this plan's `CBeginChargePacket`
stamps, ignoring the client-supplied value.
