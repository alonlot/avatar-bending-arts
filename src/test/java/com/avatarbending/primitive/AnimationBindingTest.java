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
        assertEquals("avatarbending:fire_fists_charge_loop",
                binding.clipFor(FIRE_FISTS, AnimationPhase.LOOP).orElseThrow());
    }

    @Test
    void aRegisteredModifierResolvesViaClipFor() {
        binding.register("avatarbending:other", new AnimationClipSet("w", null, "r", "avatarbending:other_mod"));
        assertEquals("avatarbending:other_mod",
                binding.clipFor("avatarbending:other", AnimationPhase.MODIFIER).orElseThrow());
        assertTrue(binding.clipFor("avatarbending:other", AnimationPhase.LOOP).isEmpty());
    }

    @Test
    void registerRejectsNullIdOrClipSet() {
        AnimationClipSet set = new AnimationClipSet("a", null, "b", null);
        assertThrows(NullPointerException.class, () -> binding.register(null, set));
        assertThrows(NullPointerException.class, () -> binding.register("avatarbending:x", null));
        assertTrue(binding.get("avatarbending:x").isEmpty(), "a rejected registration must not be stored");
    }

    @Test
    void blankOptionalSlotsAreNormalisedToNull() {
        AnimationClipSet set = new AnimationClipSet("a", "  ", "b", "");
        assertNull(set.loop());
        assertNull(set.modifier());
        binding.register("avatarbending:blank", set);
        assertTrue(binding.clipFor("avatarbending:blank", AnimationPhase.LOOP).isEmpty());
        assertTrue(binding.clipFor("avatarbending:blank", AnimationPhase.MODIFIER).isEmpty());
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

    @Test
    void forEachVisitsEveryBindingInRegistrationOrder() {
        AnimationClipSet other = new AnimationClipSet("avatarbending:w", null, "avatarbending:r", null);
        binding.register("avatarbending:other", other);
        java.util.List<String> ids = new java.util.ArrayList<>();
        java.util.List<AnimationClipSet> sets = new java.util.ArrayList<>();
        binding.forEach((id, set) -> { ids.add(id); sets.add(set); });
        assertEquals(java.util.List.of(FIRE_FISTS, "avatarbending:other"), ids);
        assertEquals("avatarbending:fire_fists_windup", sets.get(0).windup());
        assertSame(other, sets.get(1));
    }

    @Test
    void forEachOnAnEmptyBindingVisitsNothing() {
        binding.clear();
        binding.forEach((id, set) -> fail("nothing is registered, but visited " + id));
    }

    @Test
    void forEachRejectsNullAction() {
        assertThrows(NullPointerException.class, () -> binding.forEach(null));
    }

    // --- strike time (Task 5B: "strike time is data", plan amendment B / ruling P14) ---

    @Test
    void anAbilityRegisteredWithoutAStrikeTimePlaysItsEffectImmediately() {
        assertEquals(0, binding.strikeTicks(FIRE_FISTS),
                "the two-argument register must keep today's behaviour: no delay");
    }

    @Test
    void anUnknownAbilityHasNoStrikeDelay() {
        assertEquals(0, binding.strikeTicks("avatarbending:nope"));
    }

    @Test
    void aRegisteredStrikeTimeIsConvertedToClientTicks() {
        binding.register("avatarbending:punch", new AnimationClipSet("w", null, "r", null), 0.2f);
        assertEquals(4, binding.strikeTicks("avatarbending:punch"), "0.2 s at 20 Hz is 4 ticks");

        binding.register("avatarbending:slow", new AnimationClipSet("w", null, "r", null), 1.0f);
        assertEquals(20, binding.strikeTicks("avatarbending:slow"));
    }

    @Test
    void anOffTickStrikeTimeSnapsToTheNearestTick() {
        binding.register("avatarbending:a", new AnimationClipSet("w", null, "r", null), 0.24f);
        binding.register("avatarbending:b", new AnimationClipSet("w", null, "r", null), 0.26f);
        assertEquals(5, binding.strikeTicks("avatarbending:a"), "0.24 s = 4.8 ticks -> 5");
        assertEquals(5, binding.strikeTicks("avatarbending:b"), "0.26 s = 5.2 ticks -> 5");
    }

    @Test
    void registerRejectsANonFiniteOrNegativeStrikeTime() {
        AnimationClipSet set = new AnimationClipSet("w", null, "r", null);
        assertThrows(IllegalArgumentException.class,
                () -> binding.register("avatarbending:nan", set, Float.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> binding.register("avatarbending:inf", set, Float.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,
                () -> binding.register("avatarbending:neg", set, -0.1f));
        assertTrue(binding.get("avatarbending:nan").isEmpty(),
                "a rejected registration must not be stored");
    }

    @Test
    void clearForgetsStrikeTimesToo() {
        binding.register("avatarbending:punch", new AnimationClipSet("w", null, "r", null), 0.2f);
        binding.clear();
        assertEquals(0, binding.strikeTicks("avatarbending:punch"));
    }

    @Test
    void aDuplicateRegistrationDoesNotOverwriteTheStrikeTime() {
        binding.register("avatarbending:punch", new AnimationClipSet("w", null, "r", null), 0.2f);
        AnimationClipSet again = new AnimationClipSet("w2", null, "r2", null);
        assertThrows(IllegalArgumentException.class,
                () -> binding.register("avatarbending:punch", again, 1.5f));
        assertEquals(4, binding.strikeTicks("avatarbending:punch"));
    }

    // ---- a separate clip for a charged release (Fire Fists' double-palm thrust) ----

    @Test
    void withoutAChargedClipEveryChargeIsAPlainReleaseAndTheChargedPhaseFallsBack() {
        for (float c : new float[] {0f, 0.5f, 1f, Float.NaN}) {
            assertEquals(AnimationPhase.RELEASE, binding.releasePhase(FIRE_FISTS, c), "charge " + c);
        }
        assertEquals("avatarbending:fire_fists_release",
                binding.clipFor(FIRE_FISTS, AnimationPhase.CHARGED_RELEASE).orElseThrow(),
                "a CHARGED_RELEASE for an ability without its own clip plays the ordinary release");
        assertEquals(AnimationPhase.RELEASE, binding.releasePhase("avatarbending:nope", 1f));
    }

    @Test
    void aChargedClipPlaysFromItsThresholdUp() {
        binding.registerChargedRelease(FIRE_FISTS, "avatarbending:fire_fists_charged_release", 0.9f);
        assertEquals(AnimationPhase.RELEASE, binding.releasePhase(FIRE_FISTS, 0f));
        assertEquals(AnimationPhase.RELEASE, binding.releasePhase(FIRE_FISTS, 0.89f));
        assertEquals(AnimationPhase.CHARGED_RELEASE, binding.releasePhase(FIRE_FISTS, 0.9f));
        assertEquals(AnimationPhase.CHARGED_RELEASE, binding.releasePhase(FIRE_FISTS, 1f));
        assertEquals(AnimationPhase.RELEASE, binding.releasePhase(FIRE_FISTS, Float.NaN), "NaN is no charge");
        assertEquals("avatarbending:fire_fists_charged_release",
                binding.clipFor(FIRE_FISTS, AnimationPhase.CHARGED_RELEASE).orElseThrow());
        assertEquals("avatarbending:fire_fists_release",
                binding.clipFor(FIRE_FISTS, AnimationPhase.RELEASE).orElseThrow(), "the tap clip is unchanged");
        java.util.List<String> seen = new java.util.ArrayList<>();
        binding.forEachChargedRelease((id, clip) -> seen.add(id + "=" + clip));
        assertEquals(java.util.List.of(FIRE_FISTS + "=avatarbending:fire_fists_charged_release"), seen);
    }

    @Test
    void aChargedClipNeedsARegisteredAbilityAValidThresholdAndIsRegisteredOnce() {
        assertThrows(IllegalArgumentException.class,
                () -> binding.registerChargedRelease("avatarbending:nope", "c", 0.9f), "register the clip set first");
        assertThrows(IllegalArgumentException.class, () -> binding.registerChargedRelease(FIRE_FISTS, " ", 0.9f));
        for (float bad : new float[] {0f, -1f, 1.5f, Float.NaN}) {
            assertThrows(IllegalArgumentException.class, () -> binding.registerChargedRelease(FIRE_FISTS, "c", bad));
        }
        binding.registerChargedRelease(FIRE_FISTS, "c", 0.9f);
        assertThrows(IllegalArgumentException.class, () -> binding.registerChargedRelease(FIRE_FISTS, "d", 0.5f));
        binding.clear();
        assertEquals(AnimationPhase.RELEASE, binding.releasePhase(FIRE_FISTS, 1f), "clear forgets it");
    }

    // A MODIFIER/SHIFT variant cast that sends no VFX gets the server's fallback RELEASE; the phase must
    // resolve the VARIANT's own clip when it has a binding (lane-earth: Earth Fists' variant played the
    // root's release), and the family root's when the variant has none.
    @Test
    void theFallbackReleaseResolvesTheVariantsOwnBindingAndOnlyFallsBackToTheRoot() {
        binding.register("avatarbending:root_x", new AnimationClipSet(
                "avatarbending:root_windup", null, "avatarbending:root_release", null));
        binding.register("avatarbending:root_x_wall", new AnimationClipSet(
                "avatarbending:root_windup", null, "avatarbending:wall_release", null));
        String id = binding.animationIdFor("avatarbending:root_x_wall", "avatarbending:root_x");
        assertEquals("avatarbending:root_x_wall", id, "a bound variant resolves its own clips");
        assertEquals("avatarbending:wall_release", binding.clipFor(id, AnimationPhase.RELEASE).orElseThrow());
        assertEquals("avatarbending:root_x",
                binding.animationIdFor("avatarbending:root_x_unbound", "avatarbending:root_x"),
                "a variant with no binding of its own falls back to the family root");
        assertEquals("avatarbending:root_x", binding.animationIdFor("avatarbending:root_x", "avatarbending:root_x"));
        assertEquals("avatarbending:root_x", binding.animationIdFor(null, "avatarbending:root_x"));
    }
}
