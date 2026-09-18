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
}
