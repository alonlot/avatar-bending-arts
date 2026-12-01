package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.AnimationPhase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 3B Task 9: Earthquake Stomp (#5) and its earth bomb modifier are registered with their clips. */
class EarthquakeStompDefinitionTest {

    @Test
    void earthquakeStompFamilyHasEarthBomb() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:earthquake_stomp").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(10f, root.chiCost());
        assertEquals(40, root.cooldownTicks());
        assertTrue(root.usesCharge(), "hold-L fissure needs the charge");
        assertDoesNotThrow(() -> EarthquakeStomp.class.getDeclaredMethod("chargingTick",
                net.minecraft.server.level.ServerPlayer.class, int.class),
                "a hold must show feedback in the world (chargingTick on the root)");

        Ability bomb = Abilities.REGISTRY.get("avatarbending:earthquake_stomp_earth_bomb").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, bomb.variant());
        assertEquals("avatarbending:earthquake_stomp", bomb.family());
        assertEquals(MasteryTier.NOVICE, bomb.requiredTier());
        assertEquals(14f, bomb.chiCost());
        assertEquals(60, bomb.cooldownTicks());
        assertFalse(bomb.usesCharge(), "the earth bomb is a tap");
    }

    @Test
    void theRootCarriesTheStompTheFissureAndTheBombClips() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:earthquake_stomp").orElseThrow();
        assertEquals(EarthquakeStomp.WINDUP_CLIP, root.windup());
        assertEquals(EarthquakeStomp.CHARGE_LOOP_CLIP, root.loop());
        assertEquals(EarthquakeStomp.RELEASE_CLIP, root.release());
        assertEquals(EarthquakeStompEarthBomb.CLIP, root.modifier());
        assertEquals(AnimationPhase.CHARGED_RELEASE, Abilities.ANIMATIONS.releasePhase("avatarbending:earthquake_stomp", 1f),
                "a held cast plays the stomp-then-point clip");
        assertEquals(AnimationPhase.RELEASE, Abilities.ANIMATIONS.releasePhase("avatarbending:earthquake_stomp", 0f));
        assertEquals(EarthquakeStomp.FISSURE_CLIP,
                Abilities.ANIMATIONS.clipFor("avatarbending:earthquake_stomp", AnimationPhase.CHARGED_RELEASE).orElseThrow());
        AnimationClipSet bomb = Abilities.ANIMATIONS.get("avatarbending:earthquake_stomp_earth_bomb").orElseThrow();
        assertEquals(EarthquakeStompEarthBomb.CLIP, bomb.release(), "the earth bomb plays its own clip (no workaround)");
        assertEquals(EarthquakeStompEarthBomb.CLIP, Abilities.ANIMATIONS.clipFor(
                Abilities.ANIMATIONS.animationIdFor("avatarbending:earthquake_stomp_earth_bomb", "avatarbending:earthquake_stomp"),
                AnimationPhase.RELEASE).orElseThrow());
    }

    @Test
    void theWarHammerHasItsOwnTwoHandedOverheadClip() {
        Abilities.bootstrap();
        AnimationClipSet hammer = Abilities.ANIMATIONS.get(EarthquakeStomp.HAMMER_BINDING).orElseThrow();
        assertEquals(EarthquakeStomp.HAMMER_CLIP, hammer.release());
        assertTrue(Abilities.REGISTRY.get(EarthquakeStomp.HAMMER_BINDING).isEmpty(), "the hammer binding is not an ability");
    }

    @Test
    void theServerBeatsAreTheClipsKeyBeats() {
        Abilities.bootstrap();
        assertEquals(EarthquakeStomp.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:earthquake_stomp"));
        assertEquals(10, EarthquakeStomp.STRIKE_TICKS);
        assertEquals(EarthquakeStomp.HAMMER_STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks(EarthquakeStomp.HAMMER_BINDING));
        assertTrue(EarthquakeStomp.HAMMER_STRIKE_TICKS > EarthquakeStomp.STRIKE_TICKS, "the hammer swing is longer");
        assertEquals(EarthquakeStompEarthBomb.LAUNCH_TICKS,
                Abilities.ANIMATIONS.strikeTicks("avatarbending:earthquake_stomp_earth_bomb"));
        assertTrue(EarthquakeStompEarthBomb.RISE_TICKS < EarthquakeStompEarthBomb.LAUNCH_TICKS,
                "the rock is up before it is thrown");
    }
}
